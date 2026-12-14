# HOMESYNC — Smart Home Management System

A Java console application for managing smart-home devices, room assignments, sensor readings, simulated energy usage, automation rules, activity history, and database backups.

## 1. Problem Statement

Smart-home environments contain multiple devices and sensors that need to be managed from one place. HOMESYNC provides a single Java application for organizing devices by room, changing device states, viewing sensor readings, recording simulated energy consumption, and applying basic automation rules.

## 2. Project Objectives

- Manage lights, air conditioners, and fans.
- Organize devices into rooms.
- Add and view temperature, motion, and brightness sensors.
- Record simulated device energy usage and generate cost reports.
- Evaluate automation rules using sensor readings.
- Maintain an activity history.
- Store application data in MySQL using JDBC.
- Create and restore database snapshots.

## 3. Features

| Module | What it does |
|---|---|
| Device management | Add, view, search, switch, remove, and report on devices |
| Room management | Create rooms and assign devices to rooms |
| Sensor management | Add, view, and update temperature, motion, and brightness sensors |
| Energy management | Record simulated usage, calculate kWh, and summarize consumption |
| Tariff calculator | Estimate cost from energy consumption and a configurable tariff |
| Automation | Define temperature, motion, and brightness rules and evaluate them |
| Activity log | Store and display recent application events |
| JDBC persistence | Store devices, sensors, energy records, rooms, room assignments, and logs in MySQL |
| Backup and restore | Create database snapshots and restore a selected/latest snapshot |
| Background tasks | Run energy monitoring and scheduled automatic backup tasks on threads |

> Energy values are simulated by the application. HOMESYNC does not read a real electricity meter.

## 4. Technologies

- Java 11
- MySQL
- JDBC
- MySQL Connector/J 9.1.0
- Maven
- Java Collections Framework
- Java threads and synchronization

## 5. Project Structure

```text
HOMESYNC1/
├── pom.xml
├── README.md
├── sql/
│   └── homesync.sql
└── src/
    └── com/
        └── homesync/
            ├── Main.java
            ├── data/
            │   └── Database.java
            ├── interfaces/
            │   └── Switchable.java
            ├── model/
            │   ├── Device.java
            │   ├── Light.java
            │   ├── AC.java
            │   ├── Fan.java
            │   ├── Sensor.java
            │   ├── TemperatureSensor.java
            │   ├── MotionSensor.java
            │   ├── BrightnessSensor.java
            │   ├── Room.java
            │   ├── EnergyRecord.java
            │   └── automation rule classes
            ├── service/
            │   ├── DeviceManager.java
            │   ├── DeviceRepository.java
            │   ├── SensorManager.java
            │   ├── SensorRepository.java
            │   ├── RoomManager.java
            │   ├── EnergyManager.java
            │   ├── EnergyReport.java
            │   ├── AutomationEngine.java
            │   ├── RuleManager.java
            │   ├── ActivityLog.java
            │   └── BackupManager.java
            └── utils/
                ├── TariffCalculator.java
                ├── DeviceValidator.java
                ├── SensorValidator.java
                └── FileManager.java
```

## 6. Architecture and Data Flow

HOMESYNC separates the application into model, service, data-access, and utility code.

1. `Main` presents the console menu and coordinates user actions.
2. Model classes represent devices, sensors, rooms, energy records, and automation rules.
3. Manager/service classes implement operations such as device management, sensor management, energy calculations, automation, activity logging, and backups.
4. Repository classes use JDBC to save and retrieve devices and sensors.
5. `Database` centralizes MySQL connection configuration and creates required tables if they do not exist.
6. MySQL stores persistent application records. Managers maintain in-memory collections while the application is running.

Simplified data flow:

```text
User
  |
  v
Main (console menu)
  |
  v
Managers and services
  |
  +--> Model objects and Java collections
  |
  v
Repositories / Database class (JDBC)
  |
  v
MySQL database
```

## 7. Database Design

The application initializes these tables:

| Table | Purpose |
|---|---|
| `devices` | Device ID, type, name, and ON/OFF state |
| `sensors` | Sensor ID, type, name, room, reading, and active state |
| `energy_records` | Device details, power, usage hours, calculated kWh, and timestamp |
| `activity_logs` | Event type, details, and timestamp |
| `rooms` | Room names |
| `room_devices` | Room-to-device assignments |
| `backup_snapshots` | Backup names and creation timestamps |
| `backup_devices` | Device data captured in a snapshot |
| `backup_sensors` | Sensor data captured in a snapshot |
| `backup_energy` | Energy records captured in a snapshot |
| `backup_rooms` | Room data captured in a snapshot |
| `backup_room_devices` | Room assignments captured in a snapshot |
| `backup_logs` | Activity log data captured in a snapshot |

The SQL schema is also provided in `sql/homesync.sql`. The Java `Database.initialize()` method creates the tables at application startup.

## 8. Setup Requirements

Install the following before running the application:

