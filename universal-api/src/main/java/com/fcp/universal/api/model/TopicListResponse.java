package com.fcp.universal.api.model;

import com.fcp.universal.config.TopicConfig;

import java.util.List;

public record TopicListResponse(List<TopicConfig> topics) {
}

