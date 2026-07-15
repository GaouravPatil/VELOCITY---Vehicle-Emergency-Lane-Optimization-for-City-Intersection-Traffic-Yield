package com.emergency.service;

import com.emergency.model.EmergencyVehicle;
import com.emergency.model.TrafficSignal;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class SignalService {

    private final SimpMessagingTemplate messagingTemplate;
    private final VehicleSimulationService vehicleSimulationService;

    /** Proximity threshold in km — if ambulance is within this, override signal */
    private static final double OVERRIDE_RADIUS_KM = 0.5;

    /** How long (seconds) to keep signal green after vehicle clears */
    private static final int CLEAR_HOLD_SEC = 8;

    private final Map<String, TrafficSignal> signals = new LinkedHashMap<>();

    public SignalService(SimpMessagingTemplate messagingTemplate,
                         VehicleSimulationService vehicleSimulationService) {
        this.messagingTemplate = messagingTemplate;
        this.vehicleSimulationService = vehicleSimulationService;
        seedPuneSignals();
    }

    // ── Seed 20 real Pune junctions ──────────────────────────────
    private void seedPuneSignals() {
        addSignal("SIG-PNQ-001", "Shivajinagar Circle",          18.5308, 73.8473, 90,  Arrays.asList("N→S", "E→W"));
        addSignal("SIG-PNQ-002", "Deccan Gymkhana Junction",      18.5060, 73.8085, 80,  Arrays.asList("FC Rd→JM Rd", "Karve Rd"));
        addSignal("SIG-PNQ-003", "Swargate Chowk",                18.5018, 73.8589, 100, Arrays.asList("Pune-Satara Rd", "Solapur Rd"));
        addSignal("SIG-PNQ-004", "Pune Station Area",             18.5297, 73.8744, 75,  Arrays.asList("Station Rd", "Bund Garden Rd"));
        addSignal("SIG-PNQ-005", "Koregaon Park Lane 5",          18.5362, 73.8905, 60,  Arrays.asList("N Main Rd", "Mundhwa Rd"));
        addSignal("SIG-PNQ-006", "Kalyani Nagar Chowk",           18.5502, 73.9017, 70,  Arrays.asList("Nagar Rd", "Airport Rd"));
        addSignal("SIG-PNQ-007", "Viman Nagar Square",            18.5685, 73.9143, 65,  Arrays.asList("Airport Rd N", "Viman Nagar Main"));
        addSignal("SIG-PNQ-008", "Hadapsar-Magarpatta Junction",   18.5089, 73.9260, 85,  Arrays.asList("Solapur Rd", "Magarpatta Rd"));
        addSignal("SIG-PNQ-009", "Aundh-Baner Junction",           18.5580, 73.8061, 90,  Arrays.asList("ITI Rd", "Baner Main Rd"));
        addSignal("SIG-PNQ-010", "Baner Pashan Link Road",         18.5590, 73.7868, 70,  Arrays.asList("Pashan Rd", "Sus Rd"));
        addSignal("SIG-PNQ-011", "Wakad Bridge Chowk",             18.5975, 73.7898, 95,  Arrays.asList("Mumbai-Pune Hwy", "Dange Chowk Rd"));
        addSignal("SIG-PNQ-012", "Pimpri Chowk",                  18.6208, 73.8006, 110, Arrays.asList("Old Mumbai-Pune Hwy", "Pimpri Rd"));
        addSignal("SIG-PNQ-013", "Chinchwad Station Road",         18.6488, 73.7979, 80,  Arrays.asList("Chinchwad Rd", "Akurdi Rd"));
        addSignal("SIG-PNQ-014", "Hinjewadi Phase 1 Entry",        18.5912, 73.7390, 60,  Arrays.asList("Hinjewadi Rd", "Rajiv Gandhi IT Pk Rd"));
        addSignal("SIG-PNQ-015", "Kothrud Depot Junction",         18.5074, 73.8077, 85,  Arrays.asList("Karve Rd", "Paud Rd"));
        addSignal("SIG-PNQ-016", "FC Road / JM Road Junction",     18.5200, 73.8380, 75,  Arrays.asList("FC Rd", "JM Rd"));
        addSignal("SIG-PNQ-017", "Katraj-Dehu Road Bypass",        18.4965, 73.8561, 100, Arrays.asList("NH-48", "Satara Rd Bypass"));
        addSignal("SIG-PNQ-018", "Jehangir Hospital Junction",     18.5231, 73.8719, 65,  Arrays.asList("Sassoon Rd", "Bund Garden Rd"));
        addSignal("SIG-PNQ-019", "Magarpatta City Gate",           18.5165, 73.9269, 55,  Arrays.asList("Hadapsar Rd", "Phursungi Rd"));
        addSignal("SIG-PNQ-020", "Yerawada Junction",              18.5504, 73.8888, 80,  Arrays.asList("Nagar Rd", "Yerawada Rd"));
    }

    private void addSignal(String id, String location, double lat, double lng,
                           int cycleSec, List<String> lanes) {
        TrafficSignal s = new TrafficSignal(id, location, lat, lng, cycleSec, lanes);
        s.setCurrentTimerSec((int)(Math.random() * cycleSec)); // stagger initial timers
        s.setState(Math.random() > 0.5 ? TrafficSignal.SignalState.GREEN : TrafficSignal.SignalState.RED);
        signals.put(id, s);
    }

    // ── Scheduled: update every 2s ──────────────────────────────
    @Scheduled(fixedRate = 2000)
    public void updateSignals() {
        List<EmergencyVehicle> vehicles = vehicleSimulationService.getAllVehicles();

        for (TrafficSignal signal : signals.values()) {
            if (signal.isOverridden()) {
                handleOverriddenSignal(signal, vehicles);
            } else {
                checkForVehicleProximity(signal, vehicles);
                advanceNormalCycle(signal);
            }
        }

        messagingTemplate.convertAndSend("/topic/signals", new ArrayList<>(signals.values()));
    }

    private void advanceNormalCycle(TrafficSignal signal) {
        int timer = signal.getCurrentTimerSec() - 2;
        if (timer <= 0) {
            // Flip phase
            if (signal.getState() == TrafficSignal.SignalState.GREEN) {
                signal.setState(TrafficSignal.SignalState.YELLOW);
                signal.setCurrentTimerSec(4);
            } else if (signal.getState() == TrafficSignal.SignalState.YELLOW) {
                signal.setState(TrafficSignal.SignalState.RED);
                signal.setCurrentTimerSec(signal.getNormalCycleSec() / 2);
            } else {
                signal.setState(TrafficSignal.SignalState.GREEN);
                signal.setCurrentTimerSec(signal.getNormalCycleSec() / 2);
            }
        } else {
            signal.setCurrentTimerSec(timer);
        }
    }

    private void checkForVehicleProximity(TrafficSignal signal, List<EmergencyVehicle> vehicles) {
        for (EmergencyVehicle v : vehicles) {
            if (!"AMBULANCE".equals(v.getType()) && !"FIRE".equals(v.getType())) continue;

            double dist = haversine(signal.getLat(), signal.getLng(), v.getLat(), v.getLng());
            if (dist <= OVERRIDE_RADIUS_KM) {
                // Trigger override
                signal.setOverridden(true);
                signal.setOverriddenBy(v.getId());
                signal.setPausedAtSec(signal.getCurrentTimerSec()); // save current timer
                signal.setState(TrafficSignal.SignalState.OVERRIDDEN_GREEN);
                signal.setCurrentTimerSec(0);
                signal.setCctvDetected(true);
                signal.setDetectionConfidence(0.85 + Math.random() * 0.14);
                signal.setOverrideClearCountdown(0);
                return;
            }
        }
    }

    private void handleOverriddenSignal(TrafficSignal signal, List<EmergencyVehicle> vehicles) {
        // Check if overriding vehicle has cleared
        boolean vehicleStillNear = false;
        for (EmergencyVehicle v : vehicles) {
            if (v.getId().equals(signal.getOverriddenBy())) {
                double dist = haversine(signal.getLat(), signal.getLng(), v.getLat(), v.getLng());
                if (dist <= OVERRIDE_RADIUS_KM + 0.2) { // slightly wider to prevent flicker
                    vehicleStillNear = true;
                }
                break;
            }
        }

        if (!vehicleStillNear) {
            int countdown = signal.getOverrideClearCountdown() + 2;
            signal.setOverrideClearCountdown(countdown);
            if (countdown >= CLEAR_HOLD_SEC) {
                // Resume normal cycle from where it was paused
                signal.setOverridden(false);
                signal.setOverriddenBy(null);
                signal.setCctvDetected(false);
                signal.setDetectionConfidence(0.0);
                signal.setOverrideClearCountdown(0);
                signal.setCurrentTimerSec(signal.getPausedAtSec());
                signal.setState(TrafficSignal.SignalState.RED); // resume with RED first
            }
        } else {
            signal.setOverrideClearCountdown(0);
        }
    }

    public List<TrafficSignal> getAllSignals() {
        return new ArrayList<>(signals.values());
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
