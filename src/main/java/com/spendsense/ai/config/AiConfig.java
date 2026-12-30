package com.spendsense.ai.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class AiConfig {

    @Bean
    public Clock appClock() {
        return Clock.systemUTC();
    }

    @Bean
    public ChatClient chatClient(ChatClient.Builder chatClientBuilder) {
        return chatClientBuilder.build();
    }

    @Bean
    public ChatMemory chatMemory(ChatMemoryRepository chatMemoryRepository, AiProperties aiProperties) {
        return MessageWindowChatMemory.builder()
                .chatMemoryRepository(chatMemoryRepository)
                .maxMessages(aiProperties.chatMemoryMaxMessages())
                .build();
    }

    @Bean
    public ActiveAiModel activeAiModel(
            @Value("${spring.ai.model.chat:openai}") String provider,
            @Value("${spring.ai.openai.chat.options.model:gpt-4o-mini}") String openAiModel,
            @Value("${spring.ai.ollama.chat.options.model:llama3.1:8b}") String ollamaModel) {
        String model = "ollama".equalsIgnoreCase(provider) ? ollamaModel : openAiModel;
        return new ActiveAiModel(provider, model);
    }

    public record ActiveAiModel(String provider, String modelName) {}
}
