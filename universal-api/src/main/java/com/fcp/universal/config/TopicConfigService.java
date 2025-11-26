package com.fcp.universal.config;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component("topicConfigService")
public class TopicConfigService {

    private static final Logger log = LoggerFactory.getLogger(TopicConfigService.class);

    private final IntegrationProperties properties;
    private final Map<String, TopicConfig> configByTopic = new ConcurrentHashMap<>();

    public TopicConfigService(IntegrationProperties properties) {
        this.properties = properties;
    }

    @PostConstruct
    void initialize() {
        configByTopic.clear();
        properties.getTopics().forEach(cfg -> configByTopic.put(cfg.getName(), cfg));
        log.info("Loaded {} topic configurations for API", configByTopic.size());
    }

    public TopicConfig getRequiredConfig(String topic) {
        TopicConfig config = configByTopic.get(topic);
        if (config == null) {
            throw new IllegalArgumentException("Unknown topic: " + topic);
        }
        return config;
    }

    public List<TopicConfig> getTopics() {
        return List.copyOf(configByTopic.values());
    }

    public String[] topicNames() {
        return configByTopic.keySet().toArray(new String[0]);
    }
}

