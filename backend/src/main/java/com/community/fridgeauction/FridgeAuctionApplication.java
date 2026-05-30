package com.community.fridgeauction;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class FridgeAuctionApplication {
    public static void main(String[] args) {
        SpringApplication.run(FridgeAuctionApplication.class, args);
    }
}
