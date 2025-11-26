package com.fcp.universal.repository;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fcp.universal.api.model.TopicRecordDto;
import com.fcp.universal.config.TopicConfig;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

@Repository
public class TopicRecordReadRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public TopicRecordReadRepository(NamedParameterJdbcTemplate jdbcTemplate,
                                     ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public List<TopicRecordDto> findRecords(TopicConfig topicConfig, int limit, int offset) {
        String sql = """
                SELECT business_key,
                       payload,
                       kafka_topic,
                       kafka_partition,
                       kafka_offset
                FROM %s
                ORDER BY updated_at DESC
                LIMIT :limit OFFSET :offset
                """.formatted(topicConfig.getTableName());
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("limit", limit)
                .addValue("offset", offset);
        return jdbcTemplate.query(sql, params, this::mapRow);
    }

    public Optional<TopicRecordDto> findByBusinessKey(TopicConfig topicConfig, String businessKey) {
        String sql = """
                SELECT business_key,
                       payload,
                       kafka_topic,
                       kafka_partition,
                       kafka_offset
                FROM %s
                WHERE business_key = :businessKey
                """.formatted(topicConfig.getTableName());
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("businessKey", businessKey);
        return jdbcTemplate.query(sql, params, this::mapRow).stream().findFirst();
    }

    private TopicRecordDto mapRow(ResultSet rs, int rowNum) throws SQLException {
        JsonNode payload = toJsonNode(rs.getString("payload"));
        TopicRecordDto.KafkaMetadata metadata = new TopicRecordDto.KafkaMetadata(
                rs.getString("kafka_topic"),
                rs.getInt("kafka_partition"),
                rs.getLong("kafka_offset")
        );
        return new TopicRecordDto(rs.getString("business_key"), payload, metadata);
    }

    private JsonNode toJsonNode(String json) {
        try {
            return objectMapper.readTree(json);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to parse JSON payload", e);
        }
    }
}

