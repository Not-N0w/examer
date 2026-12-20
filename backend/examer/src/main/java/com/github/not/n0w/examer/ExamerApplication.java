package com.github.not.n0w.examer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class ExamerApplication {

    public static void main(String[] args) {
        SpringApplication.run(ExamerApplication.class, args);
    }

}
