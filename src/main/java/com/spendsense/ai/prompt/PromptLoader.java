package com.spendsense.ai.prompt;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class PromptLoader {

    private final ConcurrentHashMap<String, String> cache = new ConcurrentHashMap<>();

    public String load(String promptName) {
        return cache.computeIfAbsent(promptName, name -> {
            ClassPathResource resource = new ClassPathResource("prompts/" + name + ".st");
            if (!resource.exists()) {
                throw new IllegalStateException("Prompt template not found: prompts/" + name + ".st");
            }
            try {
                return resource.getContentAsString(StandardCharsets.UTF_8);
            } catch (IOException ex) {
                throw new UncheckedIOException("Failed to load prompt template: " + name, ex);
            }
        });
    }
}
