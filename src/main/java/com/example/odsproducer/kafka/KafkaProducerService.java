package com.example.odsproducer.kafka;

import com.example.odsproducer.model.Event;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
public class KafkaProducerService {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String topicName;

    public KafkaProducerService(KafkaTemplate<String, Object> kafkaTemplate,
                               @Value("${app.kafka.topic:ods-events}") String topicName) {
        this.kafkaTemplate = kafkaTemplate;
        this.topicName = topicName;
    }

    public CompletableFuture<SendResult<String, Object>> publishEvent(Event event) {
        String partitionKey = event.getConversationId().toString();
        
        log.info("Publishing event to Kafka - EventId: {}, ConversationId: {}, Channel: {}, EventType: {}", 
                event.getEventId(), event.getConversationId(), event.getChannel(), event.getEventType());

        CompletableFuture<SendResult<String, Object>> future = kafkaTemplate.send(topicName, partitionKey, event);
        
        future.whenComplete((result, ex) -> {
            if (ex == null) {
                log.info("Successfully published event to Kafka - EventId: {}, Partition: {}, Offset: {}", 
                        event.getEventId(), 
                        result.getRecordMetadata().partition(), 
                        result.getRecordMetadata().offset());
            } else {
                log.error("Failed to publish event to Kafka - EventId: {}, Error: {}", 
                        event.getEventId(), ex.getMessage(), ex);
            }
        });

        return future;
    }

    public void publishEventSync(Event event) throws Exception {
        String partitionKey = event.getConversationId().toString();
        
        log.info("Publishing event synchronously to Kafka - EventId: {}, ConversationId: {}", 
                event.getEventId(), event.getConversationId());

        try {
            SendResult<String, Object> result = kafkaTemplate.send(topicName, partitionKey, event).get();
            log.info("Successfully published event synchronously - EventId: {}, Partition: {}, Offset: {}", 
                    event.getEventId(), 
                    result.getRecordMetadata().partition(), 
                    result.getRecordMetadata().offset());
        } catch (Exception e) {
            log.error("Failed to publish event synchronously - EventId: {}, Error: {}", 
                    event.getEventId(), e.getMessage(), e);
            throw e;
        }
    }
}
