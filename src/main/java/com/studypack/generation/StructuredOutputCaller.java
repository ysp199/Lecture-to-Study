package com.studypack.generation;

import com.studypack.generation.schema.GeneratedQuiz;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.beans.factory.annotation.Qualifier;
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
            @Qualifier("ollamaChatModel") ChatModel chatModel,
            GenerationProperties properties,
            @Value("classpath:prompts/repair.st") Resource repairPromptResource) {
        this.chatClient = ChatClient.builder(chatModel).build();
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
                        : renderRepairPrompt(lastErrors, renderedPrompt, lastRawResponse, converter.getFormat(), targetClass);

                lastRawResponse = chatClient.prompt()
                        .user(promptToSend)
                        .call()
                        .content();

                String normalized = normalizeJsonResponse(lastRawResponse, targetClass);
                T parsed = converter.convert(normalized);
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

    private <T> String normalizeJsonResponse(String raw, Class<T> targetClass) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim();
        if (trimmed.startsWith("```")) {
            trimmed = trimmed.replaceAll("^```(?:json)?\\s*", "").replaceAll("\\s*```$", "").trim();
        }
        if (trimmed.startsWith("[")) {
            if (targetClass.getSimpleName().equals("GeneratedQuiz")) {
                return "{\"questions\":" + trimmed + "}";
            }
            if (targetClass.getSimpleName().equals("GeneratedKeyTerms")) {
                return "{\"terms\":" + trimmed + "}";
            }
        }
        return trimmed;
    }

    private String renderRepairPrompt(
            String errors,
            String originalPrompt,
            String invalidResponse,
            String format,
            Class<?> targetClass) {
        PromptTemplate repairTemplate = new PromptTemplate(repairPromptResource);
        return repairTemplate.render(Map.of(
                "errors", errors,
                "originalPrompt", originalPrompt,
                "invalidResponse", invalidResponse != null ? invalidResponse : "",
                "format", format,
                "constraints", targetClass == GeneratedQuiz.class
                        ? "For every quiz question, correctIndex is the zero-based position of its correct answer in that question's options array. Recalculate it from the actual options; never use the question number or a one-based position. MCQ questions must have exactly 4 options. TRUE_FALSE questions must have exactly 2 options, with True and False as the choices. Ensure 0 <= correctIndex < options.length for every question."
                        : ""
        ));
    }
}
