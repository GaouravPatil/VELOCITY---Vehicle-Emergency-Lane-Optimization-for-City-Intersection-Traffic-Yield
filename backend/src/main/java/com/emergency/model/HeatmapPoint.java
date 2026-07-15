package com.emergency.model;

public class HeatmapPoint {
    private double lat;
    private double lng;
    private double intensity; // 0.0 to 1.0
    private String type; // CROWD, VEHICLE, INCIDENT

    public HeatmapPoint() {}

    public HeatmapPoint(double lat, double lng, double intensity, String type) {
        this.lat = lat;
        this.lng = lng;
        this.intensity = intensity;
        this.type = type;
    }

    public double getLat() { return lat; }
    public void setLat(double lat) { this.lat = lat; }
    public double getLng() { return lng; }
    public void setLng(double lng) { this.lng = lng; }
    public double getIntensity() { return intensity; }
    public void setIntensity(double intensity) { this.intensity = intensity; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
}
