package com.emergency.model;

public class EventZone {

    public enum EventType { PROTEST, RALLY, VIP_CONVOY, EXAM, FESTIVAL, ACCIDENT }
    public enum Severity   { LOW, MEDIUM, HIGH, CRITICAL }

    private String id;
    private String name;
    private EventType type;
    private Severity severity;
    private double lat;
    private double lng;
    private double radiusKm;
    private String description;
    private String expectedClearTime;   // HH:mm
    private boolean active;
    private String location;
    private String[] affectedRoutes;

    public EventZone() {}

    public EventZone(String id, String name, EventType type, Severity severity,
                     double lat, double lng, double radiusKm,
                     String description, String expectedClearTime, String location) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.severity = severity;
        this.lat = lat;
        this.lng = lng;
        this.radiusKm = radiusKm;
        this.description = description;
        this.expectedClearTime = expectedClearTime;
        this.active = true;
        this.location = location;
        this.affectedRoutes = new String[]{};
    }

    // ── Getters & Setters ──
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public EventType getType() { return type; }
    public void setType(EventType type) { this.type = type; }

    public Severity getSeverity() { return severity; }
    public void setSeverity(Severity severity) { this.severity = severity; }

    public double getLat() { return lat; }
    public void setLat(double lat) { this.lat = lat; }

    public double getLng() { return lng; }
    public void setLng(double lng) { this.lng = lng; }

    public double getRadiusKm() { return radiusKm; }
    public void setRadiusKm(double radiusKm) { this.radiusKm = radiusKm; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getExpectedClearTime() { return expectedClearTime; }
    public void setExpectedClearTime(String expectedClearTime) { this.expectedClearTime = expectedClearTime; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String[] getAffectedRoutes() { return affectedRoutes; }
    public void setAffectedRoutes(String[] affectedRoutes) { this.affectedRoutes = affectedRoutes; }
}
