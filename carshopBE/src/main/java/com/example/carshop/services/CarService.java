package com.example.carshop.services;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.example.carshop.domain.dto.CarDto;
import com.example.carshop.domain.dto.CarImageDto;
import com.example.carshop.domain.dto.PaginatedResponse;
import com.example.carshop.domain.entity.CarEntity;
import com.example.carshop.domain.entity.CarImageEntity;
import com.example.carshop.repositories.CarImageMetadata;
import com.example.carshop.repositories.CarImageRepository;
import com.example.carshop.repositories.CarRepository;
import com.example.carshop.security.SecurityService;

@Service
public class CarService {

  private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of("image/png", "image/jpeg");

  private final CarRepository carRepository;
  private final CarImageRepository carImageRepository;
  private final SecurityService securityService;

  public CarService(CarRepository carRepository, CarImageRepository carImageRepository,
      SecurityService securityService) {
    this.carRepository = carRepository;
    this.carImageRepository = carImageRepository;
    this.securityService = securityService;
  }

  @Transactional
  public CarDto saveCar(CarDto carDto, List<MultipartFile> images) throws IOException {
    List<MultipartFile> files = images == null ? List.of() : images;
    if (files.isEmpty()) {
      throw badRequest("A car needs at least one image");
    }

    CarEntity car = toEntity(carDto);
    for (int i = 0; i < files.size(); i++) {
      car.addImage(toImageEntity(files.get(i), i == 0));
    }

    return toDto(carRepository.save(car));
  }

