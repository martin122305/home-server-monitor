package com.monitor.service;

import com.monitor.exception.InvalidDeviceConfigException;
import com.monitor.model.MonitoredDevice;
import com.monitor.model.Status;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * A program "agya": ez tartja nyilván az eszközöket és a megfigyelőket, ez futtatja az ellenőrzést,
 * rendez, szűr és keres. Itt NINCS kiírás és NINCS fájlkezelés, csak az üzleti logika,
 * ezért könnyű tesztelni.
 *
 * Az Observer minta "Subject" (téma) szerepét tölti be: az ellenőrzés után értesíti a megfigyelőket.
 */
public class MonitoringService {

    // Az eszközök listája. A List<MonitoredDevice> generikus: bármilyen leszármazott belefér (Ping, Http).
    private final List<MonitoredDevice> devices = new ArrayList<>();
    private final List<Observer> observers = new ArrayList<>();

    /** Új eszköz felvétele. Ha már van ilyen azonosító (kis/nagybetűtől függetlenül), hibát dob. */
    public void addDevice(MonitoredDevice device) throws InvalidDeviceConfigException {
        Objects.requireNonNull(device, "Az eszköz nem lehet null");
        boolean idAlreadyExists = devices.stream()
                .anyMatch(existing -> existing.getId().equalsIgnoreCase(device.getId()));
        if (idAlreadyExists) {
            throw new InvalidDeviceConfigException("Már létezik eszköz ezzel az azonosítóval: " + device.getId());
        }
        devices.add(device);
    }

    /** Törlés azonosító alapján. Igazat ad vissza, ha talált és törölt valamit. */
    public boolean removeDeviceById(String id) {
        if (id == null || id.isBlank()) {
            return false;
        }
        // removeIf: kitörli az összes olyat, amire a feltétel igaz (a "->" egy lambda, egy rövid névtelen függvény).
        return devices.removeIf(device -> device.getId().equalsIgnoreCase(id.trim()));
    }

    /** Azonosító alapján keres. Optional = "lehet, hogy van eredmény, lehet, hogy nincs" (null helyett). */
    public Optional<MonitoredDevice> findById(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        return devices.stream()
                .filter(device -> device.getId().equalsIgnoreCase(id.trim()))
                .findFirst();
    }

    /** Másolatot ad vissza, így kívülről nem lehet elrontani a belső listát. */
    public List<MonitoredDevice> getDevices() {
        return List.copyOf(devices);
    }

    /** Csak azokat adja vissza, amelyek a megadott állapotban vannak. */
    public List<MonitoredDevice> filterByStatus(Status status) {
        Objects.requireNonNull(status, "Az állapot nem lehet null");
        return devices.stream()
                .filter(device -> device.getStatus() == status)
                .toList();
    }

    /** Szabad szavas keresés a névben, az IP-ben és az azonosítóban (kis/nagybetű nem számít). */
    public List<MonitoredDevice> searchByQuery(String query) {
        if (query == null || query.isBlank()) {
            return getDevices();
        }
        String needle = query.trim().toLowerCase();
        return devices.stream()
                .filter(device -> device.getName().toLowerCase().contains(needle)
                        || device.getIpAddress().toLowerCase().contains(needle)
                        || device.getId().toLowerCase().contains(needle))
                .toList();
    }

    /** Feliratkozás: ettől kezdve a megfigyelő értesítést kap minden ellenőrzés után. */
    public void addObserver(Observer observer) {
        Objects.requireNonNull(observer, "A megfigyelő nem lehet null");
        observers.add(observer);
    }

    /** Végigmegy az összes eszközön, ellenőrzi őket, és szól a megfigyelőknek. */
    public void runMonitoringCycle() {
        for (MonitoredDevice device : devices) {
            Status previous = device.getStatus();   // eltesszük a régi állapotot
            device.checkHealth();                   // itt dől el, melyik típus mit csinál (polimorfizmus)
            notifyObservers(device, previous);
        }
    }

    private void notifyObservers(MonitoredDevice device, Status previousStatus) {
        for (Observer observer : observers) {
            observer.onStatusChanged(device, previousStatus);
        }
    }

    /** Válaszidő szerint rendez, a MonitoredDevice.compareTo szabálya alapján. */
    public void sortByResponseTime() {
        Collections.sort(devices);
    }

    /** Név szerint rendez ABC-sorrendben. A Comparator egy külön rendezési szabály. */
    public void sortByName() {
        devices.sort(Comparator.comparing(device -> device.getName().toLowerCase()));
    }
}
