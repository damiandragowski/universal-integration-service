package com.fcp.universal.api.model;

import com.fasterxml.jackson.databind.JsonNode;

public record TopicRecordDto(
        String businessKey,
        JsonNode payload,
        KafkaMetadata kafkaMetadata
) {
    public record KafkaMetadata(String topic, Integer partition, Long offset) {
    }
}

