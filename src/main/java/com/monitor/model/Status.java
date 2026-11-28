package com.monitor.model;

/**
 * Egy eszköz lehetséges állapotai.
 * Az enum azért jó, mert nem lehet elgépelni (nem "online" / "Online" / "ONLNE" szöveg, hanem fix értékek).
 */
public enum Status {
    /** Rendben működik, a válaszideje is jó. */
    ONLINE,
    /** Nem elérhető. */
    OFFLINE,
    /** Elérhető, de lassú (magas válaszidő). */
    WARNING,
    /** Még nem ellenőriztük, ezért nem tudjuk. Indításkor minden eszköz ilyen. */
    UNKNOWN
}
