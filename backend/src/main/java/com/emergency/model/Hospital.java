package com.emergency.model;

public class Hospital {

    public enum ReadinessStatus { READY, PREPARING, BUSY, DIVERT }

    private String id;
    private String name;
    private double lat;
    private double lng;
    private String address;
    private String[] specialities;
    private int totalBeds;
    private int availableBeds;
    private ReadinessStatus readinessStatus;
    private String incomingAmbulanceId;
    private int incomingEtaMin;
    private String aiPatientBriefing;
    private String contact;

    public Hospital() {}

    public Hospital(String id, String name, double lat, double lng,
                    String address, String[] specialities,
                    int totalBeds, int availableBeds, String contact) {
        this.id = id;
        this.name = name;
        this.lat = lat;
        this.lng = lng;
        this.address = address;
        this.specialities = specialities;
        this.totalBeds = totalBeds;
        this.availableBeds = availableBeds;
        this.readinessStatus = ReadinessStatus.READY;
        this.contact = contact;
        this.incomingEtaMin = -1;
    }

    // ── Getters & Setters ──
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public double getLat() { return lat; }
    public void setLat(double lat) { this.lat = lat; }

    public double getLng() { return lng; }
    public void setLng(double lng) { this.lng = lng; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String[] getSpecialities() { return specialities; }
    public void setSpecialities(String[] specialities) { this.specialities = specialities; }

    public int getTotalBeds() { return totalBeds; }
    public void setTotalBeds(int totalBeds) { this.totalBeds = totalBeds; }

    public int getAvailableBeds() { return availableBeds; }
    public void setAvailableBeds(int availableBeds) { this.availableBeds = availableBeds; }

    public ReadinessStatus getReadinessStatus() { return readinessStatus; }
    public void setReadinessStatus(ReadinessStatus readinessStatus) { this.readinessStatus = readinessStatus; }

    public String getIncomingAmbulanceId() { return incomingAmbulanceId; }
    public void setIncomingAmbulanceId(String incomingAmbulanceId) { this.incomingAmbulanceId = incomingAmbulanceId; }

    public int getIncomingEtaMin() { return incomingEtaMin; }
    public void setIncomingEtaMin(int incomingEtaMin) { this.incomingEtaMin = incomingEtaMin; }

    public String getAiPatientBriefing() { return aiPatientBriefing; }
    public void setAiPatientBriefing(String aiPatientBriefing) { this.aiPatientBriefing = aiPatientBriefing; }

    public String getContact() { return contact; }
    public void setContact(String contact) { this.contact = contact; }
}
