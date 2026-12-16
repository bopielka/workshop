package com.example.carshop.services;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.example.carshop.domain.entity.CarEntity;
import com.example.carshop.repositories.CarImageRepository;
import com.example.carshop.repositories.CarRepository;
import com.example.carshop.security.SecurityService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CarServiceTest {

  private final CarRepository carRepository = mock(CarRepository.class);
  private final CarImageRepository carImageRepository = mock(CarImageRepository.class);
  private final SecurityService securityService = mock(SecurityService.class);
  private final CarService carService = new CarService(carRepository, carImageRepository,
      securityService);

  private void givenCar(long id, boolean draft) {
    CarEntity car = new CarEntity();
    car.setId(id);
    car.setDraft(draft);
    when(carRepository.findById(id)).thenReturn(Optional.of(car));
    when(carImageRepository.findMetadataByCarIds(anyCollection())).thenReturn(List.of());
  }

  @Test
  void publishedCarIsVisibleToEveryone() {
    givenCar(1L, false);
    when(securityService.isManager()).thenReturn(false);
    assertThat(carService.getCarById(1L).getId()).isEqualTo(1L);
  }

  @Test
  void draftIsHiddenFromNonManagers() {
    givenCar(2L, true);
    when(securityService.isManager()).thenReturn(false);
    assertThatThrownBy(() -> carService.getCarById(2L)).isInstanceOf(ResponseStatusException.class)
        .extracting(e -> ((ResponseStatusException) e).getStatusCode())
        .isEqualTo(HttpStatus.NOT_FOUND);
  }

  @Test
  void draftFlagChangesWithoutTouchingTheRest() {
    givenCar(4L, true);
    assertThat(carService.setDraft(4L, false).isDraft()).isFalse();
    assertThat(carRepository.findById(4L)).hasValueSatisfying(car -> {
      assertThat(car.isDraft()).isFalse();
      assertThat(car.getId()).isEqualTo(4L);
    });
  }

  @Test
  void draftFlagOfMissingCarIsNotFound() {
    when(carRepository.findById(5L)).thenReturn(Optional.empty());
    assertThatThrownBy(() -> carService.setDraft(5L, false))
        .isInstanceOf(ResponseStatusException.class)
        .extracting(e -> ((ResponseStatusException) e).getStatusCode())
        .isEqualTo(HttpStatus.NOT_FOUND);
  }

  @Test
  void draftIsVisibleToManagers() {
    givenCar(3L, true);
    when(securityService.isManager()).thenReturn(true);
    assertThat(carService.getCarById(3L).isDraft()).isTrue();
  }
}
