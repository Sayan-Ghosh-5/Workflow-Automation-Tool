package com.example.prsummarizer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class PrSummarizerApplication {

    public static void main(String[] args) {
        SpringApplication.run(PrSummarizerApplication.class, args);
    }
}
