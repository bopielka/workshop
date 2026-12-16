package com.example.carshop.controllers;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.example.carshop.security.KeycloakRolesConverter;
import com.example.carshop.security.SecurityConfig;
import com.example.carshop.security.SecurityService;
import com.example.carshop.services.CarService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CarController.class)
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

  private static JwtRequestPostProcessor manager() {
    return jwt().authorities(new SimpleGrantedAuthority("manage-cars"));
  }

  @Test
  void publicReadsDoNotNeedToken() throws Exception {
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
    mvc.perform(get("/cars/manage").with(jwt())).andExpect(status().isForbidden());
    mvc.perform(get("/cars/manage").with(manager())).andExpect(status().isOk());
  }

  @Test
  void writesNeedManagerRole() throws Exception {
    mvc.perform(delete("/cars/1")).andExpect(status().isUnauthorized());
    mvc.perform(delete("/cars/1").with(jwt())).andExpect(status().isForbidden());
    mvc.perform(delete("/cars/1").with(manager())).andExpect(status().isNoContent());
    verify(carService).deleteCar(1L);

    // a valid body: @Valid arguments are resolved before the role check runs
    MockMultipartFile car = new MockMultipartFile("car", "", MediaType.APPLICATION_JSON_VALUE,
        VALID_CAR.getBytes());
    mvc.perform(multipart("/cars").file(car)).andExpect(status().isUnauthorized());
    mvc.perform(multipart("/cars").file(car).with(jwt())).andExpect(status().isForbidden());
    mvc.perform(multipart(HttpMethod.PUT, "/cars/1").file(car).with(jwt()))
        .andExpect(status().isForbidden());
    verifyNoMoreInteractions(carService);
  }

  @Test
  void invalidCarIsRejected() throws Exception {
    MockMultipartFile car = new MockMultipartFile("car", "", MediaType.APPLICATION_JSON_VALUE,
        "{\"model\":\"Corolla\"}".getBytes());
    mvc.perform(multipart("/cars").file(car).with(manager())).andExpect(status().isBadRequest());
  }

  @Test
  void keycloakRealmAndClientRolesBecomeAuthorities() {
    Jwt token = Jwt.withTokenValue("token").header("alg", "none")
        .claim("realm_access", Map.of("roles", List.of("manage-cars")))
        .claim("resource_access", Map.of("account", Map.of("roles", List.of("view-profile"))))
        .build();

    assertThat(new KeycloakRolesConverter().convert(token))
        .extracting(GrantedAuthority::getAuthority)
        .containsExactlyInAnyOrder("manage-cars", "view-profile");
  }
}
