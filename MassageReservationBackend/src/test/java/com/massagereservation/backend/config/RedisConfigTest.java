package com.massagereservation.backend.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.impl.LaissezFaireSubTypeValidator;
import com.massagereservation.backend.dto.response.CatalogItemResponse;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;

class RedisConfigTest {

  private final GenericJackson2JsonRedisSerializer serializer =
      new GenericJackson2JsonRedisSerializer(
          new ObjectMapper()
              .activateDefaultTyping(
                  LaissezFaireSubTypeValidator.instance,
                  ObjectMapper.DefaultTyping.EVERYTHING,
                  JsonTypeInfo.As.PROPERTY));

  @Test
  void listRoundTrip_preservesElements() {
    List<CatalogItemResponse> original =
        List.of(
            CatalogItemResponse.builder().id(1L).code("LOCAL").name("Local").build(),
            CatalogItemResponse.builder().id(2L).code("HOME").name("Domicilio").build());

    byte[] bytes = serializer.serialize(original);
    Object deserialized = serializer.deserialize(bytes);

    assertThat(deserialized).isInstanceOf(List.class);
    List<?> list = (List<?>) deserialized;
    assertThat(list).hasSize(2);
    assertThat(list.get(0)).isEqualTo(original.get(0));
    assertThat(list.get(1)).isEqualTo(original.get(1));
  }

  @Test
  void singleValueRoundTrip_keepsType() {
    CatalogItemResponse original = CatalogItemResponse.builder().id(7L).code("X").name("Y").build();

    byte[] bytes = serializer.serialize(original);
    Object deserialized = serializer.deserialize(bytes);

    assertThat(deserialized).isEqualTo(original);
  }
}
