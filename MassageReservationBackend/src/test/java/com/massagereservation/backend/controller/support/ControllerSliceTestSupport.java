package com.massagereservation.backend.controller.support;

import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.jpa.mapping.JpaMetamodelMappingContext;

/**
 * Common support for {@code @WebMvcTest} controller slices. {@code @EnableJpaAuditing} on the
 * {@code @SpringBootApplication} class is honoured even in slices, which would otherwise fail with
 * "JPA metamodel must not be empty"; the mocked mapping context satisfies the wiring.
 */
public abstract class ControllerSliceTestSupport {

  @MockBean protected JpaMetamodelMappingContext jpaMappingContext;
}
