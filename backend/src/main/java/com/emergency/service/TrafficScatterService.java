package com.emergency.service;

import com.emergency.model.EmergencyVehicle;
import com.emergency.model.TrafficSignal;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Traffic Scatter Service — prevents next-signal congestion by staggering
 * vehicle release timings when an ambulance clears a green corridor.
 */
@Service
public class TrafficScatterService {

    private final VehicleSimulationService vehicleSimulationService;
    private final SignalService signalService;

    public TrafficScatterService(VehicleSimulationService vehicleSimulationService,
                                  SignalService signalService) {
        this.vehicleSimulationService = vehicleSimulationService;
        this.signalService = signalService;
    }

    /**
     * For each active ambulance, predict the next 3 signals on its projected path
     * and return stagger recommendations (offset seconds) to avoid congestion.
     */
    public Map<String, Object> getScatterPlan() {
        Map<String, Object> result = new LinkedHashMap<>();
        List<Map<String, Object>> vehiclePlans = new ArrayList<>();

        List<EmergencyVehicle> ambulances = vehicleSimulationService.getAllVehicles().stream()
            .filter(v -> "AMBULANCE".equals(v.getType()) || "FIRE".equals(v.getType()))
            .collect(java.util.stream.Collectors.toList());

        for (EmergencyVehicle vehicle : ambulances) {
            Map<String, Object> plan = new LinkedHashMap<>();
            plan.put("vehicleId", vehicle.getId());
            plan.put("vehicleType", vehicle.getType());

            // Project positions at T+0, T+30s, T+60s, T+90s
            List<double[]> projectedPositions = projectPositions(vehicle, new int[]{0, 30, 60, 90});

            // Find signals near each projected position
            List<Map<String, Object>> signalStaggerAdvice = new ArrayList<>();
            List<TrafficSignal> allSignals = signalService.getAllSignals();

            for (int i = 0; i < projectedPositions.size(); i++) {
                double[] pos = projectedPositions.get(i);
                int timeOffsetSec = new int[]{0, 30, 60, 90}[i];

                for (TrafficSignal signal : allSignals) {
                    double dist = haversine(pos[0], pos[1], signal.getLat(), signal.getLng());
                    if (dist < 0.8) { // within 800m of projected path
                        Map<String, Object> advice = new LinkedHashMap<>();
                        advice.put("signalId", signal.getId());
                        advice.put("signalLocation", signal.getLocation());
                        advice.put("expectedArrivalSec", timeOffsetSec);
                        advice.put("recommendedStaggerSec", computeStagger(i, signal));
                        advice.put("congestionRisk", computeCongestionRisk(signal, timeOffsetSec));
                        advice.put("lat", signal.getLat());
                        advice.put("lng", signal.getLng());
                        signalStaggerAdvice.add(advice);
                        break; // one closest match per time slot
                    }
                }
            }

            plan.put("projectedSignals", signalStaggerAdvice);
            plan.put("staggerSummary", buildStaggerSummary(signalStaggerAdvice));
            vehiclePlans.add(plan);
        }

        result.put("vehiclePlans", vehiclePlans);
        result.put("generatedAt", System.currentTimeMillis());
        return result;
    }

    /**
     * Project vehicle position at future time steps based on heading + speed.
     */
    private List<double[]> projectPositions(EmergencyVehicle vehicle, int[] offsetSeconds) {
        List<double[]> positions = new ArrayList<>();
        double speedKmPerSec = vehicle.getSpeed() / 3600.0;
        double headingRad = Math.toRadians(vehicle.getHeading());

        for (int sec : offsetSeconds) {
            double distKm = speedKmPerSec * sec;
            double dLat = (distKm / 111.0) * Math.cos(headingRad);
            double dLng = (distKm / (111.0 * Math.cos(Math.toRadians(vehicle.getLat())))) * Math.sin(headingRad);
            positions.add(new double[]{vehicle.getLat() + dLat, vehicle.getLng() + dLng});
        }
        return positions;
    }

    private int computeStagger(int timeIndex, TrafficSignal signal) {
        // Stagger: spread vehicles across green phases by offsetting 15s per slot
        return timeIndex * 15;
    }

    private String computeCongestionRisk(TrafficSignal signal, int timeOffsetSec) {
        // Simulated risk based on signal cycle position
        int timer = signal.getCurrentTimerSec();
        if (signal.isOverridden()) return "LOW (Override Active)";
        if (timer < 15) return "HIGH";
        if (timer < 35) return "MEDIUM";
        return "LOW";
    }

    private String buildStaggerSummary(List<Map<String, Object>> signalAdvice) {
        if (signalAdvice.isEmpty()) return "No signals in projected corridor";
        return String.format("Stagger plan: %d signals ahead. Max offset: %ds to prevent pile-up.",
            signalAdvice.size(), signalAdvice.size() * 15);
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
