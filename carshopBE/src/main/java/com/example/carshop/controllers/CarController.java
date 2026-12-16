package com.example.carshop.controllers;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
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
import com.example.carshop.domain.dto.DraftStatusDto;
import com.example.carshop.domain.dto.PaginatedResponse;
import com.example.carshop.security.RequiresRole;
import com.example.carshop.security.Roles;
import com.example.carshop.services.CarService;

import jakarta.validation.Valid;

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
      @RequestPart(value = "images", required = false) List<MultipartFile> images)
      throws IOException {
    return ResponseEntity.status(HttpStatus.CREATED).body(carService.saveCar(carDto, images));
  }

  @GetMapping
  public ResponseEntity<PaginatedResponse<CarDto>> getCars(
      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "12") int size,
      @RequestParam(defaultValue = "") String search) {
    return ResponseEntity.ok(carService.getCarsPage(page, size, search));
  }

  @RequiresRole(Roles.MANAGE_CARS)
  @GetMapping("/manage")
  public ResponseEntity<PaginatedResponse<CarDto>> getCarsForManage(
      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "12") int size,
      @RequestParam(defaultValue = "") String search) {
    return ResponseEntity.ok(carService.getCarsPageForManage(page, size, search));
  }

  @GetMapping("/{id}")
  public ResponseEntity<CarDto> getCarById(@PathVariable Long id) {
    return ResponseEntity.ok(carService.getCarById(id));
  }

  @RequiresRole(Roles.MANAGE_CARS)
  @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<CarDto> updateCar(@PathVariable Long id,
      @Valid @RequestPart("car") CarDto carDto,
      @RequestPart(value = "newImages", required = false) List<MultipartFile> newImages,
      @RequestPart(value = "keepImageIds", required = false) String keepImageIds)
      throws IOException {
    return ResponseEntity.ok(carService.updateCar(id, carDto, newImages, keepImageIds));
  }

  /** Publishes a draft or takes a listing back to drafts, without touching anything else. */
  @RequiresRole(Roles.MANAGE_CARS)
  @PutMapping("/{id}/draft")
  public ResponseEntity<CarDto> setDraft(@PathVariable Long id,
      @Valid @RequestBody DraftStatusDto status) {
    return ResponseEntity.ok(carService.setDraft(id, status.isDraft()));
  }

  @RequiresRole(Roles.MANAGE_CARS)
  @DeleteMapping("/{id}")
  public ResponseEntity<Void> deleteCar(@PathVariable Long id) {
    carService.deleteCar(id);
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/latest")
  public ResponseEntity<List<CarDto>> getLatestCars() {
    return ResponseEntity.ok(carService.getLatestCars());
  }

  @GetMapping("/images/{imageId}")
  public ResponseEntity<byte[]> getImage(@PathVariable Long imageId) {
    Map.Entry<String, byte[]> image = carService.getImageData(imageId);
    return ResponseEntity.ok().contentType(MediaType.parseMediaType(image.getKey()))
        .body(image.getValue());
  }
}
