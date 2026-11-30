package com.atendeai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.modulith.Modulithic;

@Modulithic(sharedModules = "shared")
@SpringBootApplication
public class AtendeAiApplication {

  public static void main(String[] args) {
    SpringApplication.run(AtendeAiApplication.class, args);
  }
}
