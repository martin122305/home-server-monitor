package com.monitor;

import com.monitor.exception.InvalidDeviceConfigException;
import com.monitor.model.HttpServiceDevice;
import com.monitor.model.MonitoredDevice;
import com.monitor.model.PingDevice;
import com.monitor.persistence.DeviceRepository;
import com.monitor.service.ConsoleAlertObserver;
import com.monitor.service.InputValidator;
import com.monitor.service.MonitoringService;

import java.io.IOException;
import java.util.List;
import java.util.Scanner;
import java.util.UUID;

public class App {
    private static final String DATA_FILE = "devices.txt";

    public static void main(String[] args) {
        MonitoringService service = new MonitoringService();
        service.addObserver(new ConsoleAlertObserver());
        DeviceRepository repository = new DeviceRepository(DATA_FILE);

        loadInitialData(service, repository);

        Scanner scanner = new Scanner(System.in);
        boolean running = true;

        System.out.println("=== Home Server Monitoring & Alert System ===");

        while (running) {
            printMenu();
            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1" -> listDevices(service);
                case "2" -> addDeviceFlow(scanner, service);
                case "3" -> {
                    System.out.println("\n--- Ellenőrzési ciklus futtatása ---");
                    service.runMonitoringCycle();
                    listDevices(service);
                }
                case "4" -> {
                    service.sortByResponseTime();
                    System.out.println("\nEszközök válaszidő szerint rendezve:");
                    listDevices(service);
                }
                case "5" -> {
                    saveAndExit(service, repository);
                    running = false;
                }
                default -> System.out.println("Érvénytelen választás, próbáld újra (1-5)!");
            }
        }
        scanner.close();
    }

    private static void printMenu() {
        System.out.println("\nVálassz műveletet:");
        System.out.println("1. Eszközök listázása");
        System.out.println("2. Új eszköz hozzáadása");
        System.out.println("3. Állapotellenőrzés futtatása (Ping/HTTP)");
        System.out.println("4. Rendezés válaszidő szerint");
        System.out.println("5. Mentés és kilépés");
        System.out.print("> ");
    }

    private static void listDevices(MonitoringService service) {
        List<MonitoredDevice> devices = service.getDevices();
        if (devices.isEmpty()) {
            System.out.println("Nincs rögzített eszköz.");
            return;
        }
        System.out.println();
        for (MonitoredDevice d : devices) {
            System.out.println("  " + d);
        }
    }

    private static void addDeviceFlow(Scanner scanner, MonitoringService service) {
        try {
            System.out.print("Típus (1 = Ping eszköz, 2 = HTTP szolgáltatás): ");
            String type = scanner.nextLine().trim();

            System.out.print("Eszköz neve (pl. Proxmox-Node1): ");
            String name = scanner.nextLine().trim();
            if (name.isBlank()) {
                throw new InvalidDeviceConfigException("A név nem lehet üres!");
            }

            System.out.print("IP cím vagy host (pl. 192.168.1.10): ");
            String ip = scanner.nextLine().trim();
            InputValidator.validateIpAddress(ip);

            String id = UUID.randomUUID().toString().substring(0, 6).toUpperCase();

            if ("1".equals(type)) {
                service.addDevice(new PingDevice(id, name, ip));
                System.out.println("Ping eszköz sikeresen hozzáadva!");
            } else if ("2".equals(type)) {
                System.out.print("Port (pl. 80 vagy 8096): ");
                int port = Integer.parseInt(scanner.nextLine().trim());
                InputValidator.validatePort(port);

                System.out.print("Endpoint útvonal (pl. /health vagy /): ");
                String endpoint = scanner.nextLine().trim();
                if (endpoint.isBlank()) endpoint = "/";

                service.addDevice(new HttpServiceDevice(id, name, ip, port, endpoint));
                System.out.println("HTTP szolgáltatás sikeresen hozzáadva!");
            } else {
                System.out.println("Ismeretlen típus!");
            }
        } catch (NumberFormatException e) {
            System.out.println("Hiba: A portnak számnak kell lennie!");
        } catch (InvalidDeviceConfigException e) {
            System.out.println("Konfigurációs hiba: " + e.getMessage());
        }
    }

    private static void loadInitialData(MonitoringService service, DeviceRepository repository) {
        try {
            List<MonitoredDevice> loaded = repository.loadDevices();
            if (loaded.isEmpty()) {
                service.addDevice(new PingDevice("GW-01", "OpenWrt Main Router", "192.168.1.1"));
                service.addDevice(new HttpServiceDevice("SRV-01", "Jellyfin Media Server", "192.168.1.50", 8096, "/health"));
            } else {
                for (MonitoredDevice d : loaded) {
                    service.addDevice(d);
                }
            }
        } catch (IOException e) {
            System.out.println("Figyelmeztetés: Nem sikerült betölteni a mentett adatokat: " + e.getMessage());
        }
    }

    private static void saveAndExit(MonitoringService service, DeviceRepository repository) {
        try {
            repository.saveDevices(service.getDevices());
            System.out.println("Adatok elmentve (" + DATA_FILE + "). Kilépés...");
        } catch (IOException e) {
            System.out.println("Hiba a mentés során: " + e.getMessage());
        }
    }
}