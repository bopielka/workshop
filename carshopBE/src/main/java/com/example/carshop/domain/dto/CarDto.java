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

/**
 * A listing. A draft may miss anything; what is required to publish it is in the group
 * {@link Published}, checked by the service. The limits on the values always apply.
 */
public class CarDto {

  /** Validation group: what a published listing needs. */
  public interface Published {
  }

  private Long id;
  @NotBlank(groups = Published.class)
  private String model;
  @NotBlank(groups = Published.class)
  private String make;
  @NotNull(groups = Published.class)
  @Min(1886)
  private Integer yearOfProduction;
  @NotNull(groups = Published.class)
  @PositiveOrZero
  private Integer mileage;
  @NotNull(groups = Published.class)
  private FuelType fuelType;
  @NotNull(groups = Published.class)
  @Positive
  private Integer power;
  /** Engine capacity in cm³. */
  @NotNull(groups = Published.class)
  @Positive
  private Integer capacity;
  /** Null when it does not apply (a motorcycle, a quad). */
  @Min(1)
  @Max(9)
  private Integer doorCount;
  @NotNull(groups = Published.class)
  private GearboxType gearboxType;
  @NotNull(groups = Published.class)
  private BodyType bodyType;
  @NotBlank(groups = Published.class)
  private String description;
  @NotNull(groups = Published.class)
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

  /**
   * HTML from the editor; without any text (an emptied editor gives {@code
   *
  <p>
   *
  </p>
   * }) it is null.
   */
  public void setDescription(String description) {
    boolean hasText = description != null && !description.replaceAll("<[^>]*>", "").isBlank();
    this.description = hasText ? description : null;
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
