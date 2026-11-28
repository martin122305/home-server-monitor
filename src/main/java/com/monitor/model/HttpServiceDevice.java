package com.monitor.model;

import java.util.Objects;
import java.util.Random;

/**
 * Represents an HTTP web service monitored by port and health endpoint.
 */
public class HttpServiceDevice extends MonitoredDevice {
    public static final long WARNING_LATENCY_MS = 120L;
    private static final double OFFLINE_PROBABILITY = 0.15;

    private final int port;
    private final String endpoint;
    private final Random random;

    public HttpServiceDevice(String id, String name, String ipAddress, int port, String endpoint) {
        this(id, name, ipAddress, port, endpoint, new Random());
    }

    public HttpServiceDevice(String id, String name, String ipAddress, int port, String endpoint, Random random) {
        super(id, name, ipAddress);
        if (port <= 0 || port > 65535) {
            throw new IllegalArgumentException("Port number must be between 1 and 65535");
        }
        this.port = port;
        this.endpoint = normalizeEndpoint(endpoint);
        this.random = Objects.requireNonNull(random, "Random source cannot be null");
    }

    private static String normalizeEndpoint(String endpoint) {
        if (endpoint == null || endpoint.isBlank()) {
            return "/";
        }
        String trimmed = endpoint.trim();
        return trimmed.startsWith("/") ? trimmed : "/" + trimmed;
    }

    public int getPort() {
        return port;
    }

    public String getEndpoint() {
        return endpoint;
    }

    @Override
    public boolean checkHealth() {
        if (random.nextDouble() < OFFLINE_PROBABILITY) {
            setResponseTimeMs(-1);
            setStatus(Status.OFFLINE);
            return false;
        }

        long latency = random.nextInt(170) + 10L;
        setResponseTimeMs(latency);
        setStatus(latency > WARNING_LATENCY_MS ? Status.WARNING : Status.ONLINE);
        return true;
    }

    @Override
    public String toString() {
        String latencyText = getResponseTimeMs() >= 0 ? getResponseTimeMs() + " ms" : "n/a";
        return String.format("[%s] %s (http://%s:%d%s) - %s (%s)",
                getId(), getName(), getIpAddress(), port, endpoint, getStatus(), latencyText);
    }
}
