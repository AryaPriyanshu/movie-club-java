package com.movieclub.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MovieClubApplication {
    public static void main(String[] args) {
        SpringApplication.run(MovieClubApplication.class, args);
    }
}
