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
 * Application service coordinating monitored devices, health check cycles,
 * sorting/filtering operations, and {@link Observer} notifications.
 */
public class MonitoringService {
    private final List<MonitoredDevice> devices = new ArrayList<>();
    private final List<Observer> observers = new ArrayList<>();

    public void addDevice(MonitoredDevice device) throws InvalidDeviceConfigException {
        Objects.requireNonNull(device, "Device cannot be null");
        boolean idExists = devices.stream()
                .anyMatch(existing -> existing.getId().equalsIgnoreCase(device.getId()));
        if (idExists) {
            throw new InvalidDeviceConfigException("Már létezik eszköz ezzel az azonosítóval: " + device.getId());
        }
        devices.add(device);
    }

    public boolean removeDeviceById(String id) {
        if (id == null || id.isBlank()) {
            return false;
        }
        return devices.removeIf(device -> device.getId().equalsIgnoreCase(id.trim()));
    }

    public Optional<MonitoredDevice> findById(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        return devices.stream()
                .filter(device -> device.getId().equalsIgnoreCase(id.trim()))
                .findFirst();
    }

    public List<MonitoredDevice> getDevices() {
        return List.copyOf(devices);
    }

    public List<MonitoredDevice> filterByStatus(Status status) {
        Objects.requireNonNull(status, "Status cannot be null");
        return devices.stream()
                .filter(device -> device.getStatus() == status)
                .toList();
    }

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

    public void addObserver(Observer observer) {
        Objects.requireNonNull(observer, "Observer cannot be null");
        observers.add(observer);
    }

    public void runMonitoringCycle() {
        for (MonitoredDevice device : devices) {
            Status previous = device.getStatus();
            device.checkHealth();
            notifyObservers(device, previous);
        }
    }

    private void notifyObservers(MonitoredDevice device, Status previousStatus) {
        for (Observer observer : observers) {
            observer.onStatusChanged(device, previousStatus);
        }
    }

    public void sortByResponseTime() {
        Collections.sort(devices);
    }

    public void sortByName() {
        devices.sort(Comparator.comparing(d -> d.getName().toLowerCase()));
    }
}
