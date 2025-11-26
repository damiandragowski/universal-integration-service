package com.fcp.integration.repository;

import com.fasterxml.jackson.databind.JsonNode;
import com.fcp.integration.config.TopicConfig;
import org.apache.commons.lang3.Validate;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class TopicRecordRepository {

    private final JdbcTemplate jdbcTemplate;

    public TopicRecordRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void upsert(TopicConfig topicConfig, String businessKey, JsonNode payload, ConsumerRecord<String, String> record) {
        Validate.notBlank(topicConfig.getTableName(), "Table name must not be blank");
        String sql = """
                INSERT INTO %s (business_key, payload, kafka_topic, kafka_partition, kafka_offset)
                VALUES (?, ?::jsonb, ?, ?, ?)
                ON CONFLICT (business_key)
                DO UPDATE SET payload        = excluded.payload,
                              kafka_topic    = excluded.kafka_topic,
                              kafka_partition= excluded.kafka_partition,
                              kafka_offset   = excluded.kafka_offset,
                              updated_at     = NOW();
                """.formatted(topicConfig.getTableName());

        jdbcTemplate.update(sql, ps -> {
            ps.setString(1, businessKey);
            ps.setString(2, payload.toString());
            ps.setString(3, record.topic());
            ps.setInt(4, record.partition());
            ps.setLong(5, record.offset());
        });
    }
}

