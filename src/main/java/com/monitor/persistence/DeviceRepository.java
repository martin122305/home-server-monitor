package com.monitor.persistence;

import com.monitor.exception.InvalidDeviceConfigException;
import com.monitor.model.HttpServiceDevice;
import com.monitor.model.MonitoredDevice;
import com.monitor.model.PingDevice;
import com.monitor.service.InputValidator;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * File-based repository persisting {@link MonitoredDevice} configurations as UTF-8
 * semicolon-delimited text records using try-with-resources.
 */
public class DeviceRepository {
    private final Path filePath;

    public DeviceRepository(String filePath) {
        this(Path.of(Objects.requireNonNull(filePath, "File path cannot be null")));
    }

    public DeviceRepository(Path filePath) {
        this.filePath = Objects.requireNonNull(filePath, "File path cannot be null");
    }

    public Path getFilePath() {
        return filePath;
    }

    public void saveDevices(List<MonitoredDevice> devices) throws IOException {
        Objects.requireNonNull(devices, "Device list cannot be null");
        Path parent = filePath.getParent();
        if (parent != null && !Files.exists(parent)) {
            Files.createDirectories(parent);
        }

        try (BufferedWriter writer = Files.newBufferedWriter(filePath, StandardCharsets.UTF_8)) {
            for (MonitoredDevice device : devices) {
                String safeName = sanitizeField(device.getName());
                if (device instanceof HttpServiceDevice http) {
                    writer.write(String.format("HTTP;%s;%s;%s;%d;%s",
                            http.getId(), safeName, http.getIpAddress(),
                            http.getPort(), sanitizeField(http.getEndpoint())));
                } else {
                    writer.write(String.format("PING;%s;%s;%s",
                            device.getId(), safeName, device.getIpAddress()));
                }
                writer.newLine();
            }
        }
    }

    public List<MonitoredDevice> loadDevices() throws IOException {
        List<MonitoredDevice> loaded = new ArrayList<>();
        if (!Files.exists(filePath)) {
            return loaded;
        }

        try (BufferedReader reader = Files.newBufferedReader(filePath, StandardCharsets.UTF_8)) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                try {
                    loaded.add(parseLine(trimmed));
                } catch (InvalidDeviceConfigException | IllegalArgumentException e) {
                    System.err.printf("Figyelmeztetés: Hibás adatsor kihagyva (%d. sor): %s%n",
                            lineNumber, e.getMessage());
                }
            }
        }
        return loaded;
    }

    private MonitoredDevice parseLine(String line) throws InvalidDeviceConfigException {
        String[] parts = line.split(";", -1);
        String type = parts[0].trim().toUpperCase();

        if ("HTTP".equals(type)) {
            if (parts.length < 6) {
                throw new InvalidDeviceConfigException("Hiányos HTTP rekord: " + line);
            }
            String id = parts[1].trim();
            String name = parts[2].trim();
            String ip = parts[3].trim();
            int port;
            try {
                port = Integer.parseInt(parts[4].trim());
            } catch (NumberFormatException e) {
                throw new InvalidDeviceConfigException("Érvénytelen port szám: " + parts[4], e);
            }
            String endpoint = parts[5].trim();

            InputValidator.validateName(name);
            InputValidator.validateIpAddress(ip);
            InputValidator.validatePort(port);
            InputValidator.validateEndpoint(endpoint);
            return new HttpServiceDevice(id, name, ip, port, endpoint);
        }

        if ("PING".equals(type)) {
            if (parts.length < 4) {
                throw new InvalidDeviceConfigException("Hiányos PING rekord: " + line);
            }
            String id = parts[1].trim();
            String name = parts[2].trim();
            String ip = parts[3].trim();

            InputValidator.validateName(name);
            InputValidator.validateIpAddress(ip);
            return new PingDevice(id, name, ip);
        }

        throw new InvalidDeviceConfigException("Ismeretlen eszköztípus: " + type);
    }

    private static String sanitizeField(String value) {
        return value == null ? "" : value.replace(";", ",").trim();
    }
}
