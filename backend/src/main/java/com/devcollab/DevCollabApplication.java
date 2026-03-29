package com.devcollab;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class DevCollabApplication {
    public static void main(String[] args) {
        SpringApplication.run(DevCollabApplication.class, args);
    }
}
