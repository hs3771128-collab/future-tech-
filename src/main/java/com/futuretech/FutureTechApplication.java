package com.futuretech;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@SpringBootApplication
@EnableJpaAuditing
public class FutureTechApplication {

    public static void main(String[] args) {
        SpringApplication.run(FutureTechApplication.class, args);
    }

}