- JDK 11 or a compatible newer JDK.
- Apache Maven.
- MySQL Server.
- MySQL Workbench (optional, for viewing and querying the database).

Confirm the tools are available:

```bash
java -version
mvn -version
mysql --version
```

## 9. Database Configuration

The default connection settings in `Database.java` are:

- URL: `jdbc:mysql://localhost:3306/homesync?useSSL=false&serverTimezone=Asia/Kolkata`
- Username: `root`
- Password: empty by default

For a local MySQL installation with a password, configure environment variables instead of putting credentials in source code.

macOS / Linux example:

```bash
export HOMESYNC_DB_URL="jdbc:mysql://localhost:3306/homesync?useSSL=false&serverTimezone=Asia/Kolkata"
export HOMESYNC_DB_USER="root"
export HOMESYNC_DB_PASSWORD="YOUR_LOCAL_MYSQL_PASSWORD"
```

Open a new terminal session or export the variables in the same terminal before launching the application. Do not commit database passwords to GitHub.

To initialize the database manually, run the script `sql/homesync.sql` in MySQL Workbench. The application also creates the schema tables through `Database.initialize()`.

## 10. Build and Run

From the project root (the directory containing `pom.xml`):

```bash
mvn clean compile
mvn exec:java
```

Maven downloads the MySQL Connector/J dependency declared in `pom.xml`.

## 11. Main Menu

The console application provides these operations:

| Option | Operation |
|---:|---|
| 1–8 | View, switch, search, remove, report, and add devices |
| 9–11 | Create rooms, assign devices, and view rooms |
| 12–14 | Record energy usage, view reports, and set tariff |
| 15–16 | Start and stop the live/simulated energy monitor |
| 17–18 | Create a backup and restore the latest backup |
| 19 | View recent activity |
| 20 | Demonstrate a thread race-condition example |
| 21 | Save application data |
| 22–24 | Add, update, and view sensors |
| 25–27 | Add, view, and run automation rules |
| 0 | Stop background tasks, save data, and exit |

## 12. Java Concepts Demonstrated

- **Encapsulation:** model classes keep fields private and expose methods to read or update state.
- **Inheritance:** `Light`, `AC`, and `Fan` extend `Device`; sensor types extend `Sensor`; automation rule types extend `AutomationRule`.
- **Abstraction:** `Sensor` and `AutomationRule` define common abstract behavior; `Switchable` defines device switching operations.
- **Polymorphism:** device and sensor subclasses provide specialized behavior through shared parent types.
- **Collections:** `ArrayList`, `HashMap`, `HashSet`, `Deque`, and related collection types are used for in-memory data and lookup.
- **JDBC:** `Connection`, `PreparedStatement`, `Statement`, and `ResultSet` are used to communicate with MySQL.
- **Transactions:** database operations use transaction handling where implemented.
- **Concurrency:** background monitoring and automatic backup use Java threads; synchronization is used around shared state.
- **Exceptions and resource handling:** database operations handle SQL exceptions and use try-with-resources for JDBC resources.

Only describe lambda expressions or streams in a viva answer if you can point to their actual use in the current source code.

## 13. Testing Evidence

The following checks were performed during development and reported in the project test session:

- Maven compilation completed successfully using `mvn clean compile`.
- The application connected to the local MySQL database.
- Device and sensor records were displayed after loading from the database.
- An energy usage record was created for a device.
- The energy report showed one record with `0.144 kWh`.
- A manual database backup was created.
- Restoring the backup retained the energy record.
- The energy report still showed the record after restarting the application.
- MySQL queries showed backup snapshots and an energy row in the backup data.

These are development test observations, not a claim that every menu option or every edge case has been fully tested. Add your own screenshots of the actual application and MySQL Workbench results to the repository before submission.

## 14. Known Limitations

- Energy consumption is simulated; the application is not connected to physical smart-home hardware or a real electricity meter.
- Automation rules are held in application memory; persistent storage for automation rules is not included in the database schema.
- The application is a console-based Java program, not a web or mobile interface.
- Database connection settings must be configured for each computer.
- Automatic backup should be tested independently on the target computer and database.
- Test all menu operations and failure cases before presenting the project.

## 15. Future Improvements

- Persist automation rules in MySQL.
- Add stronger validation and clearer user-facing database error messages.
- Add automated unit and integration tests.
- Add role-based user login and access control.
- Connect to real IoT devices and energy meters.
- Provide a graphical dashboard.

## 16. Repository and Submission Checklist

Before evaluation:

- [ ] Confirm the latest source code is committed to your own GitHub repository.
- [ ] Confirm `pom.xml`, `src/`, and `sql/homesync.sql` are included.
- [ ] Keep credentials and local database files out of the repository.
- [ ] Add genuine screenshots of the running application and database results.
- [ ] Verify setup instructions on a clean environment if possible.
- [ ] Explain the architecture, JDBC flow, collections, threads, and limitations during the viva.
