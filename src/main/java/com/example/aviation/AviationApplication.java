package com.example.aviation;

import com.example.aviation.config.AviationWeatherProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableConfigurationProperties(AviationWeatherProperties.class)
@EnableCaching
@EnableScheduling
public class AviationApplication {
    public static void main(String[] args) {
        SpringApplication.run(AviationApplication.class, args);
    }
}
