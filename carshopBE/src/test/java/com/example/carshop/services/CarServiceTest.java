package com.example.carshop.services;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Base64;
import java.util.List;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.example.carshop.domain.dto.CarDto;
import com.example.carshop.domain.dto.CarFilter;
import com.example.carshop.domain.dto.CarImageDto;
import com.example.carshop.domain.enums.BodyType;
import com.example.carshop.domain.enums.FuelType;
import com.example.carshop.domain.enums.GearboxType;
import com.example.carshop.repositories.CarRepository;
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

  @Autowired
  private CarRepository carRepository;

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
    return List.of(new MockMultipartFile("images", "car.webp", "image/webp",
        Base64.getDecoder().decode("UklGRiIAAABXRUJQVlA4IBYAAAAwAQCdASoBAAEADsD+JaQAA3AAAAAA")));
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

  private static MultipartFile png(int width, int height) throws IOException {
    ByteArrayOutputStream file = new ByteArrayOutputStream();
    ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), "png", file);
    return new MockMultipartFile("images", "car.png", "image/png", file.toByteArray());
  }

  /** Width and height of the photo as visitors download it. */
  private List<Integer> downloadedSize(Long imageId) throws IOException {
    var response = carService.getImage(imageId);
    assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.IMAGE_JPEG);
    BufferedImage image = ImageIO.read(new ByteArrayInputStream(response.getBody()));
    return List.of(image.getWidth(), image.getHeight());
  }

  private static List<Long> imageIds(CarDto car) {
    return car.getImages().stream().map(CarImageDto::getId).toList();
  }

  private static Long mainImageId(CarDto car) {
    List<CarImageDto> main = car.getImages().stream().filter(CarImageDto::isMain).toList();
    assertThat(main).hasSize(1);
    return main.getFirst().getId();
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
    carService.updateCar(mid, complete, null, null, false);
    assertThat(carService.setDraft(mid, false).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    carService.updateCar(mid, complete, photo(), null, false);
    Long fresh = addDraft("New", 2020, 30_000);

    // drafts are the manager's: visitors neither list nor open them
    asVisitor();
    assertThat(visitorFinds(MAKE, null, null, null, null)).isEmpty();
    assertHiddenFromVisitors(mid);
    asManager();
    assertThat(carService.getCarById(mid).getBody().isDraft()).isTrue();
    assertThat(carService.getCarsPageForManage(0, 50, MAKE.toUpperCase()).getBody().resources())
        .extracting(CarDto::getId).containsExactly(fresh, mid, old);
    assertThat(carService.getCarsPageForManage(0, 50, "").getBody().resources())
        .extracting(CarDto::getId).contains(fresh, mid, old);

    for (Long id : List.of(old, mid, fresh)) {
      assertThat(carService.setDraft(id, false).getStatusCode()).isEqualTo(HttpStatus.OK);
    }
    // a published listing cannot lose its photos
    complete.setDraft(false);
    assertThat(carService.updateCar(mid, complete, null, null, false).getStatusCode())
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

  /** Models of the cars a visitor sees on the homepage. */
  private List<String> homepageShows() {
    return carService.getRecommendedCars().getBody().stream().map(CarDto::getModel).toList();
  }

  @Test
  void homepageShowsPromotedCarsAndWithoutThemTheMostExpensive() {
    // promoted cars already in the database do not count
    carRepository.findAll().forEach(car -> car.setPromoted(false));
    asManager();
    CarDto cheap = draft("Cheap", 2005, 200_000);
    cheap.setPromoted(true);
    Long cheapId = carService.saveCar(cheap, photo()).getBody().getId();
    String photoId = String.valueOf(imageIds(carService.getCarById(cheapId).getBody()).getFirst());
    for (int i = 1; i <= 6; i++) {
      CarDto expensive = draft("Expensive " + i, 2020, 10_000);
      expensive.setPrice(BigDecimal.valueOf(900_000_000L + i));
      expensive.setDraft(false);
      carService.saveCar(expensive, photo());
    }
    List<String> mostExpensive = List.of("Expensive 6", "Expensive 5", "Expensive 4", "Expensive 3",
        "Expensive 2");

    // a promoted draft is still hidden; once published, only the promoted car is shown
    asVisitor();
    assertThat(homepageShows()).isEqualTo(mostExpensive);
    asManager();
    carService.setDraft(cheapId, false);
    asVisitor();
    assertThat(homepageShows()).containsExactly("Cheap");

    // no longer promoted
    asManager();
    cheap.setDraft(false);
    cheap.setPromoted(false);
    carService.updateCar(cheapId, cheap, null, photoId, false);
    asVisitor();
    assertThat(homepageShows()).isEqualTo(mostExpensive);
  }

  @Test
  void managerChangesThePhotosOfAListing() throws IOException {
    asManager();
    CarDto car = draft("Photos", 2015, 90_000);
    // a file that only pretends to be a photo
    MultipartFile fake = new MockMultipartFile("images", "car.png", "image/png", new byte[] { 1 });
    assertThat(carService.saveCar(car, List.of(fake)).getStatusCode())
        .isEqualTo(HttpStatus.BAD_REQUEST);

    CarDto saved = carService.saveCar(car, List.of(png(2400, 1200), png(400, 300))).getBody();
    Long id = saved.getId();
    Long first = imageIds(saved).get(0);
    Long second = imageIds(saved).get(1);
    assertThat(mainImageId(saved)).isEqualTo(first);
    assertThat(downloadedSize(first)).containsExactly(1920, 960);
    assertThat(downloadedSize(second)).containsExactly(400, 300);

    // the photos of a draft are the manager's too
    asVisitor();
    assertThat(carService.getImage(first).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    asManager();
    carService.setDraft(id, false);
    asVisitor();
    assertThat(carService.getImage(first).getStatusCode()).isEqualTo(HttpStatus.OK);

    // the second one becomes the main one, then a new one does; the first one is removed
    asManager();
    car.setDraft(false);
    CarDto swapped = carService.updateCar(id, car, null, second + "," + first, false).getBody();
    assertThat(imageIds(swapped)).containsExactly(first, second);
    assertThat(mainImageId(swapped)).isEqualTo(second);
    CarDto replaced = carService
        .updateCar(id, car, List.of(png(300, 200)), String.valueOf(second), true).getBody();
    assertThat(imageIds(replaced)).hasSize(2).contains(second).doesNotContain(first);
    assertThat(downloadedSize(mainImageId(replaced))).containsExactly(300, 200);

    // a refused change leaves them as they were
    assertThat(
        carService.updateCar(id, car, List.of(fake), String.valueOf(second), true).getStatusCode())
        .isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(imageIds(carService.getCarById(id).getBody())).isEqualTo(imageIds(replaced));

    assertThat(carService.deleteCar(id).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    assertHiddenFromVisitors(id);
  }
}
