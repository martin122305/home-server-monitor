package com.monitor.service;

import com.monitor.exception.InvalidDeviceConfigException;

import java.util.regex.Pattern;

/**
 * Validates user-provided device configuration parameters against domain rules.
 */
public final class InputValidator {
    private static final Pattern HOSTNAME_PATTERN = Pattern.compile(
            "^(localhost|([a-zA-Z0-9]([a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?\\.)*[a-zA-Z]{2,63}|[a-zA-Z0-9][a-zA-Z0-9-]{0,62})$"
    );
    private static final Pattern DIGITS_AND_DOTS = Pattern.compile("^[0-9.]+$");

    private InputValidator() {
    }

    public static void validateName(String name) throws InvalidDeviceConfigException {
        if (name == null || name.isBlank()) {
            throw new InvalidDeviceConfigException("Az eszköz neve nem lehet üres!");
        }
        if (name.contains(";")) {
            throw new InvalidDeviceConfigException("Az eszköz neve nem tartalmazhat pontosvesszőt (;)!");
        }
    }

    public static void validateIpAddress(String ip) throws InvalidDeviceConfigException {
        if (ip == null || ip.isBlank()) {
            throw new InvalidDeviceConfigException("Az IP cím vagy host nem lehet üres!");
        }
        String trimmed = ip.trim();

        if (DIGITS_AND_DOTS.matcher(trimmed).matches()) {
            if (!isValidIpv4(trimmed)) {
                throw new InvalidDeviceConfigException("Érvénytelen IPv4 cím (0-255 oktettek szükségesek): " + trimmed);
            }
            return;
        }

        if (!HOSTNAME_PATTERN.matcher(trimmed).matches()) {
            throw new InvalidDeviceConfigException("Érvénytelen IP cím vagy host formátum: " + trimmed);
        }
    }

    public static void validatePort(int port) throws InvalidDeviceConfigException {
        if (port < 1 || port > 65535) {
            throw new InvalidDeviceConfigException(
                    "A port számnak 1 és 65535 között kell lennie! (Megadott: " + port + ")");
        }
    }

    public static void validateEndpoint(String endpoint) throws InvalidDeviceConfigException {
        if (endpoint != null && (endpoint.contains(";") || endpoint.contains(" "))) {
            throw new InvalidDeviceConfigException(
                    "Az endpoint nem tartalmazhat szóközt vagy pontosvesszőt: " + endpoint);
        }
    }

    private static boolean isValidIpv4(String candidate) {
        String[] octets = candidate.split("\\.", -1);
        if (octets.length != 4) {
            return false;
        }
        for (String octet : octets) {
            if (octet.isEmpty() || octet.length() > 3) {
                return false;
            }
            try {
                int value = Integer.parseInt(octet);
                if (value < 0 || value > 255) {
                    return false;
                }
            } catch (NumberFormatException e) {
                return false;
            }
        }
        return true;
    }
}
