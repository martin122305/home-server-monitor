package com.monitor.ui;

import com.monitor.persistence.DeviceRepository;
import com.monitor.service.MonitoringService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConsoleMenuTest {

    @TempDir
    Path tempDir;

    @Test
    void start_handlesAddDeleteSaveAndGracefulEof() throws IOException {
        Path dataFile = tempDir.resolve("menu_devices.txt");
        MonitoringService service = new MonitoringService();
        DeviceRepository repository = new DeviceRepository(dataFile);

        String scriptedInput = String.join("\n",
                "2",
                "2",
                "Grafana Dashboard",
                "192.168.1.70",
                "3000",
                "/api/health",
                "3",
                "GW-01",
                "7"
        ) + "\n";

        ByteArrayOutputStream outputBuffer = new ByteArrayOutputStream();
        ConsoleMenu menu = new ConsoleMenu(
                service,
                repository,
                new ByteArrayInputStream(scriptedInput.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(outputBuffer, true, StandardCharsets.UTF_8)
        );

        menu.start();

        String output = outputBuffer.toString(StandardCharsets.UTF_8);
        assertTrue(output.contains("HTTP szolgáltatás sikeresen hozzáadva!"));
        assertTrue(output.contains("Eszköz sikeresen eltávolítva: GW-01"));
        assertEquals(2, repository.loadDevices().size());
    }

    @Test
    void start_savesGracefullyWhenInputStreamEndsWithoutExitOption() throws IOException {
        Path dataFile = tempDir.resolve("eof_devices.txt");
        MonitoringService service = new MonitoringService();
        DeviceRepository repository = new DeviceRepository(dataFile);

        ByteArrayOutputStream outputBuffer = new ByteArrayOutputStream();
        ConsoleMenu menu = new ConsoleMenu(
                service,
                repository,
                new ByteArrayInputStream("1\n".getBytes(StandardCharsets.UTF_8)),
                new PrintStream(outputBuffer, true, StandardCharsets.UTF_8)
        );

        menu.start();

        assertEquals(2, repository.loadDevices().size());
    }
}
