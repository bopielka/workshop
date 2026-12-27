package com.example.carshop.security;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.CsrfConfigurer;
import org.springframework.security.core.annotation.AnnotationTemplateExpressionDefaults;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationEntryPointFailureHandler;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.csrf.CsrfFilter;

/**
 * Session login for the single administrator ({@link AdminProperties}).
 *
 * <ul>
 * <li>{@code POST /auth/login} (form fields {@code username}, {@code password}) – 204 or 401, or
 * 429 after too many failed ones ({@link LoginLimitFilter}), {@code POST /auth/logout} – 204,
 * {@code GET /auth/me} – see {@code AuthController}.</li>
 * <li>The session lives in the HttpOnly {@code JSESSIONID} cookie. Changing requests need the CSRF
 * token: the backend sets the {@code XSRF-TOKEN} cookie and Angular's HttpClient sends it back in
 * the {@code X-XSRF-TOKEN} header.</li>
 * <li>Only the reads in {@code PUBLIC_READS} are public, everything else needs a login. Roles are
 * checked on the controller methods with {@link RequiresRole}.</li>
 * </ul>
 */
@Configuration
@EnableMethodSecurity
@EnableConfigurationProperties(AdminProperties.class)
public class SecurityConfig {

  /** What visitors read; every other address needs a login. */
  private static final String[] PUBLIC_READS = { "/cars", "/cars/ranges", "/cars/recommended",
      "/cars/{id:[0-9]+}", "/cars/images/*" };

  @Bean
  SecurityFilterChain securityFilterChain(HttpSecurity http) {
    HttpStatusEntryPoint unauthorized = new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED);

    http.csrf(CsrfConfigurer::spa).addFilterAfter(new CsrfCookieFilter(), CsrfFilter.class)
        .addFilterBefore(new LoginLimitFilter(), UsernamePasswordAuthenticationFilter.class)
        .authorizeHttpRequests(auth -> auth.requestMatchers("/error", "/auth/**").permitAll()
            .requestMatchers(HttpMethod.GET, PUBLIC_READS).permitAll().anyRequest().authenticated())
        // a custom login page turns off the HTML pages Spring generates at /login and /logout
        .formLogin(login -> login.loginPage("/auth/login").loginProcessingUrl("/auth/login")
            .successHandler((request, response, authentication) -> response
                .setStatus(HttpStatus.NO_CONTENT.value()))
            .failureHandler(new AuthenticationEntryPointFailureHandler(unauthorized)))
        .logout(logout -> logout.logoutUrl("/auth/logout").logoutSuccessHandler(
            new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
        // 401 instead of a redirect to a login page, and no session for anonymous visitors
        .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(unauthorized))
        .requestCache(AbstractHttpConfigurer::disable);
    return http.build();
  }

  @Bean
  PasswordEncoder passwordEncoder() {
    return PasswordEncoderFactories.createDelegatingPasswordEncoder();
  }

  @Bean
  UserDetailsService userDetailsService(AdminProperties admin, PasswordEncoder passwordEncoder) {
    return new InMemoryUserDetailsManager(User.withUsername(admin.username())
        .password(passwordEncoder.encode(admin.password())).authorities(Roles.MANAGE_CARS).build());
  }

  /** Lets {@link RequiresRole} pass its value into the {@code @PreAuthorize} expression. */
  @Bean
  static AnnotationTemplateExpressionDefaults annotationTemplateExpressionDefaults() {
    return new AnnotationTemplateExpressionDefaults();
  }
}
