package com.fcp.integration.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fcp.integration.config.TopicConfig;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class BusinessKeyBuilder {

    public String buildBusinessKey(TopicConfig topicConfig, JsonNode payload) {
        List<String> fragments = topicConfig.getKeyFields()
                .stream()
                .map(field -> field + "=" + extractValue(payload, field))
                .collect(Collectors.toList());
        return String.join("|", fragments);
    }

    private String extractValue(JsonNode payload, String field) {
        JsonNode valueNode = payload.get(field);
        if (valueNode == null || valueNode.isNull()) {
            throw new IllegalArgumentException("Missing key field '%s' in payload".formatted(field));
        }
        String text = valueNode.asText();
        if (!StringUtils.hasText(text)) {
            throw new IllegalArgumentException("Empty key field '%s' in payload".formatted(field));
        }
        return text;
    }
}

