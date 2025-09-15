package com.example.odsproducer;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(properties = {
    "spring.kafka.bootstrap-servers=localhost:9092",
    "app.kafka.topic=test-topic"
})
class OdsEventProducerServiceApplicationTest {

    @Test
    void contextLoads() {
    }
}
