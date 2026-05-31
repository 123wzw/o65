package com.tacticalwargame;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class TacticalWargameApplication {

    public static void main(String[] args) {
        SpringApplication.run(TacticalWargameApplication.class, args);
    }
}
