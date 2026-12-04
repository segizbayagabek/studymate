package com.studymate.studymate.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;

// Talks to the OpenAI Chat Completions API. The key stays on the server (OPENAI_API_KEY);
// the browser never sees it. Answers are forced into a JSON schema ("structured outputs"),
// so the reply can be read without guessing.
@Service
public class OpenAiClient {

    private static final Logger log = LoggerFactory.getLogger(OpenAiClient.class);

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final JsonMapper json = JsonMapper.builder().build();

    private final String apiKey;
    private final String model;
    private final URI url;
    private final Duration timeout;

    public OpenAiClient(
            @Value("${studymate.ai.openai-api-key}") String apiKey,
            @Value("${studymate.ai.model}") String model,
            @Value("${studymate.ai.base-url}") String baseUrl,
            @Value("${studymate.ai.timeout-seconds}") long timeoutSeconds) {

        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model;
        this.url = URI.create(baseUrl.replaceAll("/+$", "") + "/chat/completions");
        this.timeout = Duration.ofSeconds(timeoutSeconds);

        if (this.apiKey.isEmpty()) {
            log.warn("OPENAI_API_KEY is not set: AI features answer 503 until it is.");
        }
    }

    public boolean isEnabled() {
        return !apiKey.isEmpty();
    }

    // Sends one system + user message and returns the parsed JSON object the model produced
    public JsonNode completeJson(String systemPrompt, String userPrompt, String schemaName, JsonNode schema) {
        if (!isEnabled()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "AI features are not set up on the server yet.");
        }

        ObjectNode body = json.createObjectNode();
        body.put("model", model);
        body.putArray("messages")
                .add(message("system", systemPrompt))
                .add(message("user", userPrompt));
        ObjectNode format = body.putObject("response_format");
        format.put("type", "json_schema");
        ObjectNode jsonSchema = format.putObject("json_schema");
        jsonSchema.put("name", schemaName);
        jsonSchema.put("strict", true);
        jsonSchema.set("schema", schema);

        HttpRequest request = HttpRequest.newBuilder(url)
                .timeout(timeout)
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)))
                .build();

        HttpResponse<String> response;
        try {
            response = http.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (HttpTimeoutException e) {
            throw new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT, "The AI took too long to answer. Try a shorter text.");
        } catch (IOException e) {
            log.warn("OpenAI request failed: {}", e.toString());
            throw unavailable();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw unavailable();
        }

        if (response.statusCode() == 429) {
            log.warn("OpenAI rate limit or quota: {}", abbreviate(response.body()));
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "The AI is busy right now. Try again in a minute.");
        }
        if (response.statusCode() / 100 != 2) {
            // 401 = wrong key, 404 = unknown model, 400 = bad request. Details go to the log only.
            log.warn("OpenAI answered {}: {}", response.statusCode(), abbreviate(response.body()));
            throw unavailable();
        }

        try {
            JsonNode message = json.readTree(response.body()).path("choices").path(0).path("message");
            if (message.hasNonNull("refusal")) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT,
                        "The AI couldn't help with this text. Try rewording it.");
            }
            return json.readTree(message.path("content").asString());
        } catch (JacksonException e) {
            log.warn("OpenAI answer was not valid JSON: {}", abbreviate(response.body()));
            throw unavailable();
        }
    }

    private ObjectNode message(String role, String content) {
        ObjectNode node = json.createObjectNode();
        node.put("role", role);
        node.put("content", content);
        return node;
    }

    private static ResponseStatusException unavailable() {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "The AI isn't available right now. Try again later.");
    }

    private static String abbreviate(String text) {
        return text == null || text.length() <= 500 ? text : text.substring(0, 500) + "…";
    }
}
