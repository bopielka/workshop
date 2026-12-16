package com.example.carshop.controllers;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.example.carshop.security.Roles;
import com.example.carshop.security.SecurityConfig;
import com.example.carshop.security.SecurityService;
import com.example.carshop.services.CarService;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = CarController.class, properties = { "app.admin.username=admin",
    "app.admin.password=test-password-123" })
@Import({ SecurityConfig.class, SecurityService.class })
class CarControllerSecurityTest {

  @Autowired
  private MockMvc mvc;

  @MockitoBean
  private CarService carService;

  private static final String VALID_CAR = """
      {"model":"Corolla","make":"Toyota","yearOfProduction":2015,"mileage":1,"fuelType":"gasoline",
       "power":1,"capacity":1598,"doorCount":5,"gearboxType":"manual","bodyType":"sedan",
       "description":"d","price":1,"isDraft":false}
      """;

  private static RequestPostProcessor manager() {
    return user("admin").authorities(() -> Roles.MANAGE_CARS);
  }

  private static RequestPostProcessor userWithoutRole() {
    return user("someone").roles("USER");
  }

  @Test
  void publicReadsDoNotNeedLogin() throws Exception {
    mvc.perform(get("/cars")).andExpect(status().isOk());
    mvc.perform(get("/cars/latest")).andExpect(status().isOk());
    mvc.perform(get("/cars/7")).andExpect(status().isOk());
  }

  @Test
  void carDetailIsPublic() throws Exception {
    mvc.perform(get("/cars/7")).andExpect(status().isOk());
    verify(carService).getCarById(7L);
  }

  @Test
  void manageListNeedsManagerRole() throws Exception {
    mvc.perform(get("/cars/manage")).andExpect(status().isUnauthorized());
    mvc.perform(get("/cars/manage").with(userWithoutRole())).andExpect(status().isForbidden());
    mvc.perform(get("/cars/manage").with(manager())).andExpect(status().isOk());
  }

  @Test
  void writesNeedManagerRole() throws Exception {
    mvc.perform(delete("/cars/1").with(csrf())).andExpect(status().isUnauthorized());
    mvc.perform(delete("/cars/1").with(csrf()).with(userWithoutRole()))
        .andExpect(status().isForbidden());
    mvc.perform(delete("/cars/1").with(csrf()).with(manager())).andExpect(status().isNoContent());
    verify(carService).deleteCar(1L);

    // a valid body: @Valid arguments are resolved before the role check runs
    MockMultipartFile car = new MockMultipartFile("car", "", MediaType.APPLICATION_JSON_VALUE,
        VALID_CAR.getBytes());
    mvc.perform(multipart("/cars").file(car).with(csrf())).andExpect(status().isUnauthorized());
    mvc.perform(multipart("/cars").file(car).with(csrf()).with(userWithoutRole()))
        .andExpect(status().isForbidden());
    mvc.perform(multipart(HttpMethod.PUT, "/cars/1").file(car).with(csrf()).with(userWithoutRole()))
        .andExpect(status().isForbidden());
    verifyNoMoreInteractions(carService);
  }

  @Test
  void draftFlagNeedsManagerRole() throws Exception {
    String publish = "{\"isDraft\":false}";
    mvc.perform(
        put("/cars/1/draft").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(publish))
        .andExpect(status().isUnauthorized());
    mvc.perform(put("/cars/1/draft").with(csrf()).with(userWithoutRole())
        .contentType(MediaType.APPLICATION_JSON).content(publish))
        .andExpect(status().isForbidden());
    mvc.perform(put("/cars/1/draft").with(csrf()).with(manager())
        .contentType(MediaType.APPLICATION_JSON).content(publish)).andExpect(status().isOk());
    verify(carService).setDraft(1L, false);
    verifyNoMoreInteractions(carService);
  }

  @Test
  void draftFlagIsRequired() throws Exception {
    mvc.perform(put("/cars/1/draft").with(csrf()).with(manager())
        .contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isBadRequest());
    verifyNoMoreInteractions(carService);
  }

  @Test
  void writesWithoutCsrfTokenAreRejected() throws Exception {
    mvc.perform(delete("/cars/1").with(manager())).andExpect(status().isForbidden());
    verifyNoMoreInteractions(carService);
  }

  @Test
  void invalidCarIsRejected() throws Exception {
    MockMultipartFile car = new MockMultipartFile("car", "", MediaType.APPLICATION_JSON_VALUE,
        "{\"model\":\"Corolla\"}".getBytes());
    mvc.perform(multipart("/cars").file(car).with(csrf()).with(manager()))
        .andExpect(status().isBadRequest());
  }
}
