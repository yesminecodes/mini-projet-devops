package com.antigaspi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class AntigaspiApplication {
    public static void main(String[] args) {
        SpringApplication.run(AntigaspiApplication.class, args);
    }
}
