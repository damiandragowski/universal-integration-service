package com.fcp.integration.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.List;

@Validated
@ConfigurationProperties(prefix = "integration")
public class IntegrationProperties {

    @NotEmpty
    private final List<@Valid TopicConfig> topics = new ArrayList<>();

    public List<TopicConfig> getTopics() {
        return topics;
    }
}

