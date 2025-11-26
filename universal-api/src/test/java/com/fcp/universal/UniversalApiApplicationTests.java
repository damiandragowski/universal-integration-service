package com.fcp.universal;

import com.fcp.universal.repository.TopicRecordReadRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;

@SpringBootTest
class UniversalApiApplicationTests {

	@MockBean
	private TopicRecordReadRepository topicRecordReadRepository;

	@MockBean
	private ElasticsearchOperations elasticsearchOperations;

	@Test
	void contextLoads() {
	}

}
