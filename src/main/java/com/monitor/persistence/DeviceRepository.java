package com.monitor.persistence;

import com.monitor.model.HttpServiceDevice;
import com.monitor.model.MonitoredDevice;
import com.monitor.model.PingDevice;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class DeviceRepository {
    private final String filePath;

    public DeviceRepository(String filePath) {
        this.filePath = filePath;
    }

    public void saveDevices(List<MonitoredDevice> devices) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filePath))) {
            for (MonitoredDevice device : devices) {
                if (device instanceof HttpServiceDevice http) {
                    writer.write(String.format("HTTP;%s;%s;%s;%d;%s",
                            http.getId(), http.getName(), http.getIpAddress(),
                            http.getPort(), http.getEndpoint()));
                } else {
                    writer.write(String.format("PING;%s;%s;%s",
                            device.getId(), device.getName(), device.getIpAddress()));
                }
                writer.newLine();
            }
        }
    }

    public List<MonitoredDevice> loadDevices() throws IOException {
        List<MonitoredDevice> loaded = new ArrayList<>();
        Path path = Path.of(filePath);
        if (!Files.exists(path)) {
            return loaded;
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] parts = line.split(";");
                String type = parts[0];
                if ("HTTP".equals(type) && parts.length >= 6) {
                    loaded.add(new HttpServiceDevice(
                            parts[1], parts[2], parts[3],
                            Integer.parseInt(parts[4]), parts[5]
                    ));
                } else if ("PING".equals(type) && parts.length >= 4) {
                    loaded.add(new PingDevice(parts[1], parts[2], parts[3]));
                }
            }
        }
        return loaded;
    }
}