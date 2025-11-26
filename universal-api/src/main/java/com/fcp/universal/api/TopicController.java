package com.fcp.universal.api;

import com.fcp.universal.api.model.TopicListResponse;
import com.fcp.universal.api.model.TopicRecordDto;
import com.fcp.universal.api.model.TopicRecordsResponse;
import com.fcp.universal.service.TopicQueryService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/topics")
public class TopicController {

    private final TopicQueryService topicQueryService;

    public TopicController(TopicQueryService topicQueryService) {
        this.topicQueryService = topicQueryService;
    }

    @GetMapping
    public TopicListResponse listTopics() {
        return topicQueryService.listTopics();
    }

    @GetMapping("/{topic}/records")
    public TopicRecordsResponse listRecords(@PathVariable String topic,
                                            @RequestParam(defaultValue = "50") @Min(1) @Max(500) int limit,
                                            @RequestParam(defaultValue = "0") @Min(0) int offset) {
        return topicQueryService.listRecords(topic, limit, offset);
    }

    @GetMapping("/{topic}/records/{businessKey}")
    public TopicRecordDto getRecord(@PathVariable String topic,
                                    @PathVariable String businessKey) {
        return topicQueryService.getRecord(topic, businessKey);
    }
}

