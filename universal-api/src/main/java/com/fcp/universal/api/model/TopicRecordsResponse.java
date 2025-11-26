package com.fcp.universal.api.model;

import java.util.List;

public record TopicRecordsResponse(
        String topic,
        int limit,
        int offset,
        List<TopicRecordDto> records
) {
}

