CREATE TABLE IF NOT EXISTS fcp_tm_ads_topic (
    id              BIGSERIAL PRIMARY KEY,
    business_key    TEXT        NOT NULL,
    payload         JSONB       NOT NULL,
    kafka_topic     TEXT        NOT NULL,
    kafka_partition INT         NOT NULL,
    kafka_offset    BIGINT      NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_fcp_tm_ads_topic_business_key
    ON fcp_tm_ads_topic (business_key);

CREATE INDEX IF NOT EXISTS idx_fcp_tm_ads_topic_payload_gin
    ON fcp_tm_ads_topic USING GIN (payload);

