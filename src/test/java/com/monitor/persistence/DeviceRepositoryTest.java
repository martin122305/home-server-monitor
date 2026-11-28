package com.monitor.persistence;

import com.monitor.model.HttpServiceDevice;
import com.monitor.model.MonitoredDevice;
import com.monitor.model.PingDevice;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeviceRepositoryTest {

    @TempDir
    Path tempDir;

    @Test
    void loadDevices_returnsEmptyListWhenFileDoesNotExist() throws IOException {
        DeviceRepository repository = new DeviceRepository(tempDir.resolve("missing.txt"));
        assertTrue(repository.loadDevices().isEmpty());
    }

    @Test
    void saveAndLoadDevices_preservesBothConcreteTypesAndUtf8Names() throws IOException {
        Path file = tempDir.resolve("nested").resolve("devices.txt");
        DeviceRepository repository = new DeviceRepository(file);

        List<MonitoredDevice> original = List.of(
                new PingDevice("GW-01", "Központi Átjáró", "192.168.1.1"),
                new HttpServiceDevice("SRV-01", "Média Szerver", "192.168.1.50", 8096, "/health")
        );

        repository.saveDevices(original);
        List<MonitoredDevice> loaded = repository.loadDevices();

        assertEquals(2, loaded.size());
        PingDevice ping = assertInstanceOf(PingDevice.class, loaded.get(0));
        assertEquals("GW-01", ping.getId());
        assertEquals("Központi Átjáró", ping.getName());
        assertEquals("192.168.1.1", ping.getIpAddress());

        HttpServiceDevice http = assertInstanceOf(HttpServiceDevice.class, loaded.get(1));
        assertEquals("SRV-01", http.getId());
        assertEquals("Média Szerver", http.getName());
        assertEquals(8096, http.getPort());
        assertEquals("/health", http.getEndpoint());
    }

    @Test
    void loadDevices_skipsCorruptedRecordsWithoutCrashing() throws IOException {
        Path file = tempDir.resolve("corrupted.txt");
        Files.writeString(file, String.join("\n",
                "# Comment line",
                "",
                "PING;GW-01;Valid Router;192.168.1.1",
                "HTTP;BAD-PORT;Broken Web;192.168.1.2;notANumber;/health",
                "HTTP;OUT-OF-RANGE;Broken Port;192.168.1.3;99999;/health",
                "PING;BAD-IP;Broken Host;999.999.999.999",
                "UNKNOWN;X1;Mystery;192.168.1.4",
                "HTTP;SRV-02;Grafana;192.168.1.60;3000;/api/health"
        ), StandardCharsets.UTF_8);

        DeviceRepository repository = new DeviceRepository(file);
        List<MonitoredDevice> loaded = repository.loadDevices();

        assertEquals(2, loaded.size());
        assertEquals("GW-01", loaded.get(0).getId());
        assertEquals("SRV-02", loaded.get(1).getId());
    }
}
