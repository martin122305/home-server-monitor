# Kód-magyarázat – hogyan működik a program?

Ez a dokumentum nem a tanárnak szól, hanem neked. Úgy van megírva, hogy ha végigolvasod, el tudd magyarázni a programot a védésen, vagy ha valaki rákérdez egy részre.

---

## 1. Mit csinál a program, két mondatban?

Egy listát vezet az otthoni szervereidről és hálózati eszközeidről (router, NAS, médiaszerver). Egy menüpontra leellenőrzi őket, és ha valamelyik elérhetetlen vagy lassú, kiírja a riasztást. A lista kilépéskor elmentődik egy fájlba, és legközelebb onnan töltődik vissza.

> **Fontos, légy vele tisztában:** a mérés **szimulált**. A válaszidőt véletlenszám adja, nem pingel valódi gépet. Ezt a README is nyíltan leírja. Ha kérdezik: azért szimulált, hogy a program bármilyen gépen azonnal kipróbálható legyen, valódi szerver nélkül.

---

## 2. Az alkatrészek (osztályok), egy-egy mondatban

Gondolj rá úgy, mint egy kis cégre, ahol mindenkinek más a dolga:

| Osztály | A "cégen belüli" szerepe |
|---|---|
| `MonitoredDevice` | **Az űrlap-sablon.** Megmondja, mi van minden eszközben: azonosító, név, IP, állapot, válaszidő. Önmagában nem létezhet belőle eszköz. |
| `PingDevice` | Egy konkrét eszköz: **hálózati gép** (pl. router). Az ellenőrzése a ping szimulációja. |
| `HttpServiceDevice` | Egy konkrét eszköz: **weboldal / webes szolgáltatás**. Van még portja és útvonala is. |
| `Status` | A négy lehetséges állapot: `ONLINE`, `OFFLINE`, `WARNING`, `UNKNOWN`. |
| `MonitoringService` | **A főnök.** Tartja a listát, futtatja az ellenőrzést, rendez, szűr, keres. |
| `Observer` + `ConsoleAlertObserver` | **A riasztó.** Ha az ellenőrzés után valami baj van, ő írja ki a figyelmeztetést. |
| `InputValidator` | **A kapuőr.** Megnézi, hogy amit a felhasználó beírt, értelmes-e (jó IP, jó port, nem üres név). |
| `InvalidDeviceConfigException` | A saját hibatípusunk, amit a kapuőr dob, ha valami nem jó. |
| `DeviceRepository` | **Az irattár.** Fájlba ment és fájlból tölt vissza. |
| `ConsoleMenu` | **A recepció.** Kiírja a menüt, beolvassa, mit kérsz, és továbbadja a megfelelő embernek. |
| `App` | A bejárat: összerakja az alkatrészeket, és elindítja a menüt. |

---

## 3. Mi történik, ha elindítod? (lépésről lépésre)

1. `App.main` létrehozza a `MonitoringService`-t, felíratja rá a `ConsoleAlertObserver`-t, és létrehozza a `DeviceRepository`-t.
2. A `ConsoleMenu.start()` beolvassa a `devices.txt`-t. Ha nincs ilyen fájl (első indítás), két minta eszközt tesz be: egy routert és egy Jellyfin szervert.
3. Kiírja a menüt, és vár a számodra.
4. A **4-es menüpont** (ellenőrzés) a lényeg: a `MonitoringService.runMonitoringCycle()` végigmegy minden eszközön, és mindegyikre meghívja a `checkHealth()`-et. Ezután szól az Observernek, aki kiírja, ha baj van.
5. A **7-es pontnál** a `DeviceRepository` kiírja az eszközöket a fájlba, és a program kilép.

---

## 4. A "nagy fogalmak": hol látszik a kódban?

A beadandó ezeket kérte. Ide írtam, hol találod meg őket, és mi a lényegük egyszerűen.

### Egységbezárás (encapsulation)
**Mit jelent:** az adatokat "bezárjuk" az osztályba, és kívülről csak szabályozottan lehet hozzájuk férni.
**Hol:** `MonitoredDevice`. Minden mező `private`, és a konstruktor ellenőrzi, hogy ne lehessen üres nevű eszközt létrehozni.

### Absztrakció (abstraction)
**Mit jelent:** megmondjuk, *mit* kell tudni, de nem azt, *hogyan*.
**Hol:** `MonitoredDevice.checkHealth()` (nincs kidolgozva, `abstract`) és az `Observer` interfész.

### Öröklődés (inheritance)
**Mit jelent:** egy osztály átveszi egy másik tulajdonságait, és hozzátesz sajátot.
**Hol:** `PingDevice` és `HttpServiceDevice` a `MonitoredDevice` leszármazottai (`extends`). A `HttpServiceDevice` még kap portot és útvonalat.

### Polimorfizmus
**Mit jelent:** ugyanazt a metódust hívjuk, de a típustól függően mást csinál.
**Hol:** `MonitoringService.runMonitoringCycle()`. A lista `MonitoredDevice`-okat tartalmaz, a `device.checkHealth()` hívásnál pedig futás közben dől el, hogy a Ping vagy a Http verzió fut le.

### Gyűjtemények és generikusok
**Mit jelent:** a `List<MonitoredDevice>` egy lista, amiben csak `MonitoredDevice` lehet (ez a `<...>` rész, a generikus).
**Hol:** `MonitoringService`: `devices` és `observers`.

