package com.macro.mall.sdc.e7;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.macro.mall.portal.llm.LlmClient;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * 评测用真实模型客户端（豆包 Responses API，OpenAI 兼容风格）。
 *
 * <p>只用于本人补充的在线对照实验，不进入公开回归测试；密钥从环境变量读取，
 * 不写进代码、不写进报告。
 */
public final class DoubaoLlmClient implements LlmClient {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String DEFAULT_URL = "https://ark.cn-beijing.volces.com/api/v3/responses";
    private static final String DEFAULT_MODEL = "doubao-seed-evolving";

    private final HttpClient http;
    private final String apiKey;
    private final String url;
    private final String model;
    private final Duration timeout;
    private final int[] calls;
    private final String[] failure;

    public DoubaoLlmClient(int[] calls, String[] failure) {
        this.calls = calls;
        this.failure = failure;
        this.apiKey = firstNonBlank(System.getenv("LLM_API_KEY"), System.getenv("DOUBAO_API_KEY"));
        this.url = firstNonBlank(System.getenv("LLM_BASE_URL"), DEFAULT_URL);
        this.model = firstNonBlank(System.getenv("LLM_MODEL"), DEFAULT_MODEL);
        this.timeout = Duration.ofSeconds(60);
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        if (apiKey == null) {
            throw new IllegalStateException("LLM is not configured：缺少 LLM_API_KEY");
        }
    }

    public String describe() {
        return "doubao-responses:" + model;
    }

    @Override
    public String generate(String systemInstruction, String userInput) {
        calls[0]++;
        try {
            ObjectNode body = JSON.createObjectNode();
            body.put("model", model);
            body.put("instructions", systemInstruction);
            body.put("input", userInput);
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(timeout)
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                throw new IllegalStateException("HTTP " + response.statusCode());
            }
            JsonNode root = JSON.readTree(response.body());
            String text = root.at("/output").isArray() ? firstOutputText(root.at("/output")) : "";
            if (text == null || text.isBlank()) {
                throw new IllegalStateException("响应没有 output_text");
            }
            return text;
        } catch (Exception ex) {
            failure[0] = ex.getClass().getSimpleName() + (ex.getMessage() == null ? "" : ": " + ex.getMessage());
            throw new IllegalStateException(failure[0], ex);
        }
    }

    private static String firstOutputText(JsonNode outputs) {
        for (JsonNode item : outputs) {
            for (JsonNode part : item.path("content")) {
                if ("output_text".equals(part.path("type").asText())) {
                    return part.path("text").asText("");
                }
            }
        }
        return "";
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return null;
    }
}
