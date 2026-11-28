package com.monitor;

import com.monitor.persistence.DeviceRepository;
import com.monitor.service.ConsoleAlertObserver;
import com.monitor.service.MonitoringService;
import com.monitor.ui.ConsoleMenu;

/**
 * Application entry point wiring persistence, domain service, alert observer,
 * and the interactive console interface.
 */
public class App {
    private static final String DEFAULT_DATA_FILE = "devices.txt";

    public static void main(String[] args) {
        String dataFile = (args != null && args.length > 0 && !args[0].isBlank())
                ? args[0]
                : DEFAULT_DATA_FILE;

        MonitoringService service = new MonitoringService();
        service.addObserver(new ConsoleAlertObserver());
        DeviceRepository repository = new DeviceRepository(dataFile);

        ConsoleMenu menu = new ConsoleMenu(service, repository);
        menu.start();
    }
}
