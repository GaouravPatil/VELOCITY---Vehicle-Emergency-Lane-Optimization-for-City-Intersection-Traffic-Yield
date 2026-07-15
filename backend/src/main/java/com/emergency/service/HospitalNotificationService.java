package com.emergency.service;

import com.emergency.model.EmergencyVehicle;
import com.emergency.model.Hospital;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class HospitalNotificationService {

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    @Value("${gemini.api.url}")
    private String geminiApiUrl;

    private final VehicleSimulationService vehicleSimulationService;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newHttpClient();

    private final Map<String, Hospital> hospitals = new LinkedHashMap<>();

    public HospitalNotificationService(VehicleSimulationService vehicleSimulationService) {
        this.vehicleSimulationService = vehicleSimulationService;
        seedPuneHospitals();
    }

    private void seedPuneHospitals() {
        hospitals.put("HSP-PNQ-001", new Hospital(
            "HSP-PNQ-001", "KEM Hospital (Sassoon General)", 18.5197, 73.8535,
            "Rasta Peth, Pune - 411011",
            new String[]{"Trauma", "Emergency", "General Surgery", "ICU"},
            850, 120, "020-26128000"
        ));
        hospitals.put("HSP-PNQ-002", new Hospital(
            "HSP-PNQ-002", "Ruby Hall Clinic", 18.5287, 73.8812,
            "40 Sassoon Road, Camp, Pune - 411001",
            new String[]{"Cardiology", "Neurology", "Oncology", "Emergency"},
            500, 45, "020-66455000"
        ));
        hospitals.put("HSP-PNQ-003", new Hospital(
            "HSP-PNQ-003", "Jehangir Hospital", 18.5231, 73.8719,
            "32 Sassoon Road, Pune - 411001",
            new String[]{"Orthopaedics", "Burns", "Trauma", "ICU"},
            350, 30, "020-66819999"
        ));
        hospitals.put("HSP-PNQ-004", new Hospital(
            "HSP-PNQ-004", "Deenanath Mangeshkar Hospital", 18.5117, 73.8215,
            "Erandwane, Pune - 411004",
            new String[]{"Cardiology", "Neurosurgery", "Emergency", "NICU"},
            650, 80, "020-49150000"
        ));
        hospitals.put("HSP-PNQ-005", new Hospital(
            "HSP-PNQ-005", "Columbia Asia Hospital", 18.5526, 73.8072,
            "Pune-Bangalore Highway, Kharadi Bypass, Pune",
            new String[]{"Emergency", "Laparoscopy", "Spine Care"},
            300, 50, "020-66014444"
        ));
        hospitals.put("HSP-PNQ-006", new Hospital(
            "HSP-PNQ-006", "Lokmanya Hospital Chinchwad", 18.6282, 73.7983,
            "Chinchwad, PCMC, Pune - 411033",
            new String[]{"Emergency", "Orthopaedics", "General Surgery"},
            200, 35, "020-27355555"
        ));
    }

    /** Every 10s: check if ambulances are heading towards hospitals and notify them */
    @Scheduled(fixedRate = 10000)
    public void checkAndNotifyHospitals() {
        List<EmergencyVehicle> ambulances = vehicleSimulationService.getAllVehicles().stream()
            .filter(v -> "AMBULANCE".equals(v.getType()))
            .collect(Collectors.toList());

        for (EmergencyVehicle ambulance : ambulances) {
            Hospital nearest = findNearestHospital(ambulance.getDestLat(), ambulance.getDestLng());
            if (nearest != null) {
                double distKm = haversine(ambulance.getLat(), ambulance.getLng(),
                    nearest.getLat(), nearest.getLng());
                int etaMin = (int) Math.max(1, (distKm / ambulance.getSpeed()) * 60);

                if (distKm < 5.0 && nearest.getIncomingEtaMin() < 0) {
                    nearest.setIncomingAmbulanceId(ambulance.getId());
                    nearest.setIncomingEtaMin(etaMin);
                    nearest.setReadinessStatus(Hospital.ReadinessStatus.PREPARING);

                    String briefing = generateHospitalBriefing(ambulance, nearest, etaMin);
                    nearest.setAiPatientBriefing(briefing);
                } else if (distKm >= 5.0 && ambulance.getId().equals(nearest.getIncomingAmbulanceId())) {
                    // Ambulance moved away — reset
                    nearest.setIncomingAmbulanceId(null);
                    nearest.setIncomingEtaMin(-1);
                    nearest.setReadinessStatus(Hospital.ReadinessStatus.READY);
                    nearest.setAiPatientBriefing(null);
                } else if (distKm < 5.0 && ambulance.getId().equals(nearest.getIncomingAmbulanceId())) {
                    // Update ETA
                    nearest.setIncomingEtaMin(etaMin);
                }
            }
        }
    }

    private String generateHospitalBriefing(EmergencyVehicle ambulance, Hospital hospital, int etaMin) {
        try {
            String[] conditions = {"Road Traffic Accident - multiple trauma", "Cardiac arrest",
                "Stroke - suspected hemorrhagic", "Severe burns - 40% body surface",
                "Polytrauma - fall from height", "Crush injury"};
            String condition = conditions[(int)(Math.random() * conditions.length)];

            String prompt = String.format(
                "You are an AI medical dispatch bot for Pune's Emergency Corridor System. " +
                "Generate a concise hospital pre-alert (3-4 sentences) for the ER team at %s. " +
                "Ambulance ID: %s | ETA: %d minutes | Case: %s | " +
                "Tell the ER: patient condition, ETA, what to prepare immediately (specific facilities/team). " +
                "Tone: professional, urgent, factual. End with 'Stand by for handover.'",
                hospital.getName(), ambulance.getId(), etaMin, condition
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
                .path("text").asText(buildFallbackBriefing(ambulance, hospital, etaMin));

        } catch (Exception e) {
            return buildFallbackBriefing(ambulance, hospital, etaMin);
        }
    }

    private String buildFallbackBriefing(EmergencyVehicle amb, Hospital hospital, int etaMin) {
        return String.format(
            "🚨 INCOMING ALERT — %s: Ambulance %s arriving in approx. %d minutes. " +
            "Prepare Trauma Bay. Activate emergency response team. Stand by for handover.",
            hospital.getName(), amb.getId(), etaMin
        );
    }

    public Hospital findNearestHospital(double lat, double lng) {
        return hospitals.values().stream()
            .min(Comparator.comparingDouble(h -> haversine(lat, lng, h.getLat(), h.getLng())))
            .orElse(null);
    }

    public List<Hospital> getAllHospitals() {
        return new ArrayList<>(hospitals.values());
    }

    public void setHospitalReadiness(String hospitalId, String status) {
        Hospital h = hospitals.get(hospitalId);
        if (h != null) {
            h.setReadinessStatus(Hospital.ReadinessStatus.valueOf(status));
        }
    }

    private double haversine(double lat1, double lng1, double lat2, double lng2) {
        double R = 6371;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                 + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                 * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
