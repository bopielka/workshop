package com.example.carshop.domain.dto;

import java.math.BigDecimal;
import java.util.List;

import com.example.carshop.domain.enums.BodyType;
import com.example.carshop.domain.enums.FuelType;
import com.example.carshop.domain.enums.GearboxType;
import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public class CarDto {

  private Long id;
  @NotBlank
  private String model;
  @NotBlank
  private String make;
  @NotNull
  @Min(1886)
  private Integer yearOfProduction;
  @NotNull
  @PositiveOrZero
  private Integer mileage;
  @NotNull
  private FuelType fuelType;
  @NotNull
  @Positive
  private Integer power;
  /** Engine capacity in cm³. */
  @NotNull
  @Positive
  private Integer capacity;
  /** Null when it does not apply (a motorcycle, a quad). */
  @Min(1)
  @Max(9)
  private Integer doorCount;
  @NotNull
  private GearboxType gearboxType;
  @NotNull
  private BodyType bodyType;
  @NotBlank
  private String description;
  @NotNull
  @PositiveOrZero
  private BigDecimal price;
  private boolean isDraft;
  private List<CarImageDto> images;

  public CarDto() {
  }

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public String getModel() {
    return model;
  }

  public void setModel(String model) {
    this.model = model;
  }

  public String getMake() {
    return make;
  }

  public void setMake(String make) {
    this.make = make;
  }

  public Integer getYearOfProduction() {
    return yearOfProduction;
  }

  public void setYearOfProduction(Integer yearOfProduction) {
    this.yearOfProduction = yearOfProduction;
  }

  public Integer getMileage() {
    return mileage;
  }

  public void setMileage(Integer mileage) {
    this.mileage = mileage;
  }

  public FuelType getFuelType() {
    return fuelType;
  }

  public void setFuelType(FuelType fuelType) {
    this.fuelType = fuelType;
  }

  public Integer getPower() {
    return power;
  }

  public void setPower(Integer power) {
    this.power = power;
  }

  public Integer getCapacity() {
    return capacity;
  }

  public void setCapacity(Integer capacity) {
    this.capacity = capacity;
  }

  public Integer getDoorCount() {
    return doorCount;
  }

  public void setDoorCount(Integer doorCount) {
    this.doorCount = doorCount;
  }

  public GearboxType getGearboxType() {
    return gearboxType;
  }

  public void setGearboxType(GearboxType gearboxType) {
    this.gearboxType = gearboxType;
  }

  public BodyType getBodyType() {
    return bodyType;
  }

  public void setBodyType(BodyType bodyType) {
    this.bodyType = bodyType;
  }

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public BigDecimal getPrice() {
    return price;
  }

  public void setPrice(BigDecimal price) {
    this.price = price;
  }

  @JsonProperty("isDraft")
  public boolean isDraft() {
    return isDraft;
  }

  public void setDraft(boolean isDraft) {
    this.isDraft = isDraft;
  }

  @JsonProperty("images")
  public List<CarImageDto> getImages() {
    return images;
  }

  public void setImages(List<CarImageDto> images) {
    this.images = images;
  }
}
