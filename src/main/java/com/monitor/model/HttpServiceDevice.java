package com.monitor.model;

import java.util.Objects;
import java.util.Random;

/**
 * Egy webes szolgáltatás (pl. Jellyfin, Grafana), amit IP + port + útvonal alapján figyelünk.
 * A PingDevice-hoz képest két plusz adata van: a port és az endpoint.
 *
 * A mérés ugyanúgy szimulált, mint a PingDevice-nál.
 */
public class HttpServiceDevice extends MonitoredDevice {

    // A webes szolgáltatások lassabbak, ezért itt magasabb a figyelmeztetési határ.
    public static final long WARNING_LATENCY_MS = 120L;
    private static final double OFFLINE_PROBABILITY = 0.15;

    private final int port;
    private final String endpoint;
    private final Random random;

    public HttpServiceDevice(String id, String name, String ipAddress, int port, String endpoint) {
        this(id, name, ipAddress, port, endpoint, new Random());
    }

    public HttpServiceDevice(String id, String name, String ipAddress, int port, String endpoint, Random random) {
        super(id, name, ipAddress);   // az ősosztály konstruktora ellenőrzi az id/név/IP adatokat
        if (port <= 0 || port > 65535) {
            throw new IllegalArgumentException("A portnak 1 és 65535 között kell lennie");
        }
        this.port = port;
        this.endpoint = normalizeEndpoint(endpoint);
        this.random = Objects.requireNonNull(random, "A véletlenszám-forrás nem lehet null");
    }

    // Az útvonal mindig "/"-jellel kezdődjön, üres esetén legyen "/".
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

        long latency = random.nextInt(170) + 10L;   // 10 és 179 ms között
        setResponseTimeMs(latency);
        setStatus(latency > WARNING_LATENCY_MS ? Status.WARNING : Status.ONLINE);
        return true;
    }

    // A weboldalnak teljes URL-t írunk ki, így jobban látszik, mit figyelünk.
    @Override
    public String toString() {
        String latencyText = getResponseTimeMs() >= 0 ? getResponseTimeMs() + " ms" : "n/a";
        return String.format("[%s] %s (http://%s:%d%s) - %s (%s)",
                getId(), getName(), getIpAddress(), port, endpoint, getStatus(), latencyText);
    }
}
