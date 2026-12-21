package com.example.carshop.services;

import java.math.BigDecimal;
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
import org.springframework.web.multipart.MultipartFile;

import com.example.carshop.domain.dto.CarDto;
import com.example.carshop.domain.dto.CarFilter;
import com.example.carshop.domain.enums.BodyType;
import com.example.carshop.domain.enums.FuelType;
import com.example.carshop.domain.enums.GearboxType;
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

  private static CarDto draft(String model, int year, int mileage) {
    CarDto car = new CarDto();
    car.setMake(MAKE);
    car.setModel(model);
    car.setYearOfProduction(year);
    car.setMileage(mileage);
    car.setFuelType(FuelType.GASOLINE);
    car.setPower(90);
    car.setCapacity(1400);
    car.setGearboxType(GearboxType.MANUAL);
    car.setBodyType(BodyType.QUAD);
    car.setDescription("<p>Sprawny</p>");
    car.setPrice(BigDecimal.TEN);
    car.setDraft(true);
    return car;
  }

  private static List<MultipartFile> photo() {
    return List.of(new MockMultipartFile("images", "car.webp", "image/webp", new byte[] { 1 }));
  }

  private Long addDraft(String model, int year, int mileage) {
    return carService.saveCar(draft(model, year, mileage), photo()).getBody().getId();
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
  void managerPublishesDraftsAndVisitorsFindThemByYearAndMileage() {
    asManager();
    Long old = addDraft("Old", 2001, 250_000);
    // started with only a name: it can be saved, but not published until it is complete
    CarDto unfinished = new CarDto();
    unfinished.setMake(MAKE);
    unfinished.setDescription("<p></p>");
    assertThat(carService.saveCar(unfinished, photo()).getStatusCode())
        .isEqualTo(HttpStatus.BAD_REQUEST);
    unfinished.setDraft(true);
    Long mid = carService.saveCar(unfinished, null).getBody().getId();
    assertThat(carService.setDraft(mid, false).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    CarDto complete = draft("Mid", 2010, 120_000);
    complete.setHighlights(List.of("Podgrzewane fotele", "Hak"));
    carService.updateCar(mid, complete, null, null);
    assertThat(carService.setDraft(mid, false).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    carService.updateCar(mid, complete, photo(), null);
    Long fresh = addDraft("New", 2020, 30_000);

    // drafts are the manager's: visitors neither list nor open them
    asVisitor();
    assertThat(visitorFinds(MAKE, null, null, null, null)).isEmpty();
    assertHiddenFromVisitors(mid);
    asManager();
    assertThat(carService.getCarById(mid).getBody().isDraft()).isTrue();

    for (Long id : List.of(old, mid, fresh)) {
      assertThat(carService.setDraft(id, false).getStatusCode()).isEqualTo(HttpStatus.OK);
    }
    // a published listing cannot lose its photos
    complete.setDraft(false);
    assertThat(carService.updateCar(mid, complete, null, null).getStatusCode())
        .isEqualTo(HttpStatus.BAD_REQUEST);

    asVisitor();
    assertThat(visitorFinds(MAKE, null, null, null, null)).containsExactlyInAnyOrder("Old", "Mid",
        "New");
    assertThat(carService.getCarById(mid).getBody().getModel()).isEqualTo("Mid");
    assertThat(carService.getCarById(mid).getBody().getHighlights())
        .containsExactly("Podgrzewane fotele", "Hak");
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
