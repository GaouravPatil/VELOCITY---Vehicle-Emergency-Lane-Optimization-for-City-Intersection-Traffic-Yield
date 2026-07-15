package com.emergency.service;

import com.emergency.model.EventZone;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class EventZoneService {

    private final List<EventZone> eventZones = new ArrayList<>();

    public EventZoneService() {
        seedPuneEvents();
    }

    private void seedPuneEvents() {
        // ── Active Pune Events ──────────────────────────────────────────────
        eventZones.add(new EventZone(
            "EVT-PNQ-001",
            "Swargate Bandh Protest",
            EventZone.EventType.PROTEST,
            EventZone.Severity.HIGH,
            18.5018, 73.8589, 0.8,
            "Major road blockade at Swargate chowk. NH-48 affected.",
            "19:00", "Swargate"
        ));

        eventZones.add(new EventZone(
            "EVT-PNQ-002",
            "Shivajinagar Raj. Sabha Rally",
            EventZone.EventType.RALLY,
            EventZone.Severity.MEDIUM,
            18.5308, 73.8473, 0.6,
            "Political rally at Shivajinagar. FC Road and JM Road congested.",
            "18:30", "Shivajinagar"
        ));

        eventZones.add(new EventZone(
            "EVT-PNQ-003",
            "CM VIP Convoy — Baner Road",
            EventZone.EventType.VIP_CONVOY,
            EventZone.Severity.CRITICAL,
            18.5590, 73.7868, 1.0,
            "Chief Minister convoy on Baner-Pashan Link Road. Full road closed.",
            "17:00", "Baner"
        ));

        eventZones.add(new EventZone(
            "EVT-PNQ-004",
            "SPPU Exam — Ganeshkhind Road",
            EventZone.EventType.EXAM,
            EventZone.Severity.LOW,
            18.5529, 73.8276, 0.5,
            "Savitribai Phule Pune University entrance exams. Heavy student traffic.",
            "13:30", "Ganeshkhind"
        ));

        eventZones.add(new EventZone(
            "EVT-PNQ-005",
            "Ganesh Festival Procession — Laxmi Road",
            EventZone.EventType.FESTIVAL,
            EventZone.Severity.HIGH,
            18.5163, 73.8556, 0.7,
            "Ganesh visarjan procession on Laxmi Road. Roads blocked for 3km.",
            "22:00", "Laxmi Road"
        ));

        eventZones.add(new EventZone(
            "EVT-PNQ-006",
            "Multi-vehicle Accident — Pune-Nashik Highway",
            EventZone.EventType.ACCIDENT,
            EventZone.Severity.CRITICAL,
            18.6208, 73.8400, 0.4,
            "4-vehicle pile-up on Pune-Nashik Highway near Pimpri. Right lane blocked.",
            "16:00", "Pimpri-Nashik Hwy"
        ));

        eventZones.add(new EventZone(
            "EVT-PNQ-007",
            "Koregaon Park Protest March",
            EventZone.EventType.PROTEST,
            EventZone.Severity.MEDIUM,
            18.5362, 73.8905, 0.5,
            "Civil rights march from KP Lane 5 to Sassoon Hospital. North Main Rd blocked.",
            "20:00", "Koregaon Park"
        ));

        eventZones.add(new EventZone(
            "EVT-PNQ-008",
            "Hinjewadi IT Park TCS Marathon",
            EventZone.EventType.FESTIVAL,
            EventZone.Severity.LOW,
            18.5912, 73.7390, 1.2,
            "Corporate marathon event. Hinjewadi Phase 1 & 2 roads partially blocked.",
            "11:00", "Hinjewadi"
        ));
    }

    public List<EventZone> getActiveEvents() {
        return eventZones.stream()
            .filter(EventZone::isActive)
            .collect(Collectors.toList());
    }

    public List<EventZone> getAllEvents() {
        return new ArrayList<>(eventZones);
    }

    /**
     * Check if a given route (start → end) passes through any active event zone.
     * Returns list of conflicting event zones.
     */
    public List<EventZone> checkRouteConflicts(double startLat, double startLng,
                                                double endLat, double endLng) {
        List<EventZone> conflicts = new ArrayList<>();
        for (EventZone zone : getActiveEvents()) {
            // Simple check: does the straight-line route pass within zone radius?
            double distToZone = distanceToSegment(zone.getLat(), zone.getLng(),
                startLat, startLng, endLat, endLng);
            if (distToZone <= zone.getRadiusKm()) {
                conflicts.add(zone);
            }
        }
        return conflicts;
    }

    /** Distance from point (px, py) to segment (ax, ay)→(bx, by) in km */
    private double distanceToSegment(double px, double py,
                                     double ax, double ay,
                                     double bx, double by) {
        double dx = bx - ax;
        double dy = by - ay;
        if (dx == 0 && dy == 0) return haversine(px, py, ax, ay);
        double t = Math.max(0, Math.min(1, ((px - ax) * dx + (py - ay) * dy) / (dx * dx + dy * dy)));
        return haversine(px, py, ax + t * dx, ay + t * dy);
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
