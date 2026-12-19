package com.example.restservice;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DateController {

  @GetMapping("/date")
  public Map<String, String> date() {
    return Map.of("date", LocalDate.now(ZoneOffset.UTC).toString());
  }
}

