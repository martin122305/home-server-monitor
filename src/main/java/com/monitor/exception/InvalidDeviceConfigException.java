package com.monitor.exception;

/**
 * Saját kivétel: akkor dobjuk, ha egy eszköz beállítása nem felel meg a szabályoknak
 * (rossz IP, érvénytelen port, üres név, már létező azonosító stb.).
 *
 * "Checked" kivétel (az Exception-ből származik), ezért a fordító kikényszeríti,
 * hogy aki hívja a dobó metódust, kezelje a hibát (try-catch) vagy továbbadja (throws).
 */
public class InvalidDeviceConfigException extends Exception {

    public InvalidDeviceConfigException(String message) {
        super(message);
    }

    public InvalidDeviceConfigException(String message, Throwable cause) {
        super(message, cause);
    }
}