### Rendezés (Comparable, Comparator, lambda)
**Mit jelent:** a program tudja, hogy két eszköz közül melyik "előbbre való".
**Hol:**
- `MonitoredDevice.compareTo`: válaszidő szerint (gyorsabb elöl, az elérhetetlenek a végén). Ez a `Comparable`.
- `MonitoringService.sortByName`: név szerint, `Comparator` és lambda (`device -> device.getName()...`) segítségével.

> **Lambda röviden:** egy rövid, névtelen függvény. A `device -> device.getId()` azt jelenti: "ha kapsz egy eszközt, add vissza az azonosítóját".

### Kivételkezelés
**Mit jelent:** ha hiba történik, nem omlik össze a program, hanem kezeljük.
**Hol:**
- `InvalidDeviceConfigException` a saját hibatípusunk.
- `InputValidator` dobja, `ConsoleMenu.addDeviceFlow` pedig a `try-catch`-ben elkapja, és kiírja az okot.

### Fájlkezelés és try-with-resources
**Mit jelent:** a fájlt megnyitjuk, használjuk, és biztosan bezárjuk, akkor is, ha hiba van.
**Hol:** `DeviceRepository.saveDevices` és `loadDevices`. A `try ( ... )` zárójelében megnyitott dolog a blokk végén automatikusan bezáródik.

### Tervezési minta: Observer (megfigyelő)
**Mit jelent:** van egy "főszereplő" (`MonitoringService`), és vannak "figyelők" (`Observer`), akik értesítést kapnak, ha történik valami. A főszereplő nem tudja, mit csinálnak a figyelők.
**Miért jó:** ha később fájlba naplózást akarsz, csak egy új figyelőt írsz, a `MonitoringService`-hez nem kell nyúlni.
**Hol:** `MonitoringService.addObserver` (feliratkozás) és `notifyObservers` (értesítés), `ConsoleAlertObserver` (konkrét figyelő).

---

## 5. Várható kérdések a védésen, és a válaszok

**Miért absztrakt a `MonitoredDevice`?**
Mert nincs olyan, hogy "általános eszköz". Mindig valamilyen konkrét típus kell, ping vagy webes. Az absztrakt osztály csak a közös részt tartja, a `checkHealth()`-et mindkét utód a saját módján írja meg.

**Miért Observer és nem simán `System.out.println` a service-ben?**
Mert akkor a logika és a kiírás összeragadna. Így a `MonitoringService` nem tudja, hova megy a riasztás, és külön tesztelhető. Új riasztási módot (pl. fájlba írás) a meglévő kód módosítása nélkül lehet hozzáadni.

**Miért szimulált a mérés?**
Hogy bármilyen gépen azonnal működjön, valódi szerver és internet nélkül, és hogy a tesztek mindig ugyanazt az eredményt adják. A `Random` kívülről megadható, ezért a tesztek előre kiszámítható értéket adnak. Valódi mérés egy későbbi bővítés lehet.

**Mit csinál a program, ha sérült a mentőfájl?**
A hibás sorokat kihagyja, kiír egy figyelmeztetést, és a többit betölti. Nem omlik össze (ezt a `DeviceRepositoryTest` is ellenőrzi).

**Miért nincs mentve az eszköz állapota?**
Mert az állapot pillanatnyi adat, ami az ellenőrzéstől függ. A fájlba csak a beállítások kerülnek. Indításkor minden eszköz `UNKNOWN`, amíg le nem ellenőrzöd.

**Mi az a `Comparable`?**
Egy interfész, amit ha megvalósít egy osztály, a `Collections.sort` tudja rendezni a példányait. A `compareTo` mondja meg, melyik "kisebb".

**Hogyan teszteled a programot?**
JUnit 5 tesztekkel (`mvn test`). 44 teszt ellenőrzi a modellt, a validálást, a service-t, a fájlkezelést és a menüt is.

---

## 6. Hogyan próbáld ki te magad?

```bash
mvn test                 # lefuttatja a 44 tesztet
mvn exec:java            # elindítja a programot
```

Próbáld ki ezeket, hogy lásd, mi történik:
1. Indítsd el, és válaszd a **1**-est (listázás). Két minta eszközt látsz.
2. Válaszd a **4**-est többször. Látod, hogy az állapotok véletlenszerűen változnak, és a riasztások kiíródnak.
3. A **2**-esnél adj meg szándékosan hibás IP-t (pl. `999.1.1.1`). A program kiírja, miért rossz, és nem áll le.
4. Lépj ki a **7**-essel, és nézd meg a `devices.txt` fájlt. Indítsd újra, az eszközök visszajönnek.

---

## 7. Ha valamit módosítani akarsz

- **Új eszköztípus** (pl. `TcpPortDevice`): csinálj egy új osztályt, ami a `MonitoredDevice`-ból származik, és írd meg a `checkHealth()`-et. A többi kód változtatás nélkül működik vele, ez a polimorfizmus haszna.
- **Más riasztási mód:** írj egy új osztályt, ami az `Observer`-t valósítja meg, és az `App.java`-ban add hozzá a `service.addObserver(...)` sorral.
- **Más figyelmeztetési határ:** a `PingDevice.WARNING_LATENCY_MS` és a `HttpServiceDevice.WARNING_LATENCY_MS` értéke.
