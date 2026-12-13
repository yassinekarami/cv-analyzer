package org.cvanalyzer.MCPServer.configuration;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.cvanalyzer.MCPServer.record.EmbeddedCvRecord;
import org.cvanalyzer.MCPServer.repository.CvMapper;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Collections;
import java.util.List;

@Configuration
public class Config {

    @Value("${spring.ai.openai.chat.options.model:gpt-4o-mini}")
    private String openAiChatModel;
    /**
     * Creates an ObjectMapper that ignores unknown JSON properties.
     */
    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    /**
     * Creates a ChatClient using the provided ChatModel.
     */
    @Bean
    public ChatClient chatClient(OpenAiChatModel chatModel) {
        return ChatClient.create(chatModel);
    }

    /**
     * Creates the OpenAI ChatModel.
     */
    @Bean
    public ChatModel chatModel() {
        return OpenAiChatModel.builder()
                .options(OpenAiChatOptions.builder().model(openAiChatModel).build())
                .build();
    }

}
