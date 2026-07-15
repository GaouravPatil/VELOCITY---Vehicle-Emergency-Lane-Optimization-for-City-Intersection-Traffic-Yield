package com.emergency.service;

import com.emergency.model.EmergencyVehicle;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class VehicleSimulationService {

    private final SimpMessagingTemplate messagingTemplate;
    private final Map<String, EmergencyVehicle> vehicles = new LinkedHashMap<>();

    // ── Pune Landmarks (breadcrumb waypoints) ──
    private static final double[][] PUNE_POINTS = {
        // Central Pune
        {18.5308, 73.8473}, // Shivajinagar
        {18.5074, 73.8077}, // Deccan Gymkhana
        {18.5197, 73.8535}, // KEM / Sassoon Hospital
        {18.5185, 73.8799}, // Camp / MG Road
        {18.5018, 73.8589}, // Swargate
        {18.5297, 73.8744}, // Pune Railway Station
        // East Pune
        {18.5362, 73.8905}, // Koregaon Park
        {18.5502, 73.9017}, // Kalyani Nagar
        {18.5685, 73.9143}, // Viman Nagar
        {18.5089, 73.9260}, // Hadapsar
        {18.5165, 73.9269}, // Magarpatta City
        // North Pune
        {18.5580, 73.8061}, // Aundh
        {18.5590, 73.7868}, // Baner
        {18.5975, 73.7898}, // Wakad
        {18.6208, 73.8006}, // Pimpri Chowk
        {18.6488, 73.7979}, // Chinchwad
        {18.5912, 73.7390}, // Hinjewadi IT Park
        // South / West Pune
        {18.4965, 73.8561}, // Katraj
        {18.4608, 73.8500}, // Ambegaon
        {18.4971, 73.8196}, // Vadgaon Budruk
        {18.5231, 73.8719}, // Jehangir Hospital area
        {18.5117, 73.8215}, // Kothrud
    };

    public VehicleSimulationService(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
        initPuneVehicles();
    }

    private void initPuneVehicles() {
        // ── Ambulances ──
        vehicles.put("AMB-PNQ-01", new EmergencyVehicle("AMB-PNQ-01", "AMBULANCE",
            18.5308, 73.8473, "KEM Hospital, Rasta Peth", 18.5197, 73.8535));
        vehicles.put("AMB-PNQ-02", new EmergencyVehicle("AMB-PNQ-02", "AMBULANCE",
            18.5685, 73.9143, "Deenanath Mangeshkar Hospital", 18.5117, 73.8215));
        vehicles.put("AMB-PNQ-03", new EmergencyVehicle("AMB-PNQ-03", "AMBULANCE",
            18.6208, 73.8006, "Ruby Hall Clinic, Camp", 18.5287, 73.8812));

        // ── Fire Brigade ──
        vehicles.put("FIRE-PNQ-01", new EmergencyVehicle("FIRE-PNQ-01", "FIRE",
            18.5018, 73.8589, "Swargate Fire Station", 18.5074, 73.8077));
        vehicles.put("FIRE-PNQ-02", new EmergencyVehicle("FIRE-PNQ-02", "FIRE",
            18.5975, 73.7898, "Wakad Incident Site", 18.5912, 73.7390));

        // ── Police ──
        vehicles.put("POL-PNQ-01", new EmergencyVehicle("POL-PNQ-01", "POLICE",
            18.5362, 73.8905, "Koregaon Park PS", 18.5185, 73.8799));
        vehicles.put("POL-PNQ-02", new EmergencyVehicle("POL-PNQ-02", "POLICE",
            18.5580, 73.8061, "Aundh PS", 18.5297, 73.8744));
        vehicles.put("POL-PNQ-03", new EmergencyVehicle("POL-PNQ-03", "POLICE",
            18.6488, 73.7979, "Chinchwad PS", 18.6208, 73.8006));
    }

    @Scheduled(fixedRateString = "${simulation.interval.ms}")
    public void updateVehiclePositions() {
        for (EmergencyVehicle vehicle : vehicles.values()) {
            moveVehicleTowardsDestination(vehicle);
        }
        messagingTemplate.convertAndSend("/topic/vehicles", new ArrayList<>(vehicles.values()));
    }

    private void moveVehicleTowardsDestination(EmergencyVehicle vehicle) {
        double latDiff = vehicle.getDestLat() - vehicle.getLat();
        double lngDiff = vehicle.getDestLng() - vehicle.getLng();
        double distance = Math.sqrt(latDiff * latDiff + lngDiff * lngDiff);

        if (distance < 0.004) {
            // Reached destination — pick next Pune waypoint
            double[] newDest = pickNearbyPuneDestination(vehicle.getLat(), vehicle.getLng());
            vehicle.setDestLat(newDest[0]);
            vehicle.setDestLng(newDest[1]);
            return;
        }

        // Move step (~2s of movement)
        double stepSize = 0.0003 + Math.random() * 0.0002;
        double ratio = stepSize / distance;

        vehicle.setLat(vehicle.getLat() + latDiff * ratio);
        vehicle.setLng(vehicle.getLng() + lngDiff * ratio);

        // Heading in degrees
        double heading = Math.toDegrees(Math.atan2(lngDiff, latDiff));
        vehicle.setHeading(heading);

        // Speed variation by type
        if ("AMBULANCE".equals(vehicle.getType())) {
            vehicle.setSpeed(60 + Math.random() * 40);
        } else if ("FIRE".equals(vehicle.getType())) {
            vehicle.setSpeed(50 + Math.random() * 30);
        } else {
            vehicle.setSpeed(40 + Math.random() * 40);
        }
    }

    /**
     * Pick a nearby destination within Pune bounds (~20km radius).
     */
    private double[] pickNearbyPuneDestination(double lat, double lng) {
        List<double[]> nearby = new ArrayList<>();
        for (double[] pt : PUNE_POINTS) {
            double dist = Math.sqrt(Math.pow(pt[0] - lat, 2) + Math.pow(pt[1] - lng, 2));
            if (dist < 0.25 && dist > 0.01) { // 0.01 avoids same spot
                nearby.add(pt);
            }
        }
        if (nearby.isEmpty()) {
            // Fallback: any Pune point
            return PUNE_POINTS[(int)(Math.random() * PUNE_POINTS.length)];
        }
        return nearby.get((int)(Math.random() * nearby.size()));
    }

    public List<EmergencyVehicle> getAllVehicles() {
        return new ArrayList<>(vehicles.values());
    }

    public static double[][] getPunePoints() {
        return PUNE_POINTS;
    }
}
