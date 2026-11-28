package com.monitor.model;

import java.util.Objects;

/**
 * Ez az "ősosztály": minden figyelt eszközben közös dolgok vannak itt (azonosító, név, IP, állapot, válaszidő).
 *
 * Absztrakt, vagyis önmagában nem hozható létre belőle példány. Mindig egy konkrét típus
 * (PingDevice vagy HttpServiceDevice) készül, és a checkHealth() metódust mindkettő a saját módján valósítja meg.
 * Ezt hívják polimorfizmusnak: a program csak "MonitoredDevice"-ként kezeli őket, a futásnál dől el, melyik kód fut le.
 *
 * Comparable: ezért lehet a listát Collections.sort-tal rendezni (lásd compareTo).
 */
public abstract class MonitoredDevice implements Comparable<MonitoredDevice> {

    // Minden mező private (egységbezárás): kívülről csak a getter/setter metódusokon át érhető el.
    private final String id;            // final: az azonosító létrehozás után nem változhat
    private String name;
    private String ipAddress;
    private Status status;
    private long responseTimeMs;        // -1 = még nincs mért érték

    // A konstruktor ellenőrzi az adatokat, így hibás (üres nevű stb.) eszköz nem jöhet létre.
    protected MonitoredDevice(String id, String name, String ipAddress) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Az azonosító nem lehet üres");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("A név nem lehet üres");
        }
        if (ipAddress == null || ipAddress.isBlank()) {
            throw new IllegalArgumentException("Az IP cím nem lehet üres");
        }
        this.id = id.trim();
        this.name = name.trim();
        this.ipAddress = ipAddress.trim();
        this.status = Status.UNKNOWN;
        this.responseTimeMs = -1;
    }

    /**
     * Megvizsgálja az eszközt, és beállítja az állapotát és a válaszidejét.
     * Az utódosztályok írják meg (abstract = itt nincs törzse).
     *
     * @return true, ha elérhető (ONLINE vagy WARNING), false, ha OFFLINE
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
            throw new IllegalArgumentException("A név nem lehet üres");
        }
        this.name = name.trim();
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        if (ipAddress == null || ipAddress.isBlank()) {
            throw new IllegalArgumentException("Az IP cím nem lehet üres");
        }
        this.ipAddress = ipAddress.trim();
    }

    public Status getStatus() {
        return status;
    }

    // protected: csak az utódosztályok (Ping, Http) állíthatják, kívülről senki.
    protected void setStatus(Status status) {
        this.status = Objects.requireNonNull(status, "Az állapot nem lehet null");
    }

    public long getResponseTimeMs() {
        return responseTimeMs;
    }

    protected void setResponseTimeMs(long responseTimeMs) {
        this.responseTimeMs = responseTimeMs;
    }

    /**
     * Rendezési szabály: a gyorsabb eszköz kerül előre.
     * Az, akinek nincs mért ideje (-1, pl. OFFLINE), a lista végére kerül,
     * különben a "-1" lenne a legkisebb szám, és a hibás eszközök állnának legelöl.
     */
    @Override
    public int compareTo(MonitoredDevice other) {
        boolean thisHasNoTime = this.responseTimeMs < 0;
        boolean otherHasNoTime = other.responseTimeMs < 0;

        if (thisHasNoTime && otherHasNoTime) {
            return this.id.compareTo(other.id);   // mindkettő "idő nélküli": azonosító szerint
        }
        if (thisHasNoTime) {
            return 1;                             // én a végére megyek
        }
        if (otherHasNoTime) {
            return -1;                            // a másik megy a végére
        }
        int result = Long.compare(this.responseTimeMs, other.responseTimeMs);
        return result != 0 ? result : this.id.compareTo(other.id);
    }

    // Két eszköz akkor "ugyanaz", ha az azonosítójuk megegyezik.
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

    // Így jelenik meg az eszköz a konzolon.
    @Override
    public String toString() {
        String latencyText = responseTimeMs >= 0 ? responseTimeMs + " ms" : "n/a";
        return String.format("[%s] %s (%s) - %s (%s)", id, name, ipAddress, status, latencyText);
    }
}
