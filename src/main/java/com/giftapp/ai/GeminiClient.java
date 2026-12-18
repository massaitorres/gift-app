package com.giftapp.ai;

import jakarta.json.Json;
import jakarta.json.JsonArray;
import jakarta.json.JsonObject;
import jakarta.json.JsonReader;

import java.io.IOException;
import java.io.StringReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * The only place in the app that talks to an AI provider. To switch providers, replace the body of
 * {@link #generateJson(String, String)}; callers only see "prompt + JSON schema in, JSON text out".
 * The API key is read from the GEMINI_API_KEY environment variable on the server and never leaves it.
 */
public class GeminiClient {

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public static boolean isConfigured() {
        String key = System.getenv("GEMINI_API_KEY");
        return key != null && !key.isBlank();
    }

    private static String model() {
        String m = System.getenv("GEMINI_MODEL");
        return (m == null || m.isBlank()) ? "gemini-3.5-flash-lite" : m;
    }

    /**
     * @param prompt     instructions plus data
     * @param schemaJson a Gemini responseSchema (OpenAPI subset) as JSON text
     * @return the model's JSON answer as text
     */
    public static String generateJson(String prompt, String schemaJson) throws IOException, InterruptedException {
        if (!isConfigured()) {
            throw new IllegalStateException("GEMINI_API_KEY is not set");
        }
        JsonObject schema;
        try (JsonReader r = Json.createReader(new StringReader(schemaJson))) {
            schema = r.readObject();
        }
        JsonObject body = Json.createObjectBuilder()
                .add("contents", Json.createArrayBuilder()
                        .add(Json.createObjectBuilder()
                                .add("parts", Json.createArrayBuilder()
                                        .add(Json.createObjectBuilder().add("text", prompt)))))
                .add("generationConfig", Json.createObjectBuilder()
                        .add("responseMimeType", "application/json")
                        .add("responseSchema", schema)
                        .add("temperature", 0.2))
                .build();

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create("https://generativelanguage.googleapis.com/v1beta/models/" + model() + ":generateContent"))
                .timeout(Duration.ofSeconds(40))
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", System.getenv("GEMINI_API_KEY"))
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                .build();

        HttpResponse<String> res = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() / 100 != 2) {
            throw new IOException("AI provider returned HTTP " + res.statusCode());
        }
        try (JsonReader r = Json.createReader(new StringReader(res.body()))) {
            JsonArray candidates = r.readObject().getJsonArray("candidates");
            return candidates.getJsonObject(0).getJsonObject("content")
                    .getJsonArray("parts").getJsonObject(0).getString("text");
        }
    }
}
