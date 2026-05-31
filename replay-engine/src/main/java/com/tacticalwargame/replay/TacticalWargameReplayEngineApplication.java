package com.tacticalwargame.replay;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EntityScan(basePackages = "com.tacticalwargame.replay.model")
@EnableJpaRepositories(basePackages = "com.tacticalwargame.replay.repository")
public class TacticalWargameReplayEngineApplication {

    public static void main(String[] args) {
        SpringApplication.run(TacticalWargameReplayEngineApplication.class, args);
    }
}
