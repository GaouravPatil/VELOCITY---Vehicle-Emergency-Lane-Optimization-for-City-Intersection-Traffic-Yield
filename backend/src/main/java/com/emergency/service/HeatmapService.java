package com.emergency.service;

import com.emergency.model.HeatmapPoint;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class HeatmapService {

    // ── Pune crowd/traffic hotspots ──────────────────────────────
    private static final double[][] CROWD_HOTSPOTS = {
        {18.5308, 73.8473, 0.85}, // Shivajinagar
        {18.5074, 73.8077, 0.70}, // Deccan Gymkhana
        {18.5018, 73.8589, 0.90}, // Swargate
        {18.5297, 73.8744, 0.80}, // Pune Station
        {18.5362, 73.8905, 0.55}, // Koregaon Park
        {18.5502, 73.9017, 0.60}, // Kalyani Nagar
        {18.5200, 73.8380, 0.75}, // FC Road
        {18.5163, 73.8556, 0.80}, // Laxmi Road
        {18.5117, 73.8215, 0.65}, // Kothrud Depot
        {18.5580, 73.8061, 0.60}, // Aundh
        {18.5590, 73.7868, 0.55}, // Baner
        {18.5975, 73.7898, 0.70}, // Wakad
        {18.6208, 73.8006, 0.75}, // Pimpri Chowk
        {18.6488, 73.7979, 0.65}, // Chinchwad
        {18.5912, 73.7390, 0.60}, // Hinjewadi
        {18.5685, 73.9143, 0.50}, // Viman Nagar
        {18.5089, 73.9260, 0.60}, // Hadapsar
        {18.4965, 73.8561, 0.55}, // Katraj
        {18.5231, 73.8719, 0.65}, // Jehangir area
    };

    private static final double[][] VEHICLE_HOTSPOTS = {
        {18.5308, 73.8473, 0.70}, // Shivajinagar
        {18.5018, 73.8589, 0.85}, // Swargate
        {18.5580, 73.8061, 0.60}, // Aundh
        {18.5975, 73.7898, 0.80}, // Wakad
        {18.6208, 73.8006, 0.75}, // Pimpri
        {18.5362, 73.8905, 0.55}, // Koregaon Park
        {18.5685, 73.9143, 0.60}, // Viman Nagar
        {18.5089, 73.9260, 0.70}, // Hadapsar
        {18.5912, 73.7390, 0.65}, // Hinjewadi
    };

    private static final double[][] INCIDENT_HOTSPOTS = {
        {18.5018, 73.8589, 0.95}, // Swargate (protest)
        {18.5590, 73.7868, 0.90}, // Baner (VIP convoy)
        {18.6208, 73.8400, 0.88}, // Pimpri-Nashik Hwy (accident)
        {18.5308, 73.8473, 0.80}, // Shivajinagar (rally)
        {18.5362, 73.8905, 0.75}, // Koregaon Park (protest march)
        {18.5163, 73.8556, 0.85}, // Laxmi Road (Ganesh festival)
    };

    public List<HeatmapPoint> generateHeatmapData(String type) {
        List<HeatmapPoint> points = new ArrayList<>();
        Random rng = new Random();

        switch (type) {
            case "CROWD"    -> addHotspots(points, CROWD_HOTSPOTS,   rng, 10, 0.15f, "CROWD");
            case "VEHICLE"  -> addHotspots(points, VEHICLE_HOTSPOTS, rng, 8,  0.20f, "VEHICLE");
            case "INCIDENT" -> addHotspots(points, INCIDENT_HOTSPOTS,rng, 5,  0.10f, "INCIDENT");
            default         -> {
                addHotspots(points, CROWD_HOTSPOTS,    rng, 8,  0.15f, "CROWD");
                addHotspots(points, VEHICLE_HOTSPOTS,  rng, 6,  0.20f, "VEHICLE");
                addHotspots(points, INCIDENT_HOTSPOTS, rng, 4,  0.10f, "INCIDENT");
            }
        }
        return points;
    }

    private void addHotspots(List<HeatmapPoint> points, double[][] hotspots,
                              Random rng, int spread, float radiusDeg, String pointType) {
        for (double[] h : hotspots) {
            double intensity = h[2];
            points.add(new HeatmapPoint(h[0], h[1], intensity, pointType));
            for (int i = 0; i < spread; i++) {
                double angle  = rng.nextDouble() * 2 * Math.PI;
                double radius = rng.nextDouble() * radiusDeg;
                double lat = h[0] + radius * Math.cos(angle);
                double lng = h[1] + radius * Math.sin(angle);
                double intScatter = intensity * (0.4 + rng.nextDouble() * 0.6);
                points.add(new HeatmapPoint(lat, lng, intScatter, pointType));
            }
        }
    }
}
