package com.emergency.controller;

import com.emergency.model.HeatmapPoint;
import com.emergency.model.RouteRequest;
import com.emergency.service.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class EmergencyController {

    private final VehicleSimulationService vehicleSimulationService;
    private final RoutingService routingService;
    private final HeatmapService heatmapService;
    private final GeminiAlertService geminiAlertService;
    private final SignalService signalService;
    private final EventZoneService eventZoneService;
    private final HospitalNotificationService hospitalNotificationService;
    private final TrafficScatterService trafficScatterService;

    public EmergencyController(VehicleSimulationService vehicleSimulationService,
                               RoutingService routingService,
                               HeatmapService heatmapService,
                               GeminiAlertService geminiAlertService,
                               SignalService signalService,
                               EventZoneService eventZoneService,
                               HospitalNotificationService hospitalNotificationService,
                               TrafficScatterService trafficScatterService) {
        this.vehicleSimulationService = vehicleSimulationService;
        this.routingService = routingService;
        this.heatmapService = heatmapService;
        this.geminiAlertService = geminiAlertService;
        this.signalService = signalService;
        this.eventZoneService = eventZoneService;
        this.hospitalNotificationService = hospitalNotificationService;
        this.trafficScatterService = trafficScatterService;
    }

    // ── Vehicles ────────────────────────────────────────────────
    @GetMapping("/vehicles")
    public ResponseEntity<?> getVehicles() {
        return ResponseEntity.ok(vehicleSimulationService.getAllVehicles());
    }

    // ── Routes ──────────────────────────────────────────────────
    @PostMapping("/routes")
    public ResponseEntity<?> getRoutes(@RequestBody RouteRequest request) {
        Map<String, Object> result = routingService.getRoutes(
            request.getStartLat(), request.getStartLng(),
            request.getEndLat(), request.getEndLng()
        );
        // Append event zone conflicts
        result.put("eventConflicts", eventZoneService.checkRouteConflicts(
            request.getStartLat(), request.getStartLng(),
            request.getEndLat(), request.getEndLng()
        ));
        return ResponseEntity.ok(result);
    }

    // ── Heatmap ──────────────────────────────────────────────────
    @GetMapping("/heatmap")
    public ResponseEntity<List<HeatmapPoint>> getHeatmap(
            @RequestParam(defaultValue = "ALL") String type) {
        return ResponseEntity.ok(heatmapService.generateHeatmapData(type));
    }

    // ── AI Alert ─────────────────────────────────────────────────
    @PostMapping("/alert")
    public ResponseEntity<?> generateAlert(@RequestBody Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> vehicles = (List<Map<String, Object>>) body.get("vehicles");
        String routeType = (String) body.getOrDefault("routeType", "SHORTEST");
        String alert = geminiAlertService.generateAlert(vehicles, routeType);
        Map<String, String> response = new HashMap<>();
        response.put("alert", alert);
        return ResponseEntity.ok(response);
    }

    // ── Smart Signals ─────────────────────────────────────────────
    @GetMapping("/signals")
    public ResponseEntity<?> getSignals() {
        return ResponseEntity.ok(signalService.getAllSignals());
    }

    // ── Event Zones ───────────────────────────────────────────────
    @GetMapping("/events")
    public ResponseEntity<?> getEvents() {
        return ResponseEntity.ok(eventZoneService.getActiveEvents());
    }

    @GetMapping("/events/all")
    public ResponseEntity<?> getAllEvents() {
        return ResponseEntity.ok(eventZoneService.getAllEvents());
    }

    @PostMapping("/events/check-route")
    public ResponseEntity<?> checkRouteEvents(@RequestBody Map<String, Double> body) {
        double startLat = body.get("startLat");
        double startLng = body.get("startLng");
        double endLat   = body.get("endLat");
        double endLng   = body.get("endLng");
        return ResponseEntity.ok(eventZoneService.checkRouteConflicts(startLat, startLng, endLat, endLng));
    }

    // ── Hospitals ─────────────────────────────────────────────────
    @GetMapping("/hospitals")
    public ResponseEntity<?> getHospitals() {
        return ResponseEntity.ok(hospitalNotificationService.getAllHospitals());
    }

    @PostMapping("/hospitals/{id}/readiness")
    public ResponseEntity<?> setHospitalReadiness(
            @PathVariable String id,
            @RequestBody Map<String, String> body) {
        hospitalNotificationService.setHospitalReadiness(id, body.get("status"));
        return ResponseEntity.ok(Map.of("updated", id, "status", body.get("status")));
    }

    // ── Traffic Scatter ───────────────────────────────────────────
    @GetMapping("/scatter")
    public ResponseEntity<?> getScatterPlan() {
        return ResponseEntity.ok(trafficScatterService.getScatterPlan());
    }

    // ── Health ────────────────────────────────────────────────────
    @GetMapping("/health")
    public ResponseEntity<?> health() {
        Map<String, String> status = new HashMap<>();
        status.put("status", "UP");
        status.put("service", "Emergency Corridor System — Pune");
        status.put("signals", String.valueOf(signalService.getAllSignals().size()));
        status.put("events", String.valueOf(eventZoneService.getActiveEvents().size()));
        status.put("hospitals", String.valueOf(hospitalNotificationService.getAllHospitals().size()));
        return ResponseEntity.ok(status);
    }
}
