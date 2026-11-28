# Rendszerarchitektúra és Tervezési Dokumentáció

## 1. Problémafelvetés (Problem Statement)

* **Felhasználók:** Otthoni szervert (homelab, NAS, router, médiakiszolgáló, konténerizált webes szolgáltatások) üzemeltető felhasználók és rendszergazdák.
* **Cél:** Egyetlen könnyűsúlyú konzolos felületen nyilvántartani a hálózati eszközöket és HTTP végpontokat, egy paranccsal ellenőrizni azok elérhetőségét és válaszidejét, riasztást kapni hiba vagy lassulás esetén, valamint az eszközlistát futások között megőrizni.
* **Megoldott probléma:** Szétszórt kézi ellenőrzések helyett egységes, típusbiztos tartománymodellt, azonnali konzolos riasztást (Observer tervezési minta) és szöveges fájlalapú perzisztenciát ad külső adatbázis igénye nélkül.

---

## 2. User Stories és Backlog

| Azonosító | User Story | Állapot |
|---|---|---|
| **US-01** | **Rendszergazdaként** szeretnék új hálózati eszközöket (`PingDevice`) és webes szolgáltatásokat (`HttpServiceDevice`) felvenni validált névvel, IPv4/host címmel, porttal és végponttal. | Kész |
| **US-02** | **Rendszergazdaként** szeretném a feleslegessé vált eszközöket azonosító (`ID`) alapján törölni a figyelőlistáról. | Kész |
| **US-03** | **Rendszergazdaként** szeretnék egyetlen paranccsal állapotellenőrzési ciklust futtatni az összes eszközön, és automatikus riasztást/helyreállási üzenetet kapni állapotváltozáskor. | Kész |
| **US-04** | **Rendszergazdaként** szeretném válaszidő (növekvő, az elérhetetlenek a végén) vagy név (ABC) szerint rendezni az eszközöket a szűk keresztmetszetek gyors azonosításához. | Kész |
| **US-05** | **Rendszergazdaként** szeretnék állapot (`ONLINE`, `WARNING`, `OFFLINE`, `UNKNOWN`) szerint szűrni és szabad szöveggel keresni (név, IP, ID) az eszközök között. | Kész |
| **US-06** | **Felhasználóként** elvárom, hogy a felvett eszközeim kilépéskor UTF-8 szövegfájlba mentődjenek, következő indításkor pedig visszatöltődjenek (sérült sorok biztonságos átugrásával). | Kész |

---

## 3. UML Osztálydiagram

A diagram forrása közvetlenül ebben a Markdown fájlban szerkeszthető Mermaid formátumban, és GitHubon natívan megjeleníthető, illetve a `docs/architecture-uml.svg` vektoros ábrában is elérhető.

```mermaid
classDiagram
    direction TB

    class Status {
        <<enumeration>>
        ONLINE
        OFFLINE
        WARNING
        UNKNOWN
    }

    class MonitoredDevice {
        <<abstract>>
        -String id
        -String name
        -String ipAddress
        -Status status
        -long responseTimeMs
        #MonitoredDevice(String id, String name, String ipAddress)
        +checkHealth()* boolean
        +getId() String
        +getName() String
        +setName(String) void
        +getIpAddress() String
        +setIpAddress(String) void
        +getStatus() Status
        #setStatus(Status) void
        +getResponseTimeMs() long
        #setResponseTimeMs(long) void
        +compareTo(MonitoredDevice) int
        +equals(Object) boolean
        +hashCode() int
        +toString() String
    }

    class PingDevice {
        +long WARNING_LATENCY_MS$
        -Random random
        +PingDevice(String id, String name, String ipAddress)
        +PingDevice(String id, String name, String ipAddress, Random random)
        +checkHealth() boolean
    }

    class HttpServiceDevice {
        +long WARNING_LATENCY_MS$
        -int port
        -String endpoint
        -Random random
        +HttpServiceDevice(String id, String name, String ipAddress, int port, String endpoint)
        +HttpServiceDevice(String id, String name, String ipAddress, int port, String endpoint, Random random)
        +getPort() int
        +getEndpoint() String
        +checkHealth() boolean
        +toString() String
    }

    class Observer {
        <<interface>>
        +onStatusChanged(MonitoredDevice device, Status previousStatus) void
    }

    class ConsoleAlertObserver {
        +onStatusChanged(MonitoredDevice device, Status previousStatus) void
    }

    class MonitoringService {
        -List~MonitoredDevice~ devices
        -List~Observer~ observers
        +addDevice(MonitoredDevice) void
        +removeDeviceById(String) boolean
        +findById(String) Optional~MonitoredDevice~
        +getDevices() List~MonitoredDevice~
        +filterByStatus(Status) List~MonitoredDevice~
        +searchByQuery(String) List~MonitoredDevice~
        +addObserver(Observer) void
        +runMonitoringCycle() void
        +sortByResponseTime() void
        +sortByName() void
    }

    class DeviceRepository {
        -Path filePath
        +DeviceRepository(String filePath)
        +DeviceRepository(Path filePath)
        +getFilePath() Path
        +saveDevices(List~MonitoredDevice~) void
        +loadDevices() List~MonitoredDevice~
    }

    class InputValidator {
        -InputValidator()
        +validateName(String)$ void
        +validateIpAddress(String)$ void
        +validatePort(int)$ void
        +validateEndpoint(String)$ void
    }

    class InvalidDeviceConfigException {
        +InvalidDeviceConfigException(String message)
        +InvalidDeviceConfigException(String message, Throwable cause)
    }

    class ConsoleMenu {
        -MonitoringService service
        -DeviceRepository repository
        -InputStream in
        -PrintStream out
        +ConsoleMenu(MonitoringService, DeviceRepository)
        +ConsoleMenu(MonitoringService, DeviceRepository, InputStream, PrintStream)
        +start() void
    }

    class App {
        +main(String[] args)$ void
    }

    MonitoredDevice <|-- PingDevice
    MonitoredDevice <|-- HttpServiceDevice
    MonitoredDevice "1" --> "1" Status : currentStatus
    Observer <|.. ConsoleAlertObserver
    MonitoringService "1" o-- "0..*" MonitoredDevice : manages
    MonitoringService "1" o-- "0..*" Observer : notifies
    ConsoleMenu "1" --> "1" MonitoringService : delegates
    ConsoleMenu "1" --> "1" DeviceRepository : persists via
    ConsoleMenu ..> InputValidator : validates input
    DeviceRepository ..> InputValidator : validates loaded records
    DeviceRepository ..> MonitoredDevice : reads/writes
    InputValidator ..> InvalidDeviceConfigException : throws
    MonitoringService ..> InvalidDeviceConfigException : throws
    App ..> ConsoleMenu : bootstraps
```

