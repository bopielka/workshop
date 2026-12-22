package com.example.carshop.controllers;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.example.carshop.security.SecurityConfig;
import com.example.carshop.security.SecurityService;

import jakarta.servlet.http.Cookie;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The login flow as the frontend does it: the first read sets the XSRF-TOKEN cookie, changing
 * requests send it back in the X-XSRF-TOKEN header.
 */
@WebMvcTest(controllers = AuthController.class, properties = { "app.admin.username=admin",
    "app.admin.password=test-password-123" })
@Import({ SecurityConfig.class, SecurityService.class })
class AuthControllerTest {

  @Autowired
  private MockMvc mvc;

  private static MockHttpServletRequestBuilder login(String password) {
    return post("/auth/login").param("username", "admin").param("password", password);
  }

  private static MockHttpServletRequestBuilder withCsrf(MockHttpServletRequestBuilder request,
      Cookie csrfCookie) {
    return request.cookie(csrfCookie).header("X-XSRF-TOKEN", csrfCookie.getValue());
  }

  private Cookie csrfCookie() throws Exception {
    MockHttpServletResponse response = mvc.perform(get("/auth/me"))
        .andExpect(status().isNoContent()).andReturn().getResponse();
    assertThat(response.getCookie("JSESSIONID")).isNull();
    Cookie cookie = response.getCookie("XSRF-TOKEN");
    assertThat(cookie).isNotNull();
    assertThat(cookie.isHttpOnly()).isFalse();
    return cookie;
  }

  @Test
  void adminLogsInAndOut() throws Exception {
    // a login needs the CSRF token from a read, and the right password
    mvc.perform(login("test-password-123")).andExpect(status().isForbidden());
    mvc.perform(login("test-password-123").cookie(csrfCookie())).andExpect(status().isForbidden());
    mvc.perform(withCsrf(login("wrong-password"), csrfCookie()))
        .andExpect(status().isUnauthorized());

    Cookie csrfCookie = csrfCookie();
    MvcResult login = mvc.perform(withCsrf(login("test-password-123"), csrfCookie))
        .andExpect(status().isNoContent()).andReturn();
    MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
    assertThat(session).isNotNull();

    // the login clears the CSRF cookie, the next request gets a new one
    assertThat(login.getResponse().getCookie("XSRF-TOKEN")).extracting(Cookie::getMaxAge)
        .isEqualTo(0);
    MockHttpServletResponse me = mvc.perform(get("/auth/me").session(session))
        .andExpect(status().isOk()).andExpect(jsonPath("$.username").value("admin"))
        .andExpect(jsonPath("$.roles.length()").value(1))
        .andExpect(jsonPath("$.roles[0]").value("manage-cars")).andReturn().getResponse();
    Cookie newCsrfCookie = me.getCookie("XSRF-TOKEN");
    assertThat(newCsrfCookie).isNotNull();

    mvc.perform(withCsrf(post("/auth/logout"), newCsrfCookie).session(session))
        .andExpect(status().isNoContent());
    assertThat(session.isInvalid()).isTrue();
  }

  @Test
  void guessingThePasswordIsStopped() throws Exception {
    for (int i = 0; i < 5; i++) {
      mvc.perform(withCsrf(login("guess-" + i), csrfCookie()).with(from("203.0.113.1")))
          .andExpect(status().isUnauthorized());
    }
    // now even the right one is not checked; from elsewhere the administrator still logs in
    mvc.perform(withCsrf(login("test-password-123"), csrfCookie()).with(from("203.0.113.1")))
        .andExpect(status().isTooManyRequests()).andExpect(header().exists("Retry-After"));
    mvc.perform(withCsrf(login("test-password-123"), csrfCookie()).with(from("203.0.113.2")))
        .andExpect(status().isNoContent());
  }

  private static RequestPostProcessor from(String address) {
    return request -> {
      request.setRemoteAddr(address);
      return request;
    };
  }
}
