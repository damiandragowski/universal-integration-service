package com.fcp.integration;

import com.fcp.integration.repository.TopicRecordRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;

@SpringBootTest
class IntegrationServiceApplicationTests {

	@MockBean
	private TopicRecordRepository topicRecordRepository;

	@MockBean
	private ElasticsearchOperations elasticsearchOperations;

	@Test
	void contextLoads() {
	}

}
