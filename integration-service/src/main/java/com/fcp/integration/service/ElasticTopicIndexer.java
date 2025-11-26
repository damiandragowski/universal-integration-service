package com.fcp.integration.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fcp.integration.config.TopicConfig;
import com.fcp.integration.config.TopicConfigService;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.IndexOperations;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.data.elasticsearch.core.query.IndexQuery;
import org.springframework.data.elasticsearch.core.query.IndexQueryBuilder;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Map;

@Component
public class ElasticTopicIndexer {

    private static final Logger log = LoggerFactory.getLogger(ElasticTopicIndexer.class);

    private final ElasticsearchOperations elasticsearchOperations;
    private final TopicConfigService topicConfigService;
    private final ObjectMapper objectMapper;

    public ElasticTopicIndexer(ElasticsearchOperations elasticsearchOperations,
                               TopicConfigService topicConfigService,
                               ObjectMapper objectMapper) {
        this.elasticsearchOperations = elasticsearchOperations;
        this.topicConfigService = topicConfigService;
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    void ensureIndexesExist() {
        if (elasticsearchOperations == null) {
            log.warn("ElasticsearchOperations bean is missing; skipping index checks");
            return;
        }

        topicConfigService.getTopics().forEach(config -> {
            IndexOperations indexOps = safeIndexOps(config.getIndexName());
            if (indexOps == null) {
                return;
            }
            try {
                if (!indexOps.exists()) {
                    log.info("Creating Elasticsearch index {}", config.getIndexName());
                    indexOps.create();
                }
            } catch (Exception ex) {
                log.warn("Unable to verify/create index {}: {}", config.getIndexName(), ex.getMessage());
            }
        });
    }

    public void indexDocument(TopicConfig config, String businessKey, JsonNode payload) {
        if (elasticsearchOperations == null) {
            log.debug("ElasticsearchOperations missing; skipping indexing for key {}", businessKey);
            return;
        }
        Map<String, Object> document = convertToMap(payload);
        IndexCoordinates coordinates = IndexCoordinates.of(config.getIndexName());
        IndexQuery query = new IndexQueryBuilder()
                .withId(businessKey)
                .withObject(document)
                .build();
        elasticsearchOperations.index(query, coordinates);
    }

    private IndexOperations safeIndexOps(String indexName) {
        try {
            IndexCoordinates coordinates = IndexCoordinates.of(indexName);
            return elasticsearchOperations.indexOps(coordinates);
        } catch (Exception ex) {
            log.warn("Failed to obtain IndexOperations for {}: {}", indexName, ex.getMessage());
            return null;
        }
    }

    private Map<String, Object> convertToMap(JsonNode payload) {
        try {
            return objectMapper.readValue(payload.traverse(), new TypeReference<>() {
            });
        } catch (IOException e) {
            throw new IllegalStateException("Failed to convert payload to map", e);
        }
    }
}

