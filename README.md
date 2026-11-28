# Home Server Monitoring & Alert System

Egy konzolos Java-program otthoni szerverek és hálózati szolgáltatások nyilvántartására és állapotellenőrzésére. Felveszed a routeredet, a NAS-odat vagy a médiaszerveredet, egy menüpontra leellenőrzi őket, és szól, ha valamelyik elérhetetlen vagy lassú. A lista a program bezárásakor elmentődik, és legközelebb visszajön.

*Programozás 2 – Java OOP beadandó · Készítő: Györei Martin*

> **Fontos:** az ellenőrzés jelenleg **szimulált**. A válaszidőt véletlenszám adja, a program nem pingel valódi gépet. Így bárhol kipróbálható, valódi szerver nélkül is. Részletek lent, az „Ismert korlátok” résznél.

---

## Mit tud?

- Eszköz felvétele (hálózati gép vagy webes szolgáltatás), adatellenőrzéssel
- Eszköz törlése
- Állapotellenőrzés egy paranccsal, riasztással, figyelmeztetéssel és „helyreállt” üzenettel
- Rendezés válaszidő vagy név szerint
- Szűrés állapot szerint, keresés névben / IP-ben / azonosítóban
- Mentés és visszatöltés fájlból (ékezetes nevekkel is)

---

## Mi kell hozzá?

- **JDK 17** vagy újabb (`java -version`)
- **Maven 3.8+** (`mvn -version`)

---

## Fordítás, tesztelés, futtatás

A projekt mappájában:

```bash
mvn clean package     # lefordítja és lefuttatja a teszteket
mvn test              # csak a tesztek (44 db)
mvn exec:java         # elindítja a programot
```

Vagy az elkészült jarral:

```bash
java -jar target/home-server-monitor-1.0.0.jar
```

Másik mentőfájlt is megadhatsz: `java -jar target/home-server-monitor-1.0.0.jar sajat.txt`

> Ha a Windows-konzolon furcsa karakterek jelennek meg az ékezetek helyén, írd be előtte: `chcp 65001`

---

## Így néz ki használat közben

```text
=== Home Server Monitoring & Alert System ===

Válassz műveletet:
1. Eszközök listázása
2. Új eszköz hozzáadása
3. Eszköz törlése azonosító alapján
4. Állapotellenőrzés futtatása (Ping/HTTP)
5. Rendezés (válaszidő / név szerint)
6. Szűrés állapot szerint / keresés
7. Mentés és kilépés
> 4

--- Ellenőrzési ciklus futtatása ---
[FIGYELMEZTETÉS] Magas válaszidő: OpenWrt Main Router (74 ms)
[RIASZTÁS] Eszköz elérhetetlen! Jellyfin Media Server (192.168.1.50)

Aktuális állapotok:
  [GW-01] OpenWrt Main Router (192.168.1.1) - WARNING (74 ms)
  [SRV-01] Jellyfin Media Server (http://192.168.1.50:8096/health) - OFFLINE (n/a)
```

Az első indításnál két minta eszköz van a listán, hogy legyen mit kipróbálni.

---

## Hogyan épül fel?

```text
src/main/java/com/monitor/
├── App.java            a belépési pont, összerakja az alkatrészeket
├── model/              az eszközök: MonitoredDevice, PingDevice, HttpServiceDevice, Status
├── service/            a logika: MonitoringService, InputValidator, Observer, ConsoleAlertObserver
├── persistence/        mentés/betöltés fájlba: DeviceRepository
├── ui/                 a konzolos menü: ConsoleMenu
└── exception/          saját hibatípus: InvalidDeviceConfigException
```

Röviden: a **model** írja le, mik az eszközök, a **service** végzi a munkát (ellenőrzés, rendezés, keresés), a **persistence** a fájlokat kezeli, az **ui** pedig a menüt. Ez a négy réteg egymástól külön van választva.

Részletesebb leírás:
- [docs/KOD_MAGYARAZAT.md](docs/KOD_MAGYARAZAT.md): a kód érthető, egyszerű magyarázata, védéshez is
- [docs/architecture.md](docs/architecture.md): problémafelvetés, user storyk, UML, tervezési döntések

![UML osztálydiagram](docs/architecture-uml.svg)

---

## Megvalósított követelmények

| Követelmény | Hol van a kódban |
|---|---|
| Egységbezárás | privát mezők és ellenőrző konstruktor a `MonitoredDevice`-ban |
| Absztrakció | absztrakt `MonitoredDevice` és az `Observer` interfész |
| Öröklődés, polimorfizmus | `PingDevice` és `HttpServiceDevice` a közös őstípuson át, eltérő `checkHealth()` |
| Kapcsolatok | a `MonitoringService` 0..* eszközt és 0..* megfigyelőt tart nyilván |
| Gyűjtemények, generikusok, rendezés | `List<MonitoredDevice>`, `Comparable` (válaszidő), `Comparator` + lambda (név) |
| Kivételkezelés | saját `InvalidDeviceConfigException`, az `InputValidator` dobja, a menü kezeli |
| Perzisztencia | UTF-8 szövegfájl, `try-with-resources`, hibás sorok átugrása |
| Tesztek | 44 JUnit 5 teszt, 5 tesztosztályban |

---

## Választott tervezési minta: Observer

- **Mi a gond?** Az ellenőrzést végző kód ne függjön attól, hova megy a riasztás (képernyő, fájl, e-mail).
- **Megoldás:** a `MonitoringService` csak annyit tud, hogy vannak feliratkozott „figyelők” (`Observer`), és ellenőrzés után szól nekik.
- **Résztvevők:** `Observer` (interfész), `MonitoringService` (értesít), `ConsoleAlertObserver` (kiírja a riasztást).
- **Haszna:** új riasztási módot (pl. fájlba naplózást) úgy lehet hozzáadni, hogy a meglévő kódhoz nem kell nyúlni.

---

## Ismert korlátok

- A mérés szimulált, nem valódi ping vagy HTTP-kérés.
- Csak a beállítások mentődnek, az állapot nem. Indításkor minden eszköz `UNKNOWN`, amíg le nem ellenőrzöd.
- Az ellenőrzést te indítod a menüből, nincs háttérben futó automatikus ütemezés.

---

## Licenc

MIT, lásd a [LICENSE](LICENSE) fájlt.
