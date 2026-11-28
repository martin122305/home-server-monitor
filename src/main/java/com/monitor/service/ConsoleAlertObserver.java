package com.monitor.service;

import com.monitor.model.MonitoredDevice;
import com.monitor.model.Status;

/**
 * Az Observer interfész egyik konkrét megvalósítása: a riasztásokat a konzolra írja ki.
 * Ha később fájlba naplózást akarnánk, elég írni egy másik osztályt, és a MonitoringService-hez nem kell nyúlni.
 */
public class ConsoleAlertObserver implements Observer {

    @Override
    public void onStatusChanged(MonitoredDevice device, Status previousStatus) {
        Status current = device.getStatus();

        if (current == Status.OFFLINE) {
            System.out.printf("[RIASZTÁS] Eszköz elérhetetlen! %s (%s)%n",
                    device.getName(), device.getIpAddress());

        } else if (current == Status.WARNING) {
            System.out.printf("[FIGYELMEZTETÉS] Magas válaszidő: %s (%d ms)%n",
                    device.getName(), device.getResponseTimeMs());

        } else if (current == Status.ONLINE
                && (previousStatus == Status.OFFLINE || previousStatus == Status.WARNING)) {
            // Csak akkor szólunk, ha korábban baj volt, és most rendbe jött.
            System.out.printf("[HELYREÁLLT] Eszköz újra stabil: %s (%d ms)%n",
                    device.getName(), device.getResponseTimeMs());
        }
        // Ha eddig is rendben volt, nincs mit mondani.
    }
}
