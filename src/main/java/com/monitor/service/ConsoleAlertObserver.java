package com.monitor.service;

import com.monitor.model.MonitoredDevice;
import com.monitor.model.Status;

/**
 * Concrete {@link Observer} that prints alerts and recovery notices to standard output.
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
            System.out.printf("[HELYREÁLLT] Eszköz újra stabil: %s (%d ms)%n",
                    device.getName(), device.getResponseTimeMs());
        }
    }
}
