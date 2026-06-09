package com.hukopets;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class HukopetsManagerApplication {
    public static void main(String[] args) {
        SpringApplication.run(HukopetsManagerApplication.class, args);
    }
}