  @Transactional(readOnly = true)
  public PaginatedResponse<CarDto> getCarsPage(int page, int size, String search) {
    var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));
    var result = (search == null || search.isBlank())
        ? carRepository.findAllByIsDraftFalse(pageable)
        : carRepository.searchPublished(search, pageable);
    return PaginatedResponse.from(toDtoPage(result));
  }

  @Transactional(readOnly = true)
  public PaginatedResponse<CarDto> getCarsPageForManage(int page, int size, String search) {
    var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));
    var result = (search == null || search.isBlank()) ? carRepository.findAll(pageable)
        : carRepository.searchAll(search, pageable);
    return PaginatedResponse.from(toDtoPage(result));
  }

  /** Drafts are visible only to managers; for everyone else they do not exist (404). */
  @Transactional(readOnly = true)
  public CarDto getCarById(Long id) {
    boolean includeDrafts = securityService.isManager();
    CarEntity car = carRepository.findById(id).filter(c -> includeDrafts || !c.isDraft())
        .orElseThrow(() -> notFound("Car not found: " + id));
    return toDto(car, loadImages(List.of(car)).getOrDefault(car.getId(), List.of()));
  }

  @Transactional
  public CarDto updateCar(Long id, CarDto carDto, List<MultipartFile> newImages,
      String keepImageIdsParam) throws IOException {
    if (!carRepository.existsById(id)) {
      throw notFound("Car not found: " + id);
    }

    List<Long> keepIds = parseIds(keepImageIdsParam);
    if (!new HashSet<>(carImageRepository.findIdsByCarId(id)).containsAll(keepIds)) {
      throw badRequest("keepImageIds contains images that do not belong to car " + id);
    }
    List<MultipartFile> files = newImages == null ? List.of() : newImages;
    if (keepIds.isEmpty() && files.isEmpty()) {
      throw badRequest("A car needs at least one image");
    }

    // Phase 1: update isMain via direct SQL before loading the image collection,
    // so Hibernate sees the correct state when it lazy-loads images below.
    carImageRepository.clearMainForCar(id);
    if (!keepIds.isEmpty()) {
      carImageRepository.setAsMain(keepIds.getFirst());
    }

    // Phase 2: entity operations (Hibernate will lazy-load images fresh from DB,
    // picking up the isMain values set above — no dirty-check conflict).
    CarEntity car = carRepository.findById(id).orElseThrow(() -> notFound("Car not found: " + id));

    applyFields(carDto, car);

    Set<Long> keepIdsSet = new HashSet<>(keepIds);
    car.getImages().removeIf(img -> !keepIdsSet.contains(img.getId()));

    for (int i = 0; i < files.size(); i++) {
      car.addImage(toImageEntity(files.get(i), keepIds.isEmpty() && i == 0));
    }

    return toDto(carRepository.save(car));
  }

  /** Only the draft flag; the fields and the images stay as they are. */
  @Transactional
  public CarDto setDraft(Long id, boolean isDraft) {
    CarEntity car = carRepository.findById(id).orElseThrow(() -> notFound("Car not found: " + id));
    car.setDraft(isDraft);
    return toDto(car, loadImages(List.of(car)).getOrDefault(car.getId(), List.of()));
  }

  @Transactional
  public void deleteCar(Long id) {
    if (!carRepository.existsById(id)) {
      throw notFound("Car not found: " + id);
    }
    carRepository.deleteById(id);
  }

  @Transactional(readOnly = true)
  public List<CarDto> getLatestCars() {
    List<CarEntity> cars = carRepository.findTop12ByIsDraftFalseOrderByPriceDesc();
    Map<Long, List<CarImageDto>> images = loadImages(cars);
    return cars.stream().map(car -> toDto(car, images.getOrDefault(car.getId(), List.of())))
        .toList();
  }

  @Transactional(readOnly = true)
  public Map.Entry<String, byte[]> getImageData(Long imageId) {
    CarImageEntity image = carImageRepository.findById(imageId)
        .orElseThrow(() -> notFound("Image not found: " + imageId));
    return Map.entry(image.getContentType(), image.getData());
  }

  private Page<CarDto> toDtoPage(Page<CarEntity> page) {
    Map<Long, List<CarImageDto>> images = loadImages(page.getContent());
    return page.map(car -> toDto(car, images.getOrDefault(car.getId(), List.of())));
  }

  /** Image metadata for many cars in one query, without reading the image bytes. */
  private Map<Long, List<CarImageDto>> loadImages(Collection<CarEntity> cars) {
    if (cars.isEmpty()) {
      return Map.of();
    }
    List<Long> carIds = cars.stream().map(CarEntity::getId).toList();
    return carImageRepository.findMetadataByCarIds(carIds).stream().collect(Collectors.groupingBy(
        CarImageMetadata::carId, Collectors.mapping(this::metadataToDto, Collectors.toList())));
  }

  private static List<Long> parseIds(String ids) {
    if (ids == null || ids.isBlank()) {
      return List.of();
    }
    try {
      return Arrays.stream(ids.split(",")).map(String::trim).map(Long::valueOf).toList();
    } catch (NumberFormatException e) {
      throw badRequest("Invalid keepImageIds: " + ids);
    }
  }

  private static CarImageEntity toImageEntity(MultipartFile file, boolean isMain)
      throws IOException {
    String contentType = file.getContentType();
    if (contentType == null || !ALLOWED_IMAGE_TYPES.contains(contentType)) {
      throw badRequest("Unsupported image type: " + contentType);
    }
    if (file.isEmpty()) {
      throw badRequest("Empty image: " + file.getOriginalFilename());
    }

    CarImageEntity image = new CarImageEntity();
    image.setFilename(Objects.requireNonNullElse(file.getOriginalFilename(), "image"));
    image.setContentType(contentType);
    image.setSize(file.getSize());
    image.setData(file.getBytes());
    image.setMain(isMain);
    return image;
  }

  private static ResponseStatusException notFound(String message) {
    return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
  }

  private static ResponseStatusException badRequest(String message) {
    return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
  }

  private CarEntity toEntity(CarDto dto) {
    CarEntity car = new CarEntity();
    applyFields(dto, car);
    return car;
  }

  /**
   * Copies the editable fields (everything except id and images) from the request to the entity.
   */
  private static void applyFields(CarDto dto, CarEntity car) {
    car.setModel(dto.getModel());
    car.setMake(dto.getMake());
    car.setYearOfProduction(dto.getYearOfProduction());
    car.setMileage(dto.getMileage());
    car.setFuelType(dto.getFuelType());
    car.setPower(dto.getPower());
    car.setCapacity(dto.getCapacity());
    car.setDoorCount(dto.getDoorCount());
    car.setGearboxType(dto.getGearboxType());
    car.setBodyType(dto.getBodyType());
    car.setDescription(dto.getDescription());
    car.setPrice(dto.getPrice());
    car.setDraft(dto.isDraft());
  }

  /** For a car whose images are already loaded (right after create / update). */
  private CarDto toDto(CarEntity car) {
    return toDto(car, car.getImages().stream().map(this::toImageDto).toList());
  }

  private CarDto toDto(CarEntity car, List<CarImageDto> images) {
    CarDto dto = new CarDto();
    dto.setId(car.getId());
    dto.setModel(car.getModel());
    dto.setMake(car.getMake());
    dto.setYearOfProduction(car.getYearOfProduction());
    dto.setMileage(car.getMileage());
    dto.setFuelType(car.getFuelType());
    dto.setPower(car.getPower());
    dto.setCapacity(car.getCapacity());
    dto.setDoorCount(car.getDoorCount());
    dto.setGearboxType(car.getGearboxType());
    dto.setBodyType(car.getBodyType());
    dto.setDescription(car.getDescription());
    dto.setPrice(car.getPrice());
    dto.setDraft(car.isDraft());
    dto.setImages(images);
    return dto;
  }

  private CarImageDto toImageDto(CarImageEntity image) {
    CarImageDto dto = new CarImageDto();
    dto.setId(image.getId());
    dto.setFilename(image.getFilename());
    dto.setContentType(image.getContentType());
    dto.setSize(image.getSize());
    dto.setMain(image.isMain());
    return dto;
  }

  private CarImageDto metadataToDto(CarImageMetadata image) {
    CarImageDto dto = new CarImageDto();
    dto.setId(image.id());
    dto.setFilename(image.filename());
    dto.setContentType(image.contentType());
    dto.setSize(image.size());
    dto.setMain(image.isMain());
    return dto;
  }
}
