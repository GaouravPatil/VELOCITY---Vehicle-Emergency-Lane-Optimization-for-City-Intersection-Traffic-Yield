package com.emergency.service;

import com.emergency.model.EmergencyVehicle;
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
import java.util.*;

@Service
public class RoutingService {

    @Value("${ors.api.key}")
    private String orsApiKey;

    @Value("${ors.api.url}")
    private String orsApiUrl;

    private final VehicleSimulationService vehicleSimulationService;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newHttpClient();

    public RoutingService(VehicleSimulationService vehicleSimulationService) {
        this.vehicleSimulationService = vehicleSimulationService;
    }

    public Map<String, Object> getRoutes(double startLat, double startLng, double endLat, double endLng) {
        Map<String, Object> result = new HashMap<>();

        // Route configs: 3 separate calls with different ORS preferences
        String[] preferences   = {"fastest", "recommended", "shortest"};
        String[] routeTypes    = {"SHORTEST", "LOW_TRAFFIC", "EMERGENCY_AWARE"};
        String[] routeColors   = {"#3388ff", "#22c55e", "#f97316"};
        String[] routeLabels   = {"Shortest Path", "Least Traffic", "Emergency Safe Route"};

        List<Map<String, Object>> routes = new ArrayList<>();
        double baseDist = haversineDistance(startLat, startLng, endLat, endLng);

        for (int i = 0; i < 3; i++) {
            Map<String, Object> route = new HashMap<>();
            route.put("type", routeTypes[i]);
            route.put("color", routeColors[i]);
            route.put("label", routeLabels[i]);

            try {
                // Build ORS request body with specific preference
                ObjectNode body = objectMapper.createObjectNode();
                ArrayNode coords = objectMapper.createArrayNode();
                coords.add(objectMapper.createArrayNode().add(startLng).add(startLat));
                coords.add(objectMapper.createArrayNode().add(endLng).add(endLat));
                body.set("coordinates", coords);
                body.put("instructions", false);
                body.put("geometry", true);
                body.put("preference", preferences[i]);

                HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(orsApiUrl + "/geojson"))
                    .header("Content-Type", "application/json")
                    .header("Authorization", orsApiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                JsonNode orsData = objectMapper.readTree(response.body());
                JsonNode features = orsData.get("features");

                if (features != null && features.isArray() && features.size() > 0) {
                    JsonNode feature = features.get(0);
                    JsonNode summary = feature.get("properties").get("summary");
                    JsonNode geometry = feature.get("geometry");

                    route.put("geometry", geometry);
                    route.put("distance", summary.get("distance").asDouble() / 1000); // km
                    route.put("duration", summary.get("duration").asDouble() / 60);   // min
                } else {
                    throw new RuntimeException("No features in ORS response for preference: " + preferences[i]);
                }
            } catch (Exception e) {
                // Fallback for this specific route only
                System.err.println("ORS call failed for " + preferences[i] + ": " + e.getMessage());
                double[] distMult = {1.0, 1.2, 1.35};
                double[] durMult  = {1.0, 0.9, 1.1};
                route.put("geometry", buildStraightLineGeometry(startLat, startLng, endLat, endLng));
                route.put("distance", baseDist * distMult[i]);
                route.put("duration", (baseDist / 40) * 60 * durMult[i]);
            }

            // Add emergency proximity warning for the 3rd route
            if (i == 2) {
                route.put("emergencyWarning", checkEmergencyProximity(
                    startLat, startLng, endLat, endLng));
            }

            routes.add(route);
        }

        result.put("routes", routes);
        result.put("nearbyVehicles", getNearbyVehicles(startLat, startLng, endLat, endLng));
        return result;
    }

    private List<Map<String, Object>> getFallbackRoutes(double sLat, double sLng, double eLat, double eLng) {
        List<Map<String, Object>> routes = new ArrayList<>();
        String[] types = {"SHORTEST", "LOW_TRAFFIC", "EMERGENCY_AWARE"};
        String[] colors = {"#3388ff", "#22c55e", "#f97316"};
        String[] labels = {"Shortest Path", "Least Traffic", "Emergency Safe Route"};
        double[] distMult = {1.0, 1.2, 1.35};
        double[] durMult = {1.0, 0.9, 1.1};

        double baseDist = haversineDistance(sLat, sLng, eLat, eLng);

        for (int i = 0; i < 3; i++) {
            Map<String, Object> route = new HashMap<>();
            route.put("type", types[i]);
            route.put("color", colors[i]);
            route.put("label", labels[i]);
            route.put("distance", baseDist * distMult[i]);
            route.put("duration", (baseDist / 40) * 60 * durMult[i]); // assume 40 km/h avg
            route.put("geometry", buildStraightLineGeometry(sLat, sLng, eLat, eLng));
            if (i == 2) route.put("emergencyWarning", checkEmergencyProximity(sLat, sLng, eLat, eLng));
            routes.add(route);
        }
        return routes;
    }

    private Map<String, Object> buildStraightLineGeometry(double sLat, double sLng, double eLat, double eLng) {
        Map<String, Object> geometry = new HashMap<>();
        geometry.put("type", "LineString");
        List<List<Double>> coords = new ArrayList<>();
        coords.add(Arrays.asList(sLng, sLat));
        // Add midpoint with slight offset for visual differentiation
        coords.add(Arrays.asList((sLng + eLng) / 2, (sLat + eLat) / 2));
        coords.add(Arrays.asList(eLng, eLat));
        geometry.put("coordinates", coords);
        return geometry;
    }

    private Map<String, Object> checkEmergencyProximity(double sLat, double sLng, double eLat, double eLng) {
        Map<String, Object> warning = new HashMap<>();
        List<EmergencyVehicle> vehicles = vehicleSimulationService.getAllVehicles();
        List<Map<String, Object>> nearbyVehicles = new ArrayList<>();

        for (EmergencyVehicle v : vehicles) {
            double distToStart = haversineDistance(sLat, sLng, v.getLat(), v.getLng());
            double distToEnd = haversineDistance(eLat, eLng, v.getLat(), v.getLng());
            double minDist = Math.min(distToStart, distToEnd);

            if (minDist <= 2.0) { // within 2km
                Map<String, Object> vMap = new HashMap<>();
                vMap.put("id", v.getId());
                vMap.put("type", v.getType());
                vMap.put("distance", String.format("%.1f km", minDist));
                vMap.put("lat", v.getLat());
                vMap.put("lng", v.getLng());
                nearbyVehicles.add(vMap);
            }
        }

        warning.put("hasWarning", !nearbyVehicles.isEmpty());
        warning.put("vehicles", nearbyVehicles);
        return warning;
    }

    private List<Map<String, Object>> getNearbyVehicles(double sLat, double sLng, double eLat, double eLng) {
        List<Map<String, Object>> result = new ArrayList<>();
        List<EmergencyVehicle> vehicles = vehicleSimulationService.getAllVehicles();

        for (EmergencyVehicle v : vehicles) {
            double dist = Math.min(
                haversineDistance(sLat, sLng, v.getLat(), v.getLng()),
                haversineDistance(eLat, eLng, v.getLat(), v.getLng())
            );
            if (dist <= 5.0) {
                Map<String, Object> vm = new HashMap<>();
                vm.put("id", v.getId());
                vm.put("type", v.getType());
                vm.put("lat", v.getLat());
                vm.put("lng", v.getLng());
                vm.put("distance", Math.round(dist * 10.0) / 10.0);
                vm.put("status", v.getStatus());
                result.add(vm);
            }
        }
        return result;
    }

    public double haversineDistance(double lat1, double lng1, double lat2, double lng2) {
        double R = 6371;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
