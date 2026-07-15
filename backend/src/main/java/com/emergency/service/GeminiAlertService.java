package com.emergency.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

@Service
public class GeminiAlertService {

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    @Value("${gemini.api.url}")
    private String geminiApiUrl;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newHttpClient();

    public String generateAlert(List<Map<String, Object>> nearbyVehicles, String routeType) {
        if (nearbyVehicles == null || nearbyVehicles.isEmpty()) {
            return "Route is clear. No emergency vehicles detected nearby.";
        }

        try {
            StringBuilder vehicleInfo = new StringBuilder();
            for (Map<String, Object> v : nearbyVehicles) {
                vehicleInfo.append(v.get("type")).append(" (ID: ")
                    .append(v.get("id")).append(") at ")
                    .append(v.get("distance")).append(", ");
            }

            String prompt = String.format(
                "You are an AI traffic assistant for an Indian smart city emergency management system. " +
                "Generate a concise, helpful alert (2-3 sentences max) for a commuter in Delhi. " +
                "Emergency vehicles detected nearby: %s. " +
                "The user is on route type: %s. " +
                "Tell them clearly: (1) what emergency vehicles are near, (2) what action to take, (3) suggest they use alternate route if needed. " +
                "Be calm, direct, and city-specific. Use simple English.",
                vehicleInfo.toString(), routeType
            );

            ObjectNode requestBody = objectMapper.createObjectNode();
            ArrayNode contents = objectMapper.createArrayNode();
            ObjectNode content = objectMapper.createObjectNode();
            ArrayNode parts = objectMapper.createArrayNode();
            ObjectNode part = objectMapper.createObjectNode();
            part.put("text", prompt);
            parts.add(part);
            content.set("parts", parts);
            contents.add(content);
            requestBody.set("contents", contents);

            String url = geminiApiUrl + "?key=" + geminiApiKey;

            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(requestBody)))
                .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            JsonNode responseJson = objectMapper.readTree(response.body());

            return responseJson
                .path("candidates").get(0)
                .path("content").path("parts").get(0)
                .path("text").asText("Alert: Emergency vehicles detected. Please proceed with caution.");

        } catch (Exception e) {
            return buildFallbackAlert(nearbyVehicles);
        }
    }

    private String buildFallbackAlert(List<Map<String, Object>> vehicles) {
        StringBuilder sb = new StringBuilder("⚠️ ALERT: ");
        for (Map<String, Object> v : vehicles) {
            sb.append(v.get("type")).append(" within ").append(v.get("distance")).append(". ");
        }
        sb.append("Please clear the way and consider an alternate route.");
        return sb.toString();
    }
}
