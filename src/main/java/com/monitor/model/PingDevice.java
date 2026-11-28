package com.monitor.model;

import java.util.Objects;
import java.util.Random;

/**
 * Egy hálózati eszköz (pl. router, NAS), amit "pingeléssel" figyelünk.
 *
 * FONTOS: a mérés itt szimulált, vagyis a válaszidőt véletlenszám adja. Így a program
 * bármilyen gépen kipróbálható, valódi szerverek nélkül is.
 */
public class PingDevice extends MonitoredDevice {

    // Ennél lassabb válasz már figyelmeztetést (WARNING) jelent.
    public static final long WARNING_LATENCY_MS = 70L;

    // 10% eséllyel "kiesik" az eszköz a szimulációban.
    private static final double OFFLINE_PROBABILITY = 0.10;

    // A véletlenszám-generátort kívülről is meg lehet adni, ezt használják a tesztek,
    // hogy előre kiszámítható eredményt kapjanak.
    private final Random random;

    public PingDevice(String id, String name, String ipAddress) {
        this(id, name, ipAddress, new Random());
    }

    public PingDevice(String id, String name, String ipAddress, Random random) {
        super(id, name, ipAddress);
        this.random = Objects.requireNonNull(random, "A véletlenszám-forrás nem lehet null");
    }

    @Override
    public boolean checkHealth() {
        // 1. Kiesett az eszköz?
        if (random.nextDouble() < OFFLINE_PROBABILITY) {
            setResponseTimeMs(-1);
            setStatus(Status.OFFLINE);
            return false;
        }

        // 2. Ha él, kap egy válaszidőt 5 és 99 ms között.
        long latency = random.nextInt(95) + 5L;
        setResponseTimeMs(latency);

        // 3. Lassú? Akkor WARNING, különben ONLINE.
        setStatus(latency > WARNING_LATENCY_MS ? Status.WARNING : Status.ONLINE);
        return true;
    }
}
