# Home Server Monitoring & Alert System

Konzolos Java 17 objektumorientált alkalmazás otthoni szerverek, hálózati eszközök (ICMP Ping) és webes szolgáltatások (HTTP endpoint) állapotának monitorozására, válaszidő-mérésére, szűrésére/rendezésére, riasztások kezelésére és fájlalapú perzisztálására.

> **Tantárgy:** Programozás 2 – Java OOP Projectwork Assignment

---

## Projekt összefoglaló

Az otthoni szerverparkot (router, NAS, médiakiszolgáló, konténerizált webalkalmazások) üzemeltető rendszergazdáknak szükségük van egy átlátható nyilvántartó és állapotellenőrző eszközre. Az alkalmazás polimorf eszközhierarchiával modellezi a különböző ellenőrzési módokat, **Observer** tervezési mintával választja szét a monitorozást a konzolos riasztásoktól, és pontosvesszővel tagolt UTF-8 szövegfájlban (`devices.txt`) őrzi meg a konfigurációt a futások között.

---

## Előfeltételek

* **Java Development Kit (JDK):** 17 vagy újabb (`java -version`)
* **Apache Maven:** 3.8+ (`mvn -version`)

---

## Fordítás, tesztelés és futtatás

Tiszta klónozás (`git clone`) után a projekt gyökérkönyvtárából az alábbi parancsok reprodukálhatóan működnek külső szolgáltatás nélkül:

### 1. Projekt fordítása és csomagolása (tesztekkel együtt)
```bash
mvn clean package
```

### 2. Egységtesztek futtatása (JUnit 5 – 44 teszteset)
```bash
mvn test
```

### 3. Alkalmazás indítása
Maven Exec pluginnal:
```bash
mvn exec:java
```
Vagy az elkészült futtatható JAR fájllal (opcionális egyedi adatfájl-útvonallal):
```bash
java -jar target/home-server-monitor-1.0.0.jar
```

---

## Példa használat (Sample Usage)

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
> 2
Típus (1 = Ping eszköz, 2 = HTTP szolgáltatás): 2
Eszköz neve (pl. Proxmox-Node1): Grafana Dashboard
IP cím vagy host (pl. 192.168.1.10): 192.168.1.70
Port (1-65535, pl. 80 vagy 8096): 3000
Endpoint útvonal (pl. /health, üresen = /): /api/health
HTTP szolgáltatás sikeresen hozzáadva! Azonosító: 8A4F1C

> 4
--- Ellenőrzési ciklus futtatása ---
[FIGYELMEZTETÉS] Magas válaszidő: OpenWrt Main Router (74 ms)
[RIASZTÁS] Eszköz elérhetetlen! Jellyfin Media Server (192.168.1.50)