---

## 4. Alkalmazott tervezési minta: Observer

### Melyik problémát oldja meg?
Egy monitorozó rendszerben az állapotellenőrzés (`MonitoringService.runMonitoringCycle()`) nem függhet közvetlenül a riasztási csatornától (konzol, naplófájl, e-mail, webhook). Ha a `MonitoringService` közvetlenül `System.out.println`-nel írna ki riasztásokat, sérülne az egyetlen felelősség elve (SRP) és a nyitott-zárt elv (OCP), valamint nehezebbé válna a szolgáltatás egységtesztelése.

### Részt vevő osztályok és szerepük
* **`Observer` (`com.monitor.service.Observer`)** – a *Subject* által értesített megfigyelők interfésze: `onStatusChanged(MonitoredDevice device, Status previousStatus)`.
* **`MonitoringService` (`com.monitor.service.MonitoringService`)** – a *Subject*, amely `0..*` `Observer` példányt tart nyilván, és minden eszköz ellenőrzése után meghívja a feliratkozott megfigyelőket az előző és az új állapottal.
* **`ConsoleAlertObserver` (`com.monitor.service.ConsoleAlertObserver`)** – *ConcreteObserver*, amely `OFFLINE` esetén riasztást, `WARNING` esetén magas válaszidő-figyelmeztetést, `OFFLINE`/`WARNING` -> `ONLINE` átmenetkor pedig helyreállási értesítést ír a konzolra.

### Előny a tervezésben
Új riasztási mód (pl. fájlba naplózó `FileLogObserver` vagy tesztbeli lambda megfigyelő a `MonitoringServiceTest`-ben) egyetlen sor módosítás nélkül felvehető a `MonitoringService`-be.

---

## 5. Fő tervezési döntések és ismert korlátok

### Tervezési döntések
1. **Rétegzett csomagszerkezet:** `model` (tartomány), `service` (üzleti logika, validáció, Observer), `persistence` (fájl I/O), `ui` (konzolos interakció), `exception` (tartományspecifikus kivétel).
2. **Injektálható véletlenszám-forrás és I/O streamek:** A `PingDevice`/`HttpServiceDevice` opcionális `Random` paramétert, a `ConsoleMenu` pedig `InputStream`/`PrintStream` párost fogad, így mind a szimuláció, mind a teljes konzolos folyamat determinisztikusan tesztelhető JUnit 5-ből.
3. **Pontosvesszővel tagolt UTF-8 szövegfájl (`devices.txt`):** Olvasható, kézzel is szerkeszthető formátum `Files.newBufferedReader` / `Files.newBufferedWriter` és `try-with-resources` használatával; a betöltő a sérült sorokat naplózza és kihagyja ahelyett, hogy összeomlana.
4. **Kettős rendezési és szűrési lehetőség:** Természetes rendezés `Comparable<MonitoredDevice>` implementációval (válaszidő szerint, az elérhetetlen `-1 ms` eszközöket a lista végére sorolva), másodlagos rendezés `Comparator` + lambda kifejezéssel (név szerint), szűrés és keresés pedig Java Stream API-val.

### Ismert korlátok
* **Szimulált hálózati mérés:** Az `checkHealth()` metódusok alapértelmezetten szimulált válaszidővel és kiesési valószínűséggel működnek, hogy az alkalmazás offline/tűzfalazott értékelési környezetben, valós helyi szerverek nélkül is azonnal szemléltesse az összes állapotot (`ONLINE`, `WARNING`, `OFFLINE`) és riasztást.
* **Állapotok nem perzisztálódnak:** A `devices.txt` tudatosan csak az eszközök konfigurációját menti; indításkor minden eszköz `UNKNOWN` állapotból indul az első mérési ciklusig.
* **Egyszálú konzolos végrehajtás:** A ciklusokat a felhasználó indítja menüből; háttérbeli ütemezett (`ScheduledExecutorService`) lekérdezés egy későbbi bővítési irány.
