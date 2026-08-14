package com.massagereservation.backend.controller.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

/** Enables {@code @PreAuthorize} evaluation in {@code @WebMvcTest} slices. */
@TestConfiguration
@EnableMethodSecurity
public class MethodSecurityTestConfig {}
