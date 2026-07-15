package com.emergency.model;

public class EmergencyVehicle {
    private String id;
    private String type; // AMBULANCE, FIRE, POLICE
    private double lat;
    private double lng;
    private double speed; // km/h
    private String status; // ACTIVE, IDLE
    private String destination;
    private double destLat;
    private double destLng;
    private double heading; // degrees

    public EmergencyVehicle() {}

    public EmergencyVehicle(String id, String type, double lat, double lng, String destination, double destLat, double destLng) {
        this.id = id;
        this.type = type;
        this.lat = lat;
        this.lng = lng;
        this.speed = 60 + Math.random() * 40;
        this.status = "ACTIVE";
        this.destination = destination;
        this.destLat = destLat;
        this.destLng = destLng;
        this.heading = 0;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public double getLat() { return lat; }
    public void setLat(double lat) { this.lat = lat; }
    public double getLng() { return lng; }
    public void setLng(double lng) { this.lng = lng; }
    public double getSpeed() { return speed; }
    public void setSpeed(double speed) { this.speed = speed; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getDestination() { return destination; }
    public void setDestination(String destination) { this.destination = destination; }
    public double getDestLat() { return destLat; }
    public void setDestLat(double destLat) { this.destLat = destLat; }
    public double getDestLng() { return destLng; }
    public void setDestLng(double destLng) { this.destLng = destLng; }
    public double getHeading() { return heading; }
    public void setHeading(double heading) { this.heading = heading; }
}