Aktuális állapotok:
  [GW-01] OpenWrt Main Router (192.168.1.1) - WARNING (74 ms)
  [SRV-01] Jellyfin Media Server (http://192.168.1.50:8096/health) - OFFLINE (n/a)
  [8A4F1C] Grafana Dashboard (http://192.168.1.70:3000/api/health) - ONLINE (38 ms)

> 5
Rendezés alapja (1 = Válaszidő növekvő, 2 = Név ABC): 1

Eszközök válaszidő szerint rendezve:
  [8A4F1C] Grafana Dashboard (http://192.168.1.70:3000/api/health) - ONLINE (38 ms)
  [GW-01] OpenWrt Main Router (192.168.1.1) - WARNING (74 ms)
  [SRV-01] Jellyfin Media Server (http://192.168.1.50:8096/health) - OFFLINE (n/a)

> 7
Adatok elmentve (devices.txt). Kilépés...
```

---

## Megvalósított technikai követelmények

| Követelmény | Megvalósítás a kódban |
|---|---|
| **Egységbezárás (Encapsulation)** | Privát mezők minden osztályban, konstruktorbeli invariáns-ellenőrzés (`MonitoredDevice`, `HttpServiceDevice`), védett állapotmódosítók (`setStatus`, `setResponseTimeMs`) és másolt lista visszaadása (`List.copyOf`). |
| **Absztrakció (Abstraction)** | Absztrakt ősosztály (`MonitoredDevice` a `checkHealth()` szerződéssel) és az `Observer` interfész. |
| **Öröklődés és polimorfizmus** | `PingDevice` és `HttpServiceDevice` a `MonitoredDevice` leszármazottai; eltérő `checkHealth()` és `toString()` viselkedés futásidőben a közös `List<MonitoredDevice>` gyűjteményen keresztül. |
| **Kapcsolatok és multiplicitás** | `MonitoringService` aggregálja a `0..*` `MonitoredDevice` és `0..*` `Observer` példányokat; `MonitoredDevice` `1` `Status` enum értékkel bír; `ConsoleMenu` kompozícióban/asszociációban használja a `MonitoringService` és `DeviceRepository` rétegeket. |
| **Kollekciók, generikusok, rendezés, lambda** | `List<MonitoredDevice>`, `Optional<MonitoredDevice>`, természetes rendezés `Comparable<MonitoredDevice>`-szel (`sortByResponseTime`), `Comparator` + lambda rendezés (`sortByName`), valamint Stream + lambda szűrés (`filterByStatus`, `searchByQuery`, `removeIf`). |
| **Kivételkezelés és validáció** | Saját checked kivétel (`InvalidDeviceConfigException`), központi `InputValidator` (IPv4 oktett-ellenőrzés, hostnév, 1–65535 port, név/endpoint), valamint hibatűrő fájlbetöltés és konzolos hibakezelés. |
| **Perzisztencia** | UTF-8 szöveges mentés és visszatöltés (`DeviceRepository`) `Files.newBufferedWriter` / `Files.newBufferedReader` és `try-with-resources` blokkokkal. |
| **Egységtesztelés** | 5 tesztosztály, összesen 44 JUnit 5 teszt (`MonitoredDeviceTest`, `InputValidatorTest`, `MonitoringServiceTest`, `DeviceRepositoryTest`, `ConsoleMenuTest`). |

---

## Választott tervezési minta: Observer

* **Minta neve:** Observer (Megfigyelő)
* **Részt vevő osztályok:**
  * `com.monitor.service.Observer` *(Observer interfész)*
  * `com.monitor.service.MonitoringService` *(Subject – feliratkozók kezelése és értesítése ciklus közben)*
  * `com.monitor.service.ConsoleAlertObserver` *(ConcreteObserver – riasztás `OFFLINE`, figyelmeztetés `WARNING`, valamint helyreállási üzenet `ONLINE` állapotba való visszatéréskor)*
* **Tervezési előny:** A `MonitoringService` nem függ a konzolos megjelenítéstől; az állapotváltozások kezelése nyitott a bővítésre (pl. fájlba naplózó vagy e-mail küldő megfigyelő felvétele a meglévő szolgáltatás módosítása nélkül) és egyszerűen tesztelhető lambda megfigyelőkkel.

---

## Csomagszerkezet és dokumentáció

```text
HomeServerMonitoring/
├── docs/
│   ├── architecture.md        # Problémafelvetés, User Story backlog, Mermaid UML, döntések és korlátok
│   └── architecture-uml.svg   # Megtekinthető vektoros UML osztálydiagram
├── src/
│   ├── main/java/com/monitor/
│   │   ├── App.java           # Belépési pont és függőségek összekötése
│   │   ├── exception/         # InvalidDeviceConfigException
│   │   ├── model/             # MonitoredDevice, PingDevice, HttpServiceDevice, Status
│   │   ├── persistence/       # DeviceRepository (UTF-8 try-with-resources I/O)
│   │   ├── service/           # MonitoringService, Observer, ConsoleAlertObserver, InputValidator
│   │   └── ui/                # ConsoleMenu (interaktív parancssori felület)
│   └── test/java/com/monitor/ # JUnit 5 tesztkészlet (44 teszt)
├── LICENSE                    # MIT licenc
├── pom.xml                    # Maven build konfiguráció
└── README.md
```

Részletes architektúra, User Story-k, szerkeszthető Mermaid UML forrás és ismert korlátok: [`docs/architecture.md`](docs/architecture.md)

![UML Osztálydiagram](docs/architecture-uml.svg)

---

## Készítő és licenc

* **Készítő:** Győrei Martin
* **Licenc:** [MIT License](LICENSE)
