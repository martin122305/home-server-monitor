package com.monitor.ui;

import com.monitor.exception.InvalidDeviceConfigException;
import com.monitor.model.HttpServiceDevice;
import com.monitor.model.MonitoredDevice;
import com.monitor.model.PingDevice;
import com.monitor.model.Status;
import com.monitor.persistence.DeviceRepository;
import com.monitor.service.InputValidator;
import com.monitor.service.MonitoringService;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.Scanner;
import java.util.UUID;

/**
 * A konzolos felület: kiírja a menüt, beolvassa, mit kér a felhasználó, és továbbadja a munkát
 * a MonitoringService-nek (logika) és a DeviceRepository-nak (fájl). Itt nincs üzleti szabály, csak
 * kérdezés és kiírás.
 *
 * A bemenet (in) és a kimenet (out) kívülről megadható. Normál futásnál ez a billentyűzet és a képernyő,
 * a tesztekben viszont "kamu" bemenetet adunk neki, így a menü is automatikusan tesztelhető.
 */
public class ConsoleMenu {

    private final MonitoringService service;
    private final DeviceRepository repository;
    private final InputStream in;
    private final PrintStream out;

    public ConsoleMenu(MonitoringService service, DeviceRepository repository) {
        this(service, repository, System.in, System.out);
    }

    public ConsoleMenu(MonitoringService service, DeviceRepository repository, InputStream in, PrintStream out) {
        this.service = Objects.requireNonNull(service, "A MonitoringService nem lehet null");
        this.repository = Objects.requireNonNull(repository, "A DeviceRepository nem lehet null");
        this.in = Objects.requireNonNull(in, "A bemenet nem lehet null");
        this.out = Objects.requireNonNull(out, "A kimenet nem lehet null");
    }

    /** A fő ciklus: addig kérdezi a menüt, amíg a felhasználó ki nem lép. */
    public void start() {
        loadInitialData();

        // try-with-resources: a Scanner a végén magától bezárul.
        try (Scanner scanner = new Scanner(in, StandardCharsets.UTF_8)) {
            out.println("=== Home Server Monitoring & Alert System ===");
            boolean running = true;

            while (running) {
                printMenu();

                // Ha nincs több bemenet (pl. Ctrl+Z vagy lezárt stream), mentünk és kilépünk, nem omlunk össze.
                if (!scanner.hasNextLine()) {
                    out.println("\nBemenet lezárult, adatok mentése és kilépés...");
                    saveData();
                    break;
                }
                String choice = scanner.nextLine().trim();

                switch (choice) {
                    case "1" -> printDeviceList(service.getDevices(), "Rögzített eszközök:");
                    case "2" -> addDeviceFlow(scanner);
                    case "3" -> removeDeviceFlow(scanner);
                    case "4" -> runHealthCheckFlow();
                    case "5" -> sortFlow(scanner);
                    case "6" -> filterOrSearchFlow(scanner);
                    case "7" -> {
                        saveData();
                        running = false;
                    }
                    default -> out.println("Érvénytelen választás, próbáld újra (1-7)!");
                }
            }
        }
    }

    private void printMenu() {
        out.println("\nVálassz műveletet:");
        out.println("1. Eszközök listázása");
        out.println("2. Új eszköz hozzáadása");
        out.println("3. Eszköz törlése azonosító alapján");
        out.println("4. Állapotellenőrzés futtatása (Ping/HTTP)");
        out.println("5. Rendezés (válaszidő / név szerint)");
        out.println("6. Szűrés állapot szerint / keresés");
        out.println("7. Mentés és kilépés");
        out.print("> ");
    }

    private void printDeviceList(List<MonitoredDevice> devices, String header) {
        if (devices.isEmpty()) {
            out.println("Nincs megjeleníthető eszköz.");
            return;
        }
        out.println("\n" + header);
        for (MonitoredDevice device : devices) {
            out.println("  " + device);   // a toString() adja a sort
        }
    }

    // ---- 2. menüpont: új eszköz felvétele ----
    private void addDeviceFlow(Scanner scanner) {
        try {
            out.print("Típus (1 = Ping eszköz, 2 = HTTP szolgáltatás): ");
            if (!scanner.hasNextLine()) return;
            String type = scanner.nextLine().trim();
            if (!"1".equals(type) && !"2".equals(type)) {
                out.println("Ismeretlen típus! Válassz 1-et vagy 2-t.");
                return;
            }

            out.print("Eszköz neve (pl. Proxmox-Node1): ");
            if (!scanner.hasNextLine()) return;
            String name = scanner.nextLine().trim();
            InputValidator.validateName(name);

            out.print("IP cím vagy host (pl. 192.168.1.10): ");
            if (!scanner.hasNextLine()) return;
            String ip = scanner.nextLine().trim();
            InputValidator.validateIpAddress(ip);

            String id = generateUniqueId();

            if ("1".equals(type)) {
                service.addDevice(new PingDevice(id, name, ip));
                out.println("Ping eszköz sikeresen hozzáadva! Azonosító: " + id);
            } else {
                out.print("Port (1-65535, pl. 80 vagy 8096): ");
                if (!scanner.hasNextLine()) return;
                int port = Integer.parseInt(scanner.nextLine().trim());   // nem szám esetén NumberFormatException
                InputValidator.validatePort(port);

                out.print("Endpoint útvonal (pl. /health, üresen = /): ");
                if (!scanner.hasNextLine()) return;
                String endpoint = scanner.nextLine().trim();
                if (endpoint.isBlank()) {
                    endpoint = "/";
                }
                InputValidator.validateEndpoint(endpoint);

                service.addDevice(new HttpServiceDevice(id, name, ip, port, endpoint));
                out.println("HTTP szolgáltatás sikeresen hozzáadva! Azonosító: " + id);
            }
        } catch (NumberFormatException e) {
            out.println("Hiba: A portnak egész számnak kell lennie!");
        } catch (InvalidDeviceConfigException | IllegalArgumentException e) {
            // Bármelyik ellenőrzés elbukott: kiírjuk az érthető okot, a program megy tovább.
            out.println("Konfigurációs hiba: " + e.getMessage());
        }
    }

