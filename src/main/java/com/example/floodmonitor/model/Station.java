package com.example.floodmonitor.model;

/**
 * Domain object of a measuring station.
 * <p>
 * The thresholds are stored per station, because every river section has a
 * different normal water level. {@code active} and {@code status} are mutable,
 * because the simulation switches the status (e.g. to {@link StationStatus#MAINTENANCE}).
 */
public class Station {

    private final String id;
    private final String name;
    private final String river;
    private final Location location;
    /** Typical water level in cm. */
    private final double normalWaterLevel;
    /** Water level in cm from which a WARNING is raised. */
    private final double warningWaterLevel;
    /** Water level in cm from which a CRITICAL warning is raised. */
    private final double criticalWaterLevel;
    /** Flow rate in m³/s at the normal water level (used by the simulation). */
    private final double normalFlowRate;
    private volatile boolean active;
    private volatile StationStatus status;

    public Station(String id, String name, String river, Location location,
                   double normalWaterLevel, double warningWaterLevel, double criticalWaterLevel,
                   double normalFlowRate, boolean active, StationStatus status) {
        this.id = id;
        this.name = name;
        this.river = river;
        this.location = location;
        this.normalWaterLevel = normalWaterLevel;
        this.warningWaterLevel = warningWaterLevel;
        this.criticalWaterLevel = criticalWaterLevel;
        this.normalFlowRate = normalFlowRate;
        this.active = active;
        this.status = status;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getRiver() { return river; }
    public Location getLocation() { return location; }
    public double getNormalWaterLevel() { return normalWaterLevel; }
    public double getWarningWaterLevel() { return warningWaterLevel; }
    public double getCriticalWaterLevel() { return criticalWaterLevel; }
    public double getNormalFlowRate() { return normalFlowRate; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public StationStatus getStatus() { return status; }
    public void setStatus(StationStatus status) { this.status = status; }
}
