package com.grandy;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class GrandyWebApplication {

    public static void main(String[] args) {
        SpringApplication.run(GrandyWebApplication.class, args);
    }

}
