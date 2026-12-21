package com.example.carshop.services;

import java.io.IOException;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;

import com.example.carshop.domain.dto.CarDto;
import com.example.carshop.domain.dto.CarFilter;
import com.example.carshop.security.Roles;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A listing's life against the real database (migrated by Flyway, entities validated against it):
 * the manager adds drafts and publishes them, visitors find them. Rolled back at the end.
 */
@SpringBootTest
@Transactional
class CarServiceTest {

  // a make no real listing has, so cars already in the database do not count
  private static final String MAKE = "Workflowtestmake";

  @Autowired
  private CarService carService;

  @AfterEach
  void logOut() {
    SecurityContextHolder.clearContext();
  }

  private static void asManager() {
    SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken
        .authenticated("admin", null, List.of(new SimpleGrantedAuthority(Roles.MANAGE_CARS))));
  }

  private static void asVisitor() {
    SecurityContextHolder.clearContext();
  }

  private Long addDraft(String model, int year, int mileage) throws IOException {
    CarDto car = new CarDto();
    car.setMake(MAKE);
    car.setModel(model);
    car.setYearOfProduction(year);
    car.setMileage(mileage);
    car.setDraft(true);
    var photo = new MockMultipartFile("images", "car.webp", "image/webp", new byte[] { 1 });
    return carService.saveCar(car, List.of(photo)).getBody().getId();
  }

  /** Models of the published test cars a visitor gets for the search and the ranges. */
  private List<String> visitorFinds(String search, Integer yearFrom, Integer yearTo,
      Integer mileageFrom, Integer mileageTo) {
    return carService
        .getCarsPage(0, 50, new CarFilter(search, yearFrom, yearTo, mileageFrom, mileageTo))
        .getBody().resources().stream().map(CarDto::getModel).toList();
  }

  private void assertHiddenFromVisitors(Long id) {
    assertThat(carService.getCarById(id).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
  }

  @Test
  void managerPublishesDraftsAndVisitorsFindThemByYearAndMileage() throws IOException {
    asManager();
    Long old = addDraft("Old", 2001, 250_000);
    Long mid = addDraft("Mid", 2010, 120_000);
    Long fresh = addDraft("New", 2020, 30_000);

    // drafts are the manager's: visitors neither list nor open them
    asVisitor();
    assertThat(visitorFinds(MAKE, null, null, null, null)).isEmpty();
    assertHiddenFromVisitors(mid);
    asManager();
    assertThat(carService.getCarById(mid).getBody().isDraft()).isTrue();

    for (Long id : List.of(old, mid, fresh)) {
      carService.setDraft(id, false);
    }

    asVisitor();
    assertThat(visitorFinds(MAKE, null, null, null, null)).containsExactlyInAnyOrder("Old", "Mid",
        "New");
    assertThat(carService.getCarById(mid).getBody().getModel()).isEqualTo("Mid");
    // the sliders span the published cars; the ranges include their ends, search ignores case
    var ranges = carService.getPublishedRanges().getBody();
    assertThat(ranges.minYear()).isLessThanOrEqualTo(2001);
    assertThat(ranges.maxYear()).isGreaterThanOrEqualTo(2020);
    assertThat(ranges.minMileage()).isLessThanOrEqualTo(30_000);
    assertThat(ranges.maxMileage()).isGreaterThanOrEqualTo(250_000);
    assertThat(visitorFinds("workflowTESTmake", 2010, 2020, null, 120_000))
        .containsExactlyInAnyOrder("Mid", "New");
    assertThat(visitorFinds(MAKE, null, null, 100_000, null)).containsExactlyInAnyOrder("Old",
        "Mid");
    assertThat(visitorFinds(MAKE, 2021, null, null, null)).isEmpty();

    // taken back to drafts, the listing disappears for visitors again
    asManager();
    carService.setDraft(mid, true);
    asVisitor();
    assertThat(visitorFinds(MAKE, null, null, null, null)).containsExactlyInAnyOrder("Old", "New");
    assertHiddenFromVisitors(mid);
  }
}
