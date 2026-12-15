package com.example.floodmonitor.model;

/**
 * Technical state of a measuring station.
 */
public enum StationStatus {
    /** Station works normally and sends measurements. */
    ONLINE,
    /** Station needs maintenance, e.g. because the battery is almost empty. */
    MAINTENANCE,
    /** Station is out of order and does not send measurements. */
    OFFLINE
}
