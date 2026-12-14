package com.loveapp.couple;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class CoupleServerApplication {
    public static void main(String[] args) {
        SpringApplication.run(CoupleServerApplication.class, args);
    }
}
