package com.monitor.service;

import com.monitor.model.MonitoredDevice;
import com.monitor.model.Status;

/**
 * Observer contract notified whenever a monitored device completes a health check.
 */
public interface Observer {
    void onStatusChanged(MonitoredDevice device, Status previousStatus);
}
