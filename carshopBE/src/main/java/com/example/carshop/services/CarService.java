package com.example.carshop.services;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.example.carshop.domain.dto.CarDto;
import com.example.carshop.domain.dto.CarFilter;
import com.example.carshop.domain.dto.CarImageDto;
import com.example.carshop.domain.dto.CarRangesDto;
import com.example.carshop.domain.dto.PaginatedResponse;
import com.example.carshop.domain.entity.CarEntity;
import com.example.carshop.domain.entity.CarImageEntity;
import com.example.carshop.domain.entity.QCarEntity;
import com.example.carshop.repositories.CarImageMetadata;
import com.example.carshop.repositories.CarImageRepository;
import com.example.carshop.repositories.CarRepository;
import com.example.carshop.security.SecurityService;
import com.querydsl.core.BooleanBuilder;

import jakarta.validation.Validator;

/**
 * The listings. Every public method answers with the whole HTTP response (200 / 201 / 204, or 400 /
 * 404 for what the request got wrong), so the controller only passes it on.
 */
@Service
public class CarService {

  private static final Logger LOG = LoggerFactory.getLogger(CarService.class);

  private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of("image/png", "image/jpeg",
      "image/webp");

  private final CarRepository carRepository;
  private final CarImageRepository carImageRepository;
  private final SecurityService securityService;
  private final Validator validator;

  public CarService(CarRepository carRepository, CarImageRepository carImageRepository,
      SecurityService securityService, Validator validator) {
    this.carRepository = carRepository;
    this.carImageRepository = carImageRepository;
    this.securityService = securityService;
    this.validator = validator;
  }

  /**
   * 201 with the saved car; 400 for a photo that is not a PNG / JPEG / WebP, or for missing data or
   * photos unless it is a draft.
   */
  @Transactional
  public ResponseEntity<CarDto> saveCar(CarDto carDto, List<MultipartFile> images) {
    List<MultipartFile> files = images == null ? List.of() : images;
    if (!files.stream().allMatch(CarService::isValidImage)
        || !(carDto.isDraft() || isComplete(carDto, !files.isEmpty()))) {
      return ResponseEntity.badRequest().build();
    }
    try {
      CarEntity car = toEntity(carDto);
      for (CarImageEntity image : toImageEntities(files, true)) {
        car.addImage(image);
      }
      return ResponseEntity.status(HttpStatus.CREATED).body(toDto(carRepository.save(car)));
    } catch (IOException e) {
      return unreadableUpload(e);
    }
  }

