package com.saida.claims.security;

import java.io.IOException;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfException;
import tools.jackson.databind.ObjectMapper;

@Configuration
class DemoSecurity {
    @Bean
    InMemoryUserDetailsManager demoUsers() {
        var encoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();
        return new InMemoryUserDetailsManager(
                User.withUsername("claimant").password(encoder.encode("claimant-demo")).roles("CLAIMANT").build(),
                User.withUsername("officer").password(encoder.encode("officer-demo")).roles("OFFICER").build()
        );
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http, ObjectMapper json) throws Exception {
        return http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/csrf").hasAnyRole("CLAIMANT", "OFFICER")
                        .requestMatchers("/api/officer/**").hasRole("OFFICER")
                        .requestMatchers(HttpMethod.GET, "/api/claims").hasRole("CLAIMANT")
                        .requestMatchers(HttpMethod.POST, "/api/claims").hasRole("CLAIMANT")
                        .requestMatchers(HttpMethod.POST, "/api/claims/{id}/information-responses").hasRole("CLAIMANT")
                        .requestMatchers(HttpMethod.GET, "/api/claims/{id}").hasAnyRole("CLAIMANT", "OFFICER")
                        .anyRequest().denyAll())
                .httpBasic(basic -> basic.authenticationEntryPoint((request, response, exception) -> {
                    response.setHeader("WWW-Authenticate", "Basic realm=\"claims-demo\"");
                    writeProblem(response, json, HttpStatus.UNAUTHORIZED, "Valid demo credentials are required.");
                }))
                .csrf(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .requestCache(cache -> cache.disable())
                .exceptionHandling(errors -> errors.accessDeniedHandler((request, response, exception) ->
                        writeProblem(response, json, HttpStatus.FORBIDDEN, exception instanceof CsrfException
                                ? "CSRF token missing or invalid." : "Access denied.")))
                .build();
    }

    private static void writeProblem(HttpServletResponse response, ObjectMapper json,
                                     HttpStatus status, String detail) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        json.writeValue(response.getOutputStream(), ProblemDetail.forStatusAndDetail(status, detail));
    }
}
