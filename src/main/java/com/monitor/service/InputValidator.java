package com.monitor.service;

import com.monitor.exception.InvalidDeviceConfigException;

/**
 * Ellenőrzi a felhasználó által megadott adatokat. Ha valami nem jó, saját kivételt dob,
 * érthető magyar hibaüzenettel.
 *
 * Csak statikus metódusai vannak, ezért nem kell példányosítani (a konstruktor ezért private).
 */
public final class InputValidator {

    private InputValidator() {
    }

    public static void validateName(String name) throws InvalidDeviceConfigException {
        if (name == null || name.isBlank()) {
            throw new InvalidDeviceConfigException("Az eszköz neve nem lehet üres!");
        }
        // A mentett fájlban a pontosvessző az elválasztó, ezért a névben nem szerepelhet.
        if (name.contains(";")) {
            throw new InvalidDeviceConfigException("Az eszköz neve nem tartalmazhat pontosvesszőt (;)!");
        }
    }

    /**
     * Elfogad IPv4 címet (pl. 192.168.1.10) és gépnevet (pl. localhost, nas.local) is.
     */
    public static void validateIpAddress(String ip) throws InvalidDeviceConfigException {
        if (ip == null || ip.isBlank()) {
            throw new InvalidDeviceConfigException("Az IP cím vagy host nem lehet üres!");
        }
        String text = ip.trim();

        // Ha csak számokból és pontokból áll, akkor IP címnek kell lennie (4 db 0-255 szám).
        if (text.matches("[0-9.]+")) {
            if (!isValidIpv4(text)) {
                throw new InvalidDeviceConfigException(
                        "Érvénytelen IPv4 cím (négy, 0 és 255 közötti számot várunk): " + text);
            }
            return;
        }

        // Különben gépnév: betűk, számok, kötőjel és pont; betűvel/számmal kezdődik és végződik.
        boolean looksLikeHostname = text.matches("[a-zA-Z0-9]([a-zA-Z0-9.-]*[a-zA-Z0-9])?");
        if (!looksLikeHostname || text.contains("..")) {
            throw new InvalidDeviceConfigException("Érvénytelen IP cím vagy host formátum: " + text);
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

    // Négy pontokkal elválasztott rész kell, mindegyik 0 és 255 közötti egész szám.
    private static boolean isValidIpv4(String candidate) {
        String[] parts = candidate.split("\\.", -1);
        if (parts.length != 4) {
            return false;
        }
        for (String part : parts) {
            if (part.isEmpty() || part.length() > 3) {
                return false;
            }
            int number = Integer.parseInt(part);   // biztonságos: csak számjegyek lehetnek benne
            if (number > 255) {
                return false;
            }
        }
        return true;
    }
}