  @Transactional(readOnly = true)
  public ResponseEntity<PaginatedResponse<CarDto>> getCarsPage(int page, int size,
      CarFilter filter) {
    var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));
    return ResponseEntity
        .ok(PaginatedResponse.from(toDtoPage(carRepository.findAll(published(filter), pageable))));
  }

  @Transactional(readOnly = true)
  public ResponseEntity<CarRangesDto> getPublishedRanges() {
    return ResponseEntity.ok(carRepository.findPublishedRanges());
  }

  /** Published cars matching the filter, as one WHERE clause in the database. */
  private static BooleanBuilder published(CarFilter filter) {
    QCarEntity car = QCarEntity.carEntity;
    var where = new BooleanBuilder(car.isDraft.isFalse());
    if (filter.search() != null && !filter.search().isBlank()) {
      where.and(car.make.containsIgnoreCase(filter.search())
          .or(car.model.containsIgnoreCase(filter.search())));
    }
    if (filter.yearFrom() != null) {
      where.and(car.yearOfProduction.goe(filter.yearFrom()));
    }
    if (filter.yearTo() != null) {
      where.and(car.yearOfProduction.loe(filter.yearTo()));
    }
    if (filter.mileageFrom() != null) {
      where.and(car.mileage.goe(filter.mileageFrom()));
    }
    if (filter.mileageTo() != null) {
      where.and(car.mileage.loe(filter.mileageTo()));
    }
    return where;
  }

  @Transactional(readOnly = true)
  public ResponseEntity<PaginatedResponse<CarDto>> getCarsPageForManage(int page, int size,
      String search) {
    var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));
    var result = (search == null || search.isBlank()) ? carRepository.findAll(pageable)
        : carRepository.searchAll(search, pageable);
    return ResponseEntity.ok(PaginatedResponse.from(toDtoPage(result)));
  }

  /** Drafts are visible only to managers; for everyone else they do not exist (404). */
  @Transactional(readOnly = true)
  public ResponseEntity<CarDto> getCarById(Long id) {
    boolean includeDrafts = securityService.isManager();
    return carRepository.findById(id).filter(c -> includeDrafts || !c.isDraft())
        .map(car -> ResponseEntity.ok(toDtoWithImages(car)))
        .orElseGet(() -> ResponseEntity.notFound().build());
  }

  /**
   * 404 for a missing car; 400 when the kept images are not the car's, for a new photo that is not
   * a PNG / JPEG / WebP, or for missing data or photos unless it is a draft. Everything is checked
   * and read before the first write, so a refused update changes nothing.
   */
  @Transactional
  public ResponseEntity<CarDto> updateCar(Long id, CarDto carDto, List<MultipartFile> newImages,
      String keepImageIdsParam) {
    if (!carRepository.existsById(id)) {
      return ResponseEntity.notFound().build();
    }
    Optional<List<Long>> parsedKeepIds = parseIds(keepImageIdsParam);
    List<MultipartFile> files = newImages == null ? List.of() : newImages;
    if (parsedKeepIds.isEmpty()
        || !new HashSet<>(carImageRepository.findIdsByCarId(id)).containsAll(parsedKeepIds.get())
        || !files.stream().allMatch(CarService::isValidImage) || !(carDto.isDraft()
            || isComplete(carDto, !parsedKeepIds.get().isEmpty() || !files.isEmpty()))) {
      return ResponseEntity.badRequest().build();
    }
    List<Long> keepIds = parsedKeepIds.get();
    List<CarImageEntity> addedImages;
    try {
      addedImages = toImageEntities(files, keepIds.isEmpty());
    } catch (IOException e) {
      return unreadableUpload(e);
    }

    // Phase 1: update isMain via direct SQL before loading the image collection,
    // so Hibernate sees the correct state when it lazy-loads images below.
    carImageRepository.clearMainForCar(id);
    if (!keepIds.isEmpty()) {
      carImageRepository.setAsMain(keepIds.getFirst());
    }

    // Phase 2: entity operations (Hibernate will lazy-load images fresh from DB,
    // picking up the isMain values set above — no dirty-check conflict).
    CarEntity car = carRepository.findById(id).orElseThrow();

    applyFields(carDto, car);

    Set<Long> keepIdsSet = new HashSet<>(keepIds);
    car.getImages().removeIf(img -> !keepIdsSet.contains(img.getId()));
    addedImages.forEach(car::addImage);

    return ResponseEntity.ok(toDto(carRepository.save(car)));
  }

  /**
   * Only the draft flag; the fields and the images stay as they are. 404 for a missing car, 400
   * when publishing one with missing data or photos.
   */
  @Transactional
  public ResponseEntity<CarDto> setDraft(Long id, boolean isDraft) {
    return carRepository.findById(id).map(car -> {
      CarDto dto = toDtoWithImages(car);
      if (!isDraft && !isComplete(dto, !dto.getImages().isEmpty())) {
        return ResponseEntity.badRequest().<CarDto> build();
      }
      car.setDraft(isDraft);
      dto.setDraft(isDraft);
      return ResponseEntity.ok(dto);
    }).orElseGet(() -> ResponseEntity.notFound().build());
  }

  /** 204, or 404 for a missing car. */
  @Transactional
  public ResponseEntity<Void> deleteCar(Long id) {
    if (!carRepository.existsById(id)) {
      return ResponseEntity.notFound().build();
    }
    carRepository.deleteById(id);
    return ResponseEntity.noContent().build();
  }

  @Transactional(readOnly = true)
  public ResponseEntity<List<CarDto>> getLatestCars() {
    List<CarEntity> cars = carRepository.findTop12ByIsDraftFalseOrderByPriceDesc();
    Map<Long, List<CarImageDto>> images = loadImages(cars);
    return ResponseEntity.ok(
        cars.stream().map(car -> toDto(car, images.getOrDefault(car.getId(), List.of()))).toList());
  }

  /** The photo's bytes with its content type, or 404. */
  @Transactional(readOnly = true)
  public ResponseEntity<byte[]> getImage(Long imageId) {
    return carImageRepository.findById(imageId)
        .map(image -> ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(image.getContentType())).body(image.getData()))
        .orElseGet(() -> ResponseEntity.notFound().build());
  }

  /**
   * An uploaded photo that cannot be read (e.g. the upload was cut off): the request is refused.
   */
  private static <T> ResponseEntity<T> unreadableUpload(IOException e) {
    LOG.warn("Unreadable upload: {}", e.getMessage());
    return ResponseEntity.badRequest().build();
  }

  private CarDto toDtoWithImages(CarEntity car) {
    return toDto(car, loadImages(List.of(car)).getOrDefault(car.getId(), List.of()));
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

  /** Empty for an id that is not a number. */
  private static Optional<List<Long>> parseIds(String ids) {
    if (ids == null || ids.isBlank()) {
      return Optional.of(List.of());
    }
    try {
      return Optional
          .of(Arrays.stream(ids.split(",")).map(String::trim).map(Long::valueOf).toList());
    } catch (NumberFormatException e) {
      return Optional.empty();
    }
  }

  /** Whether nothing is missing to publish the listing. */
  private boolean isComplete(CarDto car, boolean hasImages) {
    return hasImages && validator.validate(car, CarDto.Published.class).isEmpty();
  }

  private static boolean isValidImage(MultipartFile file) {
    return file.getContentType() != null && ALLOWED_IMAGE_TYPES.contains(file.getContentType())
        && !file.isEmpty();
  }

  /** The photos as entities; the first one is the main photo when {@code firstIsMain}. */
  private static List<CarImageEntity> toImageEntities(List<MultipartFile> files,
      boolean firstIsMain) throws IOException {
    List<CarImageEntity> images = new ArrayList<>();
    for (MultipartFile file : files) {
      CarImageEntity image = new CarImageEntity();
      image.setFilename(Objects.requireNonNullElse(file.getOriginalFilename(), "image"));
      image.setContentType(file.getContentType());
      image.setSize(file.getSize());
      image.setData(file.getBytes());
      image.setMain(firstIsMain && images.isEmpty());
      images.add(image);
    }
    return images;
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
    car.setHighlights(dto.getHighlights());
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
    dto.setHighlights(car.getHighlights());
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
