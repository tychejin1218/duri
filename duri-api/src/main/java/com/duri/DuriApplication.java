package com.duri;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Duri API 애플리케이션 진입점
 */
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableJpaAuditing
public class DuriApplication {

  public static void main(String[] args) {
    SpringApplication.run(DuriApplication.class, args);
  }
}
