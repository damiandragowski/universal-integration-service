package com.fcp.integration.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fcp.integration.config.TopicConfig;
import com.fcp.integration.repository.TopicRecordRepository;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TopicIngestionService {

    private static final Logger log = LoggerFactory.getLogger(TopicIngestionService.class);

    private final BusinessKeyBuilder businessKeyBuilder;
    private final TopicRecordRepository topicRecordRepository;
    private final ElasticTopicIndexer elasticTopicIndexer;
    private final MeterRegistry meterRegistry;

    public TopicIngestionService(BusinessKeyBuilder businessKeyBuilder,
                                 TopicRecordRepository topicRecordRepository,
                                 ElasticTopicIndexer elasticTopicIndexer,
                                 MeterRegistry meterRegistry) {
        this.businessKeyBuilder = businessKeyBuilder;
        this.topicRecordRepository = topicRecordRepository;
        this.elasticTopicIndexer = elasticTopicIndexer;
        this.meterRegistry = meterRegistry;
    }

    public void ingest(TopicConfig config, JsonNode payload, ConsumerRecord<String, String> record) {
        String businessKey = businessKeyBuilder.buildBusinessKey(config, payload);
        topicRecordRepository.upsert(config, businessKey, payload, record);
        elasticTopicIndexer.indexDocument(config, businessKey, payload);
        incrementCounter("integration.records.processed", config.getName());
        log.debug("Processed record {} offset {} partition {}", config.getName(), record.offset(), record.partition());
    }

    public void recordFailure(String topic) {
        incrementCounter("integration.records.failed", topic);
    }

    private void incrementCounter(String metricName, String topic) {
        meterRegistry.counter(metricName, List.of(Tag.of("topic", topic))).increment();
    }
}

