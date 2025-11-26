package com.fcp.universal.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fcp.universal.api.model.SearchRequestDto;
import com.fcp.universal.api.model.SearchResponseDto;
import com.fcp.universal.api.model.SearchResultDto;
import com.fcp.universal.config.TopicConfig;
import com.fcp.universal.config.TopicConfigService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.stereotype.Service;

import java.util.List;

import org.springframework.data.elasticsearch.client.elc.NativeQuery;

@Service
public class SearchService {

    private final TopicConfigService topicConfigService;
    private final ElasticsearchOperations elasticsearchOperations;
    private final ObjectMapper objectMapper;

    public SearchService(TopicConfigService topicConfigService,
                         ElasticsearchOperations elasticsearchOperations,
                         ObjectMapper objectMapper) {
        this.topicConfigService = topicConfigService;
        this.elasticsearchOperations = elasticsearchOperations;
        this.objectMapper = objectMapper;
    }

    public SearchResponseDto search(SearchRequestDto request) {
        if (StringUtils.isBlank(request.query())) {
            throw new IllegalArgumentException("query must not be blank");
        }
        int limit = request.resolveLimit();

        List<TopicConfig> targets = selectTopics(request.topics());
        String[] indices = targets.stream().map(TopicConfig::getIndexName).toArray(String[]::new);
        IndexCoordinates coordinates = IndexCoordinates.of(indices);

        NativeQuery query = NativeQuery.builder()
                .withQuery(q -> q.multiMatch(m -> m
                        .query(request.query())
                        // search across all indexed fields instead of assuming a 'payload' wrapper
                        .fields("*")
                        ))
                .withPageable(PageRequest.of(0, limit))
                .build();

        SearchHits<?> hits = elasticsearchOperations.search(query, Object.class, coordinates);
        List<SearchResultDto> results = hits.getSearchHits().stream()
                .map(hit -> mapToResult(hit))
                .toList();

        return new SearchResponseDto(results);
    }

    private List<TopicConfig> selectTopics(List<String> requestedTopics) {
        if (requestedTopics == null || requestedTopics.isEmpty()) {
            return topicConfigService.getTopics();
        }
        return requestedTopics.stream()
                .map(topicConfigService::getRequiredConfig)
                .toList();
    }

    private SearchResultDto mapToResult(SearchHit<?> hit) {
        JsonNode payload = objectMapper.valueToTree(hit.getContent());
        String topic = hit.getIndex();
        String businessKey = hit.getId();
        double score = hit.getScore();
        return new SearchResultDto(topic, businessKey, score, payload);
    }
}
