package com.monitor.service;

import com.monitor.exception.InvalidDeviceConfigException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class InputValidatorTest {

    @ParameterizedTest
    @ValueSource(strings = {"192.168.1.1", "10.0.0.254", "0.0.0.0", "255.255.255.255", "localhost", "nas.local", "proxmox-node1"})
    void validateIpAddress_acceptsValidIpv4AndHostnames(String validHost) {
        assertDoesNotThrow(() -> InputValidator.validateIpAddress(validHost));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "999.999.999.999", "192.168.1.256", "192.168.1", "192.168.1.1.1", "bad host", "host;drop", "-invalid"})
    void validateIpAddress_rejectsMalformedAddresses(String invalidHost) {
        assertThrows(InvalidDeviceConfigException.class, () -> InputValidator.validateIpAddress(invalidHost));
    }

    @Test
    void validateIpAddress_rejectsNull() {
        assertThrows(InvalidDeviceConfigException.class, () -> InputValidator.validateIpAddress(null));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 22, 80, 443, 8096, 65535})
    void validatePort_acceptsValidRange(int port) {
        assertDoesNotThrow(() -> InputValidator.validatePort(port));
    }

    @ParameterizedTest
    @ValueSource(ints = {-100, -1, 0, 65536, 100000})
    void validatePort_rejectsOutOfRangePorts(int port) {
        assertThrows(InvalidDeviceConfigException.class, () -> InputValidator.validatePort(port));
    }

    @Test
    void validateName_rejectsBlankOrSemicolon() {
        assertDoesNotThrow(() -> InputValidator.validateName("Proxmox Backup Server"));
        assertThrows(InvalidDeviceConfigException.class, () -> InputValidator.validateName(""));
        assertThrows(InvalidDeviceConfigException.class, () -> InputValidator.validateName("   "));
        assertThrows(InvalidDeviceConfigException.class, () -> InputValidator.validateName("Bad;Name"));
    }

    @Test
    void validateEndpoint_rejectsSpacesOrSemicolons() {
        assertDoesNotThrow(() -> InputValidator.validateEndpoint("/api/v1/health"));
        assertThrows(InvalidDeviceConfigException.class, () -> InputValidator.validateEndpoint("/bad;path"));
        assertThrows(InvalidDeviceConfigException.class, () -> InputValidator.validateEndpoint("/bad path"));
    }
}
