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
 * Az eszközök mentése fájlba és visszatöltése. Egy sor = egy eszköz, pontosvesszővel elválasztva:
 *
 *   PING;GW-01;OpenWrt Main Router;192.168.1.1
 *   HTTP;SRV-01;Jellyfin Media Server;192.168.1.50;8096;/health
 *
 * Csak a beállításokat mentjük (típus, azonosító, név, cím), az aktuális állapotot nem.
 * A fájlt UTF-8-ban írjuk, hogy az ékezetes nevek is megmaradjanak.
 */
public class DeviceRepository {

    private final Path filePath;

    public DeviceRepository(String filePath) {
        this(Path.of(Objects.requireNonNull(filePath, "A fájl útvonala nem lehet null")));
    }

    public DeviceRepository(Path filePath) {
        this.filePath = Objects.requireNonNull(filePath, "A fájl útvonala nem lehet null");
    }

    public Path getFilePath() {
        return filePath;
    }

    /** Kiírja az összes eszközt a fájlba (a régi tartalmat felülírja). */
    public void saveDevices(List<MonitoredDevice> devices) throws IOException {
        Objects.requireNonNull(devices, "Az eszközlista nem lehet null");

        // Ha a mappa még nem létezik, létrehozzuk.
        Path parent = filePath.getParent();
        if (parent != null && !Files.exists(parent)) {
            Files.createDirectories(parent);
        }

        // try-with-resources: a zárójelben megnyitott író a blokk végén AUTOMATIKUSAN bezáródik,
        // akkor is, ha hiba történt. Nem kell kézzel close()-olni.
        try (BufferedWriter writer = Files.newBufferedWriter(filePath, StandardCharsets.UTF_8)) {
            for (MonitoredDevice device : devices) {
                String safeName = removeSemicolons(device.getName());

                // Az "instanceof" megnézi, melyik típusú az eszköz, és http néven már a HTTP-s mezőit is eléri.
                if (device instanceof HttpServiceDevice http) {
                    writer.write(String.format("HTTP;%s;%s;%s;%d;%s",
                            http.getId(), safeName, http.getIpAddress(),
                            http.getPort(), removeSemicolons(http.getEndpoint())));
                } else {
                    writer.write(String.format("PING;%s;%s;%s",
                            device.getId(), safeName, device.getIpAddress()));
                }
                writer.newLine();
            }
        }
    }

    /**
     * Beolvassa az eszközöket a fájlból. Ha a fájl nem létezik, üres listát ad.
     * A hibás sorokat kihagyja és figyelmeztet, de nem omlik össze miattuk.
     */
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

                // Üres sort és a # jellel kezdődő megjegyzést átugorjuk.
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

    // Egy sort alakít eszközzé. Hibás sornál kivételt dob (ezt a loadDevices elkapja).
    private MonitoredDevice parseLine(String line) throws InvalidDeviceConfigException {
        String[] parts = line.split(";", -1);   // a -1 miatt az üres mezőket is megtartja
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

            // A fájlt kézzel is át lehet írni, ezért betöltéskor is ellenőrzünk mindent.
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

    // Biztonsági háló: a pontosvesszőt vesszőre cseréli, hogy ne törje szét a sort.
    private static String removeSemicolons(String value) {
        return value == null ? "" : value.replace(";", ",").trim();
    }
}
