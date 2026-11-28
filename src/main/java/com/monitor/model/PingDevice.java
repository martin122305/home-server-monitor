package com.monitor.model;

import java.util.Objects;
import java.util.Random;

/**
 * Represents a host monitored via ICMP ping reachability and round-trip latency.
 */
public class PingDevice extends MonitoredDevice {
    public static final long WARNING_LATENCY_MS = 70L;
    private static final double OFFLINE_PROBABILITY = 0.10;

    private final Random random;

    public PingDevice(String id, String name, String ipAddress) {
        this(id, name, ipAddress, new Random());
    }

    public PingDevice(String id, String name, String ipAddress, Random random) {
        super(id, name, ipAddress);
        this.random = Objects.requireNonNull(random, "Random source cannot be null");
    }

    @Override
    public boolean checkHealth() {
        if (random.nextDouble() < OFFLINE_PROBABILITY) {
            setResponseTimeMs(-1);
            setStatus(Status.OFFLINE);
            return false;
        }

        long latency = random.nextInt(95) + 5L;
        setResponseTimeMs(latency);
        setStatus(latency > WARNING_LATENCY_MS ? Status.WARNING : Status.ONLINE);
        return true;
    }
}
