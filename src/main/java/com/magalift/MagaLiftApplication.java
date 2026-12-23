package com.magalift;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class MagaLiftApplication {

    public static void main(String[] args) {
        SpringApplication.run(MagaLiftApplication.class, args);
    }
}
