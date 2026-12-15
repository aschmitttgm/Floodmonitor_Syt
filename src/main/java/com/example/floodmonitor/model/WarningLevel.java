package com.example.floodmonitor.model;

/**
 * Flood warning level that is always calculated on the server.
 */
public enum WarningLevel {
    /** Water level is below the warning threshold. */
    NORMAL,
    /** Water level reached the warning threshold (or a steep rise during heavy rain). */
    WARNING,
    /** Water level reached the critical threshold. */
    CRITICAL,
    /** No current or no valid measurement is available. */
    UNKNOWN
}