    // ---- 3. menüpont: törlés ----
    private void removeDeviceFlow(Scanner scanner) {
        if (service.getDevices().isEmpty()) {
            out.println("Nincs törölhető eszköz.");
            return;
        }
        printDeviceList(service.getDevices(), "Jelenlegi eszközök:");
        out.print("Add meg a törlendő eszköz azonosítóját (pl. GW-01): ");
        if (!scanner.hasNextLine()) return;
        String id = scanner.nextLine().trim();
        if (service.removeDeviceById(id)) {
            out.println("Eszköz sikeresen eltávolítva: " + id);
        } else {
            out.println("Nem található eszköz ezzel az azonosítóval: " + id);
        }
    }

    // ---- 4. menüpont: ellenőrzés ----
    private void runHealthCheckFlow() {
        if (service.getDevices().isEmpty()) {
            out.println("Nincs rögzített eszköz az ellenőrzéshez.");
            return;
        }
        out.println("\n--- Ellenőrzési ciklus futtatása ---");
        service.runMonitoringCycle();   // a riasztások itt íródnak ki (Observer)
        printDeviceList(service.getDevices(), "Aktuális állapotok:");
    }

    // ---- 5. menüpont: rendezés ----
    private void sortFlow(Scanner scanner) {
        out.print("Rendezés alapja (1 = Válaszidő növekvő, 2 = Név ABC): ");
        if (!scanner.hasNextLine()) return;
        String mode = scanner.nextLine().trim();
        if ("2".equals(mode)) {
            service.sortByName();
            printDeviceList(service.getDevices(), "Eszközök név szerint rendezve:");
        } else {
            service.sortByResponseTime();
            printDeviceList(service.getDevices(), "Eszközök válaszidő szerint rendezve:");
        }
    }

    // ---- 6. menüpont: szűrés / keresés ----
    private void filterOrSearchFlow(Scanner scanner) {
        out.print("Mód (1 = Szűrés állapot szerint, 2 = Keresés név/IP/ID alapján): ");
        if (!scanner.hasNextLine()) return;
        String mode = scanner.nextLine().trim();

        if ("1".equals(mode)) {
            out.print("Állapot (ONLINE / WARNING / OFFLINE / UNKNOWN): ");
            if (!scanner.hasNextLine()) return;
            String rawStatus = scanner.nextLine().trim().toUpperCase();
            try {
                Status status = Status.valueOf(rawStatus);   // szövegből enum; rossz szövegre hibát dob
                List<MonitoredDevice> filtered = service.filterByStatus(status);
                printDeviceList(filtered, "Szűrt eszközök (" + status + "):");
            } catch (IllegalArgumentException e) {
                out.println("Ismeretlen állapot: " + rawStatus);
            }
        } else if ("2".equals(mode)) {
            out.print("Keresőkifejezés: ");
            if (!scanner.hasNextLine()) return;
            String query = scanner.nextLine().trim();
            List<MonitoredDevice> matches = service.searchByQuery(query);
            printDeviceList(matches, "Találatok (\"" + query + "\"):");
        } else {
            out.println("Érvénytelen mód!");
        }
    }

    // Rövid, véletlen 6 karakteres azonosító (pl. 8A4F1C). Addig generál újat, amíg nem ütközik meglévővel.
    private String generateUniqueId() {
        String candidate;
        do {
            candidate = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        } while (service.findById(candidate).isPresent());
        return candidate;
    }

    // ---- indításkor betöltés, kilépéskor mentés ----
    private void loadInitialData() {
        try {
            List<MonitoredDevice> loaded = repository.loadDevices();
            if (loaded.isEmpty()) {
                seedDefaultDevices();   // első indításnál két minta eszközzel indulunk
            } else {
                for (MonitoredDevice device : loaded) {
                    try {
                        service.addDevice(device);
                    } catch (InvalidDeviceConfigException e) {
                        out.println("Figyelmeztetés: Duplikált eszköz kihagyva: " + e.getMessage());
                    }
                }
            }
        } catch (IOException e) {
            out.println("Figyelmeztetés: Nem sikerült betölteni a mentett adatokat: " + e.getMessage());
            seedDefaultDevices();
        }
    }

    private void seedDefaultDevices() {
        try {
            service.addDevice(new PingDevice("GW-01", "OpenWrt Main Router", "192.168.1.1"));
            service.addDevice(new HttpServiceDevice("SRV-01", "Jellyfin Media Server", "192.168.1.50", 8096, "/health"));
        } catch (InvalidDeviceConfigException ignored) {
            // Két különböző, fix azonosító, ezért ez itt nem fordulhat elő.
        }
    }

    private void saveData() {
        try {
            repository.saveDevices(service.getDevices());
            out.println("Adatok elmentve (" + repository.getFilePath() + "). Kilépés...");
        } catch (IOException e) {
            out.println("Hiba a mentés során: " + e.getMessage());
        }
    }
}
