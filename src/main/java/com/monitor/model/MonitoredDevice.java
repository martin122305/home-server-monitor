package com.monitor.model;

import java.util.Objects;

/**
 * Abstract base class representing a network-reachable device or service
 * monitored by the application.
 */
public abstract class MonitoredDevice implements Comparable<MonitoredDevice> {
    private final String id;
    private String name;
    private String ipAddress;
    private Status status;
    private long responseTimeMs;

    protected MonitoredDevice(String id, String name, String ipAddress) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Device ID cannot be empty");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Device name cannot be empty");
        }
        if (ipAddress == null || ipAddress.isBlank()) {
            throw new IllegalArgumentException("IP address cannot be empty");
        }
        this.id = id.trim();
        this.name = name.trim();
        this.ipAddress = ipAddress.trim();
        this.status = Status.UNKNOWN;
        this.responseTimeMs = -1;
    }

    /**
     * Performs a health probe on the target device, updating its {@link Status}
     * and measured response time.
     *
     * @return {@code true} if the device is reachable ({@code ONLINE} or {@code WARNING}),
     *         {@code false} if {@code OFFLINE}
     */
    public abstract boolean checkHealth();

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Device name cannot be empty");
        }
        this.name = name.trim();
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        if (ipAddress == null || ipAddress.isBlank()) {
            throw new IllegalArgumentException("IP address cannot be empty");
        }
        this.ipAddress = ipAddress.trim();
    }

    public Status getStatus() {
        return status;
    }

    protected void setStatus(Status status) {
        this.status = Objects.requireNonNull(status, "Status cannot be null");
    }

    public long getResponseTimeMs() {
        return responseTimeMs;
    }

    protected void setResponseTimeMs(long responseTimeMs) {
        this.responseTimeMs = responseTimeMs;
    }

    /**
     * Orders devices by measured response time ascending; unmeasured or offline devices
     * ({@code responseTimeMs < 0}) are placed at the end of the sorted list.
     */
    @Override
    public int compareTo(MonitoredDevice other) {
        boolean thisUnmeasured = this.responseTimeMs < 0;
        boolean otherUnmeasured = other.responseTimeMs < 0;
        if (thisUnmeasured && otherUnmeasured) {
            return this.id.compareTo(other.id);
        }
        if (thisUnmeasured) {
            return 1;
        }
        if (otherUnmeasured) {
            return -1;
        }
        int cmp = Long.compare(this.responseTimeMs, other.responseTimeMs);
        return cmp != 0 ? cmp : this.id.compareTo(other.id);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MonitoredDevice that)) return false;
        return id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        String latencyText = responseTimeMs >= 0 ? responseTimeMs + " ms" : "n/a";
        return String.format("[%s] %s (%s) - %s (%s)", id, name, ipAddress, status, latencyText);
    }
}
