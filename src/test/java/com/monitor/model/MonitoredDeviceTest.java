package com.monitor.model;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MonitoredDeviceTest {

    /**
     * Stub Random allowing deterministic testing of health check outcomes.
     */
    private static class FixedRandom extends Random {
        private final double nextDoubleValue;
        private final int nextIntValue;

        FixedRandom(double nextDoubleValue, int nextIntValue) {
            this.nextDoubleValue = nextDoubleValue;
            this.nextIntValue = nextIntValue;
        }

        @Override
        public double nextDouble() {
            return nextDoubleValue;
        }

        @Override
        public int nextInt(int bound) {
            return Math.min(nextIntValue, bound - 1);
        }
    }

    @Test
    void constructors_enforceValidInvariants() {
        assertThrows(IllegalArgumentException.class, () -> new PingDevice("", "Router", "192.168.1.1"));
        assertThrows(IllegalArgumentException.class, () -> new PingDevice("ID1", "  ", "192.168.1.1"));
        assertThrows(IllegalArgumentException.class, () -> new PingDevice("ID1", "Router", ""));
        assertThrows(IllegalArgumentException.class,
                () -> new HttpServiceDevice("ID2", "Web", "192.168.1.2", 0, "/"));
        assertThrows(IllegalArgumentException.class,
                () -> new HttpServiceDevice("ID2", "Web", "192.168.1.2", 70000, "/"));
    }

    @Test
    void httpServiceDevice_normalizesEndpointWithLeadingSlash() {
        HttpServiceDevice withRelative = new HttpServiceDevice("H1", "Grafana", "192.168.1.10", 3000, "api/health");
        HttpServiceDevice withBlank = new HttpServiceDevice("H2", "Nginx", "192.168.1.11", 80, "  ");

        assertEquals("/api/health", withRelative.getEndpoint());
        assertEquals("/", withBlank.getEndpoint());
    }

    @Test
    void pingDevice_transitionsBetweenOfflineWarningAndOnline() {
        PingDevice offlinePing = new PingDevice("P1", "Switch", "192.168.1.2", new FixedRandom(0.01, 20));
        assertFalse(offlinePing.checkHealth());
        assertEquals(Status.OFFLINE, offlinePing.getStatus());
        assertEquals(-1L, offlinePing.getResponseTimeMs());

        PingDevice warningPing = new PingDevice("P2", "NAS", "192.168.1.3", new FixedRandom(0.50, 80));
        assertTrue(warningPing.checkHealth());
        assertEquals(Status.WARNING, warningPing.getStatus());
        assertEquals(85L, warningPing.getResponseTimeMs());

        PingDevice onlinePing = new PingDevice("P3", "Router", "192.168.1.1", new FixedRandom(0.50, 10));
        assertTrue(onlinePing.checkHealth());
        assertEquals(Status.ONLINE, onlinePing.getStatus());
        assertEquals(15L, onlinePing.getResponseTimeMs());
    }

    @Test
    void httpServiceDevice_transitionsBetweenOfflineWarningAndOnline() {
        HttpServiceDevice offlineHttp = new HttpServiceDevice(
                "H1", "Jellyfin", "192.168.1.50", 8096, "/health", new FixedRandom(0.05, 30));
        assertFalse(offlineHttp.checkHealth());
        assertEquals(Status.OFFLINE, offlineHttp.getStatus());
        assertEquals(-1L, offlineHttp.getResponseTimeMs());

        HttpServiceDevice warningHttp = new HttpServiceDevice(
                "H2", "Nextcloud", "192.168.1.60", 443, "/status.php", new FixedRandom(0.50, 130));
        assertTrue(warningHttp.checkHealth());
        assertEquals(Status.WARNING, warningHttp.getStatus());
        assertEquals(140L, warningHttp.getResponseTimeMs());

        HttpServiceDevice onlineHttp = new HttpServiceDevice(
                "H3", "Pi-hole", "192.168.1.53", 80, "/admin", new FixedRandom(0.50, 25));
        assertTrue(onlineHttp.checkHealth());
        assertEquals(Status.ONLINE, onlineHttp.getStatus());
        assertEquals(35L, onlineHttp.getResponseTimeMs());
    }

    @Test
    void compareTo_placesMeasuredAscendingAndOfflineLast() {
        PingDevice fast = new PingDevice("A", "Fast", "10.0.0.1", new FixedRandom(0.5, 5));
        PingDevice slow = new PingDevice("B", "Slow", "10.0.0.2", new FixedRandom(0.5, 60));
        PingDevice offline = new PingDevice("C", "Offline", "10.0.0.3", new FixedRandom(0.01, 1));

        fast.checkHealth();
        slow.checkHealth();
        offline.checkHealth();

        assertTrue(fast.compareTo(slow) < 0);
        assertTrue(slow.compareTo(offline) < 0);
        assertTrue(offline.compareTo(fast) > 0);
    }

    @Test
    void equalsAndHashCode_dependOnId() {
        PingDevice first = new PingDevice("GW-01", "Router A", "192.168.1.1");
        PingDevice duplicateId = new PingDevice("GW-01", "Router B", "192.168.1.254");
        PingDevice differentId = new PingDevice("GW-02", "Router A", "192.168.1.1");

        assertEquals(first, duplicateId);
        assertEquals(first.hashCode(), duplicateId.hashCode());
        assertNotEquals(first, differentId);
    }
}
