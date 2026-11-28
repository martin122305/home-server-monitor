package com.monitor.service;

import com.monitor.exception.InvalidDeviceConfigException;
import com.monitor.model.MonitoredDevice;
import com.monitor.model.Status;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MonitoringServiceTest {

    private static class StubDevice extends MonitoredDevice {
        private final Status targetStatus;
        private final long targetLatency;

        StubDevice(String id, String name, String ip, Status targetStatus, long targetLatency) {
            super(id, name, ip);
            this.targetStatus = targetStatus;
            this.targetLatency = targetLatency;
        }

        @Override
        public boolean checkHealth() {
            setStatus(targetStatus);
            setResponseTimeMs(targetLatency);
            return targetStatus != Status.OFFLINE;
        }
    }

    @Test
    void addDevice_rejectsDuplicateIdsCaseInsensitively() throws InvalidDeviceConfigException {
        MonitoringService service = new MonitoringService();
        service.addDevice(new StubDevice("GW-01", "Gateway", "192.168.1.1", Status.ONLINE, 10));

        assertThrows(InvalidDeviceConfigException.class,
                () -> service.addDevice(new StubDevice("gw-01", "Other", "192.168.1.2", Status.ONLINE, 12)));
    }

    @Test
    void runMonitoringCycle_notifiesRegisteredObserversWithPreviousAndCurrentStatus() throws InvalidDeviceConfigException {
        MonitoringService service = new MonitoringService();
        StubDevice router = new StubDevice("GW-01", "Router", "192.168.1.1", Status.ONLINE, 12);
        StubDevice media = new StubDevice("SRV-01", "Jellyfin", "192.168.1.50", Status.OFFLINE, -1);
        service.addDevice(router);
        service.addDevice(media);

        List<String> events = new ArrayList<>();
        service.addObserver((device, previous) ->
                events.add(device.getId() + ":" + previous + "->" + device.getStatus()));

        service.runMonitoringCycle();

        assertEquals(List.of(
                "GW-01:UNKNOWN->ONLINE",
                "SRV-01:UNKNOWN->OFFLINE"
        ), events);
    }

    @Test
    void sortingFilteringAndSearching_workAcrossPolymorphicDevices() throws InvalidDeviceConfigException {
        MonitoringService service = new MonitoringService();
        service.addDevice(new StubDevice("D1", "Zebra NAS", "10.0.0.30", Status.WARNING, 85));
        service.addDevice(new StubDevice("D2", "Alpha DNS", "10.0.0.10", Status.ONLINE, 8));
        service.addDevice(new StubDevice("D3", "Beta Backup", "10.0.0.20", Status.OFFLINE, -1));

        service.runMonitoringCycle();
        service.sortByResponseTime();

        List<MonitoredDevice> byLatency = service.getDevices();
        assertEquals(List.of("D2", "D1", "D3"),
                byLatency.stream().map(MonitoredDevice::getId).toList());

        service.sortByName();
        assertEquals(List.of("D2", "D3", "D1"),
                service.getDevices().stream().map(MonitoredDevice::getId).toList());

        assertEquals(1, service.filterByStatus(Status.OFFLINE).size());
        assertEquals("D3", service.filterByStatus(Status.OFFLINE).get(0).getId());

        assertEquals(1, service.searchByQuery("zebra").size());
        assertTrue(service.removeDeviceById("d1"));
        assertFalse(service.removeDeviceById("NON-EXISTENT"));
        assertEquals(2, service.getDevices().size());
    }
}
