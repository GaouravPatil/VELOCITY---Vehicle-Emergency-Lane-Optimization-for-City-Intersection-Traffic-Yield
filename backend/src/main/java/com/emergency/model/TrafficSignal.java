package com.emergency.model;

import java.util.ArrayList;
import java.util.List;

public class TrafficSignal {

    public enum SignalState { GREEN, RED, YELLOW, OVERRIDDEN_GREEN }

    private String id;
    private String location;
    private double lat;
    private double lng;
    private SignalState state;
    private int normalCycleSec;       // total green+red cycle duration
    private int currentTimerSec;      // seconds remaining in current phase
    private int pausedAtSec;          // timer value when paused
    private boolean overridden;
    private String overriddenBy;      // vehicle ID that triggered override
    private boolean cctvDetected;
    private double detectionConfidence;
    private int overrideClearCountdown; // seconds until resume after vehicle passes
    private List<String> lanes;        // lane labels: N→S, E→W, etc.

    public TrafficSignal() {
        this.lanes = new ArrayList<>();
    }

    public TrafficSignal(String id, String location, double lat, double lng,
                         int normalCycleSec, List<String> lanes) {
        this.id = id;
        this.location = location;
        this.lat = lat;
        this.lng = lng;
        this.normalCycleSec = normalCycleSec;
        this.currentTimerSec = normalCycleSec;
        this.state = SignalState.RED;
        this.overridden = false;
        this.cctvDetected = false;
        this.detectionConfidence = 0.0;
        this.pausedAtSec = 0;
        this.overrideClearCountdown = 0;
        this.lanes = lanes != null ? lanes : new ArrayList<>();
    }

    // ── Getters & Setters ──
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public double getLat() { return lat; }
    public void setLat(double lat) { this.lat = lat; }

    public double getLng() { return lng; }
    public void setLng(double lng) { this.lng = lng; }

    public SignalState getState() { return state; }
    public void setState(SignalState state) { this.state = state; }

    public int getNormalCycleSec() { return normalCycleSec; }
    public void setNormalCycleSec(int normalCycleSec) { this.normalCycleSec = normalCycleSec; }

    public int getCurrentTimerSec() { return currentTimerSec; }
    public void setCurrentTimerSec(int currentTimerSec) { this.currentTimerSec = currentTimerSec; }

    public int getPausedAtSec() { return pausedAtSec; }
    public void setPausedAtSec(int pausedAtSec) { this.pausedAtSec = pausedAtSec; }

    public boolean isOverridden() { return overridden; }
    public void setOverridden(boolean overridden) { this.overridden = overridden; }

    public String getOverriddenBy() { return overriddenBy; }
    public void setOverriddenBy(String overriddenBy) { this.overriddenBy = overriddenBy; }

    public boolean isCctvDetected() { return cctvDetected; }
    public void setCctvDetected(boolean cctvDetected) { this.cctvDetected = cctvDetected; }

    public double getDetectionConfidence() { return detectionConfidence; }
    public void setDetectionConfidence(double detectionConfidence) { this.detectionConfidence = detectionConfidence; }

    public int getOverrideClearCountdown() { return overrideClearCountdown; }
    public void setOverrideClearCountdown(int overrideClearCountdown) { this.overrideClearCountdown = overrideClearCountdown; }

    public List<String> getLanes() { return lanes; }
    public void setLanes(List<String> lanes) { this.lanes = lanes; }
}
