package com.monitor;

import com.monitor.persistence.DeviceRepository;
import com.monitor.service.ConsoleAlertObserver;
import com.monitor.service.MonitoringService;
import com.monitor.ui.ConsoleMenu;

/**
 * A program belépési pontja. Itt csak összerakjuk az alkatrészeket, a tényleges munkát más osztályok végzik:
 *
 *   MonitoringService   - az üzleti logika (eszközök, ellenőrzés, rendezés)
 *   ConsoleAlertObserver - a riasztások kiírása
 *   DeviceRepository     - mentés/betöltés fájlba
 *   ConsoleMenu          - a felhasználói menü
 */
public class App {

    // Alapértelmezett mentőfájl. Programindításkor másik útvonal is megadható első paraméterként.
    private static final String DEFAULT_DATA_FILE = "devices.txt";

    public static void main(String[] args) {
        String dataFile = (args != null && args.length > 0 && !args[0].isBlank())
                ? args[0]
                : DEFAULT_DATA_FILE;

        MonitoringService service = new MonitoringService();
        service.addObserver(new ConsoleAlertObserver());   // feliratkoztatjuk a riasztót
        DeviceRepository repository = new DeviceRepository(dataFile);

        ConsoleMenu menu = new ConsoleMenu(service, repository);
        menu.start();
    }
}
