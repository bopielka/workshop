package com.example.carshop.services;

import java.io.IOException;
import java.time.Duration;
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
import org.springframework.http.CacheControl;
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
    if (!(carDto.isDraft() || isComplete(carDto, !files.isEmpty()))) {
      return ResponseEntity.badRequest().build();
    }
    Optional<List<CarImageEntity>> photos = toImageEntities(files);
    if (photos.isEmpty()) {
      return ResponseEntity.badRequest().build();
    }
    CarEntity car = new CarEntity();
    applyFields(carDto, car);
    carRepository.save(car);
    addImages(car, photos.get(), true);
    return ResponseEntity.status(HttpStatus.CREATED).body(toDtoWithImages(car));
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
    BooleanBuilder where = matching(filter.search()).and(car.isDraft.isFalse());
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

  /** Cars with the text in the make or the model; all of them without a text. */
  private static BooleanBuilder matching(String search) {
    QCarEntity car = QCarEntity.carEntity;
    var where = new BooleanBuilder();
    if (search != null && !search.isBlank()) {
      where.and(car.make.containsIgnoreCase(search).or(car.model.containsIgnoreCase(search)));
    }
    return where;
  }

  @Transactional(readOnly = true)
  public ResponseEntity<PaginatedResponse<CarDto>> getCarsPageForManage(int page, int size,
      String search) {
    var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));
    return ResponseEntity
        .ok(PaginatedResponse.from(toDtoPage(carRepository.findAll(matching(search), pageable))));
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
   *
   * @param newMainImage
   *          the first new photo is the main one, not the first kept one
   */
  @Transactional
  public ResponseEntity<CarDto> updateCar(Long id, CarDto carDto, List<MultipartFile> newImages,
      String keepImageIdsParam, boolean newMainImage) {
    Optional<CarEntity> found = carRepository.findById(id);
    if (found.isEmpty()) {
      return ResponseEntity.notFound().build();
    }
    Optional<List<Long>> parsedKeepIds = parseIds(keepImageIdsParam);
    List<MultipartFile> files = newImages == null ? List.of() : newImages;
    Set<Long> removedIds = new HashSet<>(carImageRepository.findIdsByCarId(id));
    if (parsedKeepIds.isEmpty() || !removedIds.containsAll(parsedKeepIds.get())
        || !(carDto.isDraft()
            || isComplete(carDto, !parsedKeepIds.get().isEmpty() || !files.isEmpty()))) {
      return ResponseEntity.badRequest().build();
    }
    Optional<List<CarImageEntity>> photos = toImageEntities(files);
    if (photos.isEmpty()) {
      return ResponseEntity.badRequest().build();
    }

    CarEntity car = found.get();
    applyFields(carDto, car);

    List<Long> keepIds = parsedKeepIds.get();
    keepIds.forEach(removedIds::remove);
    carImageRepository.deleteAllByIdInBatch(removedIds);
    carImageRepository.clearMainForCar(id);
    boolean newIsMain = keepIds.isEmpty() || (newMainImage && !files.isEmpty());
    if (!newIsMain) {
      carImageRepository.setAsMain(keepIds.getFirst());
    }
    addImages(car, photos.get(), newIsMain);
    return ResponseEntity.ok(toDtoWithImages(car));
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

  /** The published cars marked as promoted; without any, the five most expensive ones. */
  @Transactional(readOnly = true)
  public ResponseEntity<List<CarDto>> getRecommendedCars() {
    List<CarEntity> promoted = carRepository.findByIsPromotedTrueAndIsDraftFalseOrderByIdDesc();
    List<CarEntity> cars = promoted.isEmpty()
        ? carRepository.findTop5ByIsDraftFalseOrderByPriceDesc()
        : promoted;
    Map<Long, List<CarImageDto>> images = loadImages(cars);
    return ResponseEntity.ok(
        cars.stream().map(car -> toDto(car, images.getOrDefault(car.getId(), List.of()))).toList());
  }

  /**
   * The photo's bytes with its content type, kept by the browser (a photo never changes); 404 also
   * for a photo of a draft, unless a manager asks.
   */
  @Transactional(readOnly = true)
  public ResponseEntity<byte[]> getImage(Long imageId) {
    boolean includeDrafts = securityService.isManager();
    return carImageRepository.findById(imageId)
        .filter(image -> includeDrafts || !image.getCar().isDraft())
        .map(image -> ResponseEntity.ok()
            .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePrivate().immutable())
            .contentType(MediaType.parseMediaType(image.getContentType())).body(image.getData()))
        .orElseGet(() -> ResponseEntity.notFound().build());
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
        CarImageMetadata::carId, Collectors.mapping(CarService::toImageDto, Collectors.toList())));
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

  /**
   * The photos as {@link PhotoScaler} makes them; empty when one of them is not a PNG / JPEG / WebP
   * image.
   */
  private static Optional<List<CarImageEntity>> toImageEntities(List<MultipartFile> files) {
    List<CarImageEntity> images = new ArrayList<>();
    for (MultipartFile file : files) {
      Optional<byte[]> jpeg = readPhoto(file);
      if (jpeg.isEmpty()) {
        return Optional.empty();
      }
      CarImageEntity image = new CarImageEntity();
      image.setFilename(Objects.requireNonNullElse(file.getOriginalFilename(), "image"));
      image.setContentType(MediaType.IMAGE_JPEG_VALUE);
      image.setSize(jpeg.get().length);
      image.setData(jpeg.get());
      images.add(image);
    }
    return Optional.of(images);
  }

  private static Optional<byte[]> readPhoto(MultipartFile file) {
    if (file.getContentType() == null || !ALLOWED_IMAGE_TYPES.contains(file.getContentType())) {
      return Optional.empty();
    }
    try {
      return PhotoScaler.scale(file.getBytes());
    } catch (IOException e) {
      LOG.warn("Unreadable upload: {}", e.getMessage());
      return Optional.empty();
    }
  }

  /** Adds the photos to a saved car; the first one is its main photo when {@code firstIsMain}. */
  private void addImages(CarEntity car, List<CarImageEntity> images, boolean firstIsMain) {
    images.forEach(image -> image.setCar(car));
    if (firstIsMain && !images.isEmpty()) {
      images.getFirst().setMain(true);
    }
    carImageRepository.saveAll(images);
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
    car.setPromoted(dto.isPromoted());
  }

  private static CarDto toDto(CarEntity car, List<CarImageDto> images) {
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
    dto.setPromoted(car.isPromoted());
    dto.setImages(images);
    return dto;
  }

  private static CarImageDto toImageDto(CarImageMetadata image) {
    CarImageDto dto = new CarImageDto();
    dto.setId(image.id());
    dto.setFilename(image.filename());
    dto.setContentType(image.contentType());
    dto.setSize(image.size());
    dto.setMain(image.isMain());
    return dto;
  }
}
