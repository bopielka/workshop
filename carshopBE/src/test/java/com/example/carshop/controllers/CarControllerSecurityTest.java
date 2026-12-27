package com.example.carshop.controllers;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.example.carshop.security.Roles;
import com.example.carshop.security.SecurityConfig;
import com.example.carshop.security.SecurityService;
import com.example.carshop.services.CarService;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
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

  // without doorCount, the only field that may be left out
  private static final String VALID_CAR = """
      {"model":"Raptor","make":"Yamaha","yearOfProduction":2015,"mileage":1,"fuelType":"gasoline",
       "power":1,"capacity":686,"gearboxType":"manual","bodyType":"quad",
       "description":"d","price":1,"isDraft":false}
      """;

  private static final String PUBLISH = "{\"isDraft\":false}";

  private static RequestPostProcessor manager() {
    return user("admin").authorities(() -> Roles.MANAGE_CARS);
  }

  private static RequestPostProcessor userWithoutRole() {
    return user("someone").roles("USER");
  }

  @Test
  void visitorBrowsesButCannotChangeListings() throws Exception {
    mvc.perform(get("/cars")).andExpect(status().isOk());
    mvc.perform(get("/cars/ranges")).andExpect(status().isOk());
    mvc.perform(get("/cars/recommended")).andExpect(status().isOk());
    mvc.perform(get("/cars/7")).andExpect(status().isOk());
    verify(carService).getCarById(7L);
    // a read is not public unless SecurityConfig says so, and nobody asks for all the cars at once
    mvc.perform(get("/cars/7/notes")).andExpect(status().isUnauthorized());
    mvc.perform(get("/cars?size=1000000")).andExpect(status().isBadRequest());
    mvc.perform(get("/cars?page=-1")).andExpect(status().isBadRequest());

    // a valid body: @Valid arguments are resolved before the role check runs
    MockMultipartFile car = new MockMultipartFile("car", "", MediaType.APPLICATION_JSON_VALUE,
        VALID_CAR.getBytes());
    mvc.perform(get("/cars/manage")).andExpect(status().isUnauthorized());
    mvc.perform(multipart("/cars").file(car).with(csrf())).andExpect(status().isUnauthorized());
    mvc.perform(delete("/cars/1").with(csrf())).andExpect(status().isUnauthorized());
    mvc.perform(
        put("/cars/1/draft").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(PUBLISH))
        .andExpect(status().isUnauthorized());
    verify(carService, never()).deleteCar(any());
    verify(carService, never()).setDraft(any(), anyBoolean());
    verify(carService, never()).saveCar(any(), any());
  }

  @Test
  void onlyManagerChangesListingsAndOnlyWithCsrfToken() throws Exception {
    MockMultipartFile car = new MockMultipartFile("car", "", MediaType.APPLICATION_JSON_VALUE,
        VALID_CAR.getBytes());
    mvc.perform(get("/cars/manage").with(userWithoutRole())).andExpect(status().isForbidden());
    mvc.perform(multipart("/cars").file(car).with(csrf()).with(userWithoutRole()))
        .andExpect(status().isForbidden());
    mvc.perform(multipart(HttpMethod.PUT, "/cars/1").file(car).with(csrf()).with(userWithoutRole()))
        .andExpect(status().isForbidden());
    mvc.perform(delete("/cars/1").with(csrf()).with(userWithoutRole()))
        .andExpect(status().isForbidden());
    mvc.perform(delete("/cars/1").with(manager())).andExpect(status().isForbidden());
    verifyNoMoreInteractions(carService);

    mvc.perform(get("/cars/manage").with(manager())).andExpect(status().isOk());
    mvc.perform(put("/cars/1/draft").with(csrf()).with(manager())
        .contentType(MediaType.APPLICATION_JSON).content(PUBLISH)).andExpect(status().isOk());
    verify(carService).setDraft(1L, false);
    when(carService.deleteCar(1L)).thenReturn(ResponseEntity.noContent().build());
    mvc.perform(delete("/cars/1").with(csrf()).with(manager())).andExpect(status().isNoContent());
    verify(carService).deleteCar(1L);

    // impossible values do not reach the service, not even in a draft
    MockMultipartFile impossible = new MockMultipartFile("car", "",
        MediaType.APPLICATION_JSON_VALUE, "{\"power\":-1,\"isDraft\":true}".getBytes());
    mvc.perform(multipart("/cars").file(impossible).with(csrf()).with(manager()))
        .andExpect(status().isBadRequest());
    verify(carService, never()).saveCar(any(), any());
    mvc.perform(multipart("/cars").file(car).with(csrf()).with(manager()))
        .andExpect(status().isOk());
    verify(carService).saveCar(any(), any());
  }
}
