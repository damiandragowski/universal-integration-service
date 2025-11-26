package com.fcp.universal.api.model;

import com.fasterxml.jackson.databind.JsonNode;

public record SearchResultDto(
        String topic,
        String businessKey,
        double score,
        JsonNode payload
) {
}

