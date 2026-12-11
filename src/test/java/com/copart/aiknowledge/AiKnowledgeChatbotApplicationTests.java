
package com.copart.aiknowledge;

import org.junit.jupiter.api.Test;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

@SpringBootTest
class AiKnowledgeChatbotApplicationTests {

    @MockBean
    private EmbeddingModel embeddingModel;

    @Test
    void contextLoads() {
    }
}
