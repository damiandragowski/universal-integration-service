package com.fcp.integration.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fcp.integration.config.TopicConfig;
import com.fcp.integration.config.TopicConfigService;
import com.fcp.integration.service.TopicIngestionService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class TopicMessageListener {

    private static final Logger log = LoggerFactory.getLogger(TopicMessageListener.class);

    private final TopicConfigService topicConfigService;
    private final ObjectMapper objectMapper;
    private final TopicIngestionService topicIngestionService;

    public TopicMessageListener(TopicConfigService topicConfigService,
                                ObjectMapper objectMapper,
                                TopicIngestionService topicIngestionService) {
        this.topicConfigService = topicConfigService;
        this.objectMapper = objectMapper;
        this.topicIngestionService = topicIngestionService;
    }

    @KafkaListener(topics = "#{@topicConfigService.topicNames}", groupId = "${spring.kafka.consumer.group-id}")
    public void onMessage(ConsumerRecord<String, String> record) throws Exception {
        TopicConfig config = topicConfigService.getRequiredConfig(record.topic());
        try {
            JsonNode payload = objectMapper.readTree(record.value());
            topicIngestionService.ingest(config, payload, record);
        } catch (Exception ex) {
            log.error("Failed to process record topic={} partition={} offset={}", record.topic(), record.partition(), record.offset(), ex);
            topicIngestionService.recordFailure(record.topic());
            throw ex;
        }
    }
}

