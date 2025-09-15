package com.example.odsproducer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.kafka.annotation.EnableKafka;

@SpringBootApplication
@EnableKafka
public class OdsEventProducerServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(OdsEventProducerServiceApplication.class, args);
    }
}
