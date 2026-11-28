package com.monitor.service;

import com.monitor.model.MonitoredDevice;
import com.monitor.model.Status;

/**
 * Az Observer (megfigyelő) tervezési minta "füle": aki ezt megvalósítja, értesítést kap,
 * valahányszor egy eszközt leellenőriztünk.
 *
 * Az interfész csak azt mondja meg, MI történjen (onStatusChanged), azt nem, HOGYAN.
 * Így a MonitoringService nem tudja és nem is kell tudnia, hogy a riasztás a konzolra,
 * fájlba vagy e-mailbe megy.
 */
public interface Observer {

    /**
     * @param device         az ellenőrzött eszköz (már az új állapottal)
     * @param previousStatus az állapot az ellenőrzés ELŐTT, ebből látszik, hogy mi változott
     */
    void onStatusChanged(MonitoredDevice device, Status previousStatus);
}
