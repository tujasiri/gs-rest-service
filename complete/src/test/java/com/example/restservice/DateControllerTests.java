package com.example.restservice;

import static org.junit.jupiter.api.Assertions.assertFalse;

import java.time.LocalDate;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.client.RestTestClient;

@SpringBootTest
@AutoConfigureRestTestClient
class DateControllerTests {

  @Autowired
  private RestTestClient restTestClient;

  @Test
  void dateEndpointReturnsCurrentUtcDate() {
    LocalDate before = LocalDate.now(ZoneOffset.UTC);

    restTestClient.get().uri("/date")
        .exchange()
        .expectStatus().isOk()
        .expectBody()
        .jsonPath("$.date").value(value -> {
          LocalDate actual = LocalDate.parse(value.toString());
          LocalDate after = LocalDate.now(ZoneOffset.UTC);
          assertFalse(actual.isBefore(before));
          assertFalse(actual.isAfter(after));
        });
  }
}

