package com.studypack.generation;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.function.Function;

@Slf4j
@Component
public class StructuredOutputCaller {

    private final ChatClient chatClient;
    private final GenerationProperties properties;
    private final Resource repairPromptResource;

    public StructuredOutputCaller(
            ChatClient.Builder chatClientBuilder,
            GenerationProperties properties,
            @Value("classpath:prompts/repair.st") Resource repairPromptResource) {
        this.chatClient = chatClientBuilder.build();
        this.properties = properties;
        this.repairPromptResource = repairPromptResource;
    }

    public <T> T callWithRepair(
            Resource promptResource,
            Map<String, Object> variables,
            Class<T> targetClass,
            Function<T, OutputValidator.ValidationResult> validator) {

        BeanOutputConverter<T> converter = new BeanOutputConverter<>(targetClass);
        PromptTemplate template = new PromptTemplate(promptResource);

        Map<String, Object> allVars = new java.util.HashMap<>(variables);
        allVars.put("format", converter.getFormat());
        String renderedPrompt = template.render(allVars);

        String lastRawResponse = "";
        String lastErrors = "";
        int maxAttempts = 1 + Math.max(0, properties.getMaxRepairRetries());

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                String promptToSend = (attempt == 1)
                        ? renderedPrompt
                        : renderRepairPrompt(lastErrors, renderedPrompt, lastRawResponse, converter.getFormat());

                lastRawResponse = chatClient.prompt()
                        .user(promptToSend)
                        .call()
                        .content();

                T parsed = converter.convert(lastRawResponse);
                OutputValidator.ValidationResult validation = validator.apply(parsed);
                if (validation.valid()) {
                    return parsed;
                }
                lastErrors = String.join("; ", validation.errors());
                log.warn("Structured output validation failed (attempt {}/{}): {}", attempt, maxAttempts, lastErrors);
            } catch (Exception e) {
                lastErrors = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
                log.warn("Structured output parsing failed (attempt {}/{}): {}", attempt, maxAttempts, lastErrors);
            }
        }

        throw new IllegalStateException("Failed to produce valid " + targetClass.getSimpleName()
                + " after " + maxAttempts + " attempts. Last errors: " + lastErrors);
    }

    private String renderRepairPrompt(String errors, String originalPrompt, String invalidResponse, String format) {
        PromptTemplate repairTemplate = new PromptTemplate(repairPromptResource);
        return repairTemplate.render(Map.of(
                "errors", errors,
                "originalPrompt", originalPrompt,
                "invalidResponse", invalidResponse != null ? invalidResponse : "",
                "format", format
        ));
    }
}
