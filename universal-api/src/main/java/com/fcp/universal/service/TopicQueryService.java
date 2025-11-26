package com.fcp.universal.service;

import com.fcp.universal.api.model.TopicListResponse;
import com.fcp.universal.api.model.TopicRecordDto;
import com.fcp.universal.api.model.TopicRecordsResponse;
import com.fcp.universal.config.TopicConfig;
import com.fcp.universal.config.TopicConfigService;
import com.fcp.universal.exception.ResourceNotFoundException;
import com.fcp.universal.repository.TopicRecordReadRepository;
import org.springframework.stereotype.Service;
import org.springframework.util.Assert;

import java.util.List;

@Service
public class TopicQueryService {

    private final TopicConfigService topicConfigService;
    private final TopicRecordReadRepository topicRecordReadRepository;

    public TopicQueryService(TopicConfigService topicConfigService,
                             TopicRecordReadRepository topicRecordReadRepository) {
        this.topicConfigService = topicConfigService;
        this.topicRecordReadRepository = topicRecordReadRepository;
    }

    public TopicListResponse listTopics() {
        return new TopicListResponse(topicConfigService.getTopics());
    }

    public TopicRecordsResponse listRecords(String topicName, int limit, int offset) {
        TopicConfig config = topicConfigService.getRequiredConfig(topicName);
        List<TopicRecordDto> records = topicRecordReadRepository.findRecords(config, limit, offset);
        return new TopicRecordsResponse(topicName, limit, offset, records);
    }

    public TopicRecordDto getRecord(String topicName, String businessKey) {
        TopicConfig config = topicConfigService.getRequiredConfig(topicName);
        Assert.hasText(businessKey, "businessKey must not be blank");
        return topicRecordReadRepository.findByBusinessKey(config, businessKey)
                .orElseThrow(() -> new ResourceNotFoundException("Record not found for businessKey " + businessKey));
    }
}

