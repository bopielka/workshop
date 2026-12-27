package com.example.carshop.controllers;

import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.example.carshop.domain.dto.CarDto;
import com.example.carshop.domain.dto.CarFilter;
import com.example.carshop.domain.dto.CarRangesDto;
import com.example.carshop.domain.dto.DraftStatusDto;
import com.example.carshop.domain.dto.PaginatedResponse;
import com.example.carshop.security.RequiresRole;
import com.example.carshop.security.Roles;
import com.example.carshop.services.CarService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/** Maps the requests; the responses, statuses included, come from {@link CarService}. */
@RestController
@RequestMapping("/cars")
public class CarController {

  private final CarService carService;

  public CarController(CarService carService) {
    this.carService = carService;
  }

  @RequiresRole(Roles.MANAGE_CARS)
  @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<CarDto> createCar(@Valid @RequestPart("car") CarDto carDto,
      @RequestPart(value = "images", required = false) List<MultipartFile> images) {
    return carService.saveCar(carDto, images);
  }

  /** Published cars; the filter's parameters: see {@link CarFilter}. */
  @GetMapping
  public ResponseEntity<PaginatedResponse<CarDto>> getCars(
      @RequestParam(defaultValue = "0") @Min(0) int page,
      @RequestParam(defaultValue = "12") @Min(1) @Max(100) int size, CarFilter filter) {
    return carService.getCarsPage(page, size, filter);
  }

  @GetMapping("/ranges")
  public ResponseEntity<CarRangesDto> getRanges() {
    return carService.getPublishedRanges();
  }

  @RequiresRole(Roles.MANAGE_CARS)
  @GetMapping("/manage")
  public ResponseEntity<PaginatedResponse<CarDto>> getCarsForManage(
      @RequestParam(defaultValue = "0") @Min(0) int page,
      @RequestParam(defaultValue = "12") @Min(1) @Max(100) int size,
      @RequestParam(defaultValue = "") String search) {
    return carService.getCarsPageForManage(page, size, search);
  }

  @GetMapping("/{id}")
  public ResponseEntity<CarDto> getCarById(@PathVariable Long id) {
    return carService.getCarById(id);
  }

  @RequiresRole(Roles.MANAGE_CARS)
  @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<CarDto> updateCar(@PathVariable Long id,
      @Valid @RequestPart("car") CarDto carDto,
      @RequestPart(value = "newImages", required = false) List<MultipartFile> newImages,
      @RequestPart(value = "keepImageIds", required = false) String keepImageIds,
      @RequestParam(defaultValue = "false") boolean newMainImage) {
    return carService.updateCar(id, carDto, newImages, keepImageIds, newMainImage);
  }

  /** Publishes a draft or takes a listing back to drafts, without touching anything else. */
  @RequiresRole(Roles.MANAGE_CARS)
  @PutMapping("/{id}/draft")
  public ResponseEntity<CarDto> setDraft(@PathVariable Long id,
      @Valid @RequestBody DraftStatusDto status) {
    return carService.setDraft(id, status.isDraft());
  }

  @RequiresRole(Roles.MANAGE_CARS)
  @DeleteMapping("/{id}")
  public ResponseEntity<Void> deleteCar(@PathVariable Long id) {
    return carService.deleteCar(id);
  }

  @GetMapping("/recommended")
  public ResponseEntity<List<CarDto>> getRecommendedCars() {
    return carService.getRecommendedCars();
  }

  @GetMapping("/images/{imageId}")
  public ResponseEntity<byte[]> getImage(@PathVariable Long imageId) {
    return carService.getImage(imageId);
  }
}
