# Parcel Shipping Management System

A desktop application for a small shipping office. The clerk registers customers, prices and creates
shipments, records cash payments, follows each parcel to delivery and prints period totals on screen.

Built for the SE430 Software Testing course.

## Technology

| Part | Choice |
|---|---|
| Language | Java 21 |
| Build | Maven |
| User interface | Swing |
| Database | SQLite, through JDBC (`sqlite-jdbc` 3.53.2.1) |
| Tests | JUnit 5.14.4 |
| Coverage | JaCoCo 0.8.15 |

## Install

You need **JDK 21**, **Maven** and **Git**. SQLite needs no installation. Check the tools in PowerShell:

```powershell
java -version
mvn -version
git --version
```

Then download the project:

```powershell
cd $HOME
git clone https://github.com/abdallahalrababah035-lgtm/parcel-shipping.git
cd parcel-shipping
```

## Build and run

Run these commands from the project folder:

```powershell
mvn clean package
java -jar target\parcel-shipping.jar
```

The first start creates `parcels.db` in the current folder. Always start the application from the
project folder, or it will create a new empty database somewhere else. Git ignores this file, so each
computer keeps its own data.

## Test and coverage

```powershell
mvn clean test
start target\site\jacoco\index.html
```

## Quick tour

1. **Customers:** register a customer and note the ID.
2. **Shipments:** enter that ID, the receiver and the parcel, then calculate the price and create the shipment.
3. **Payments:** enter the tracking number and the cash received.
4. **Tracking:** move the shipment to its next status, then confirm delivery.
5. **Reports:** choose a period of up to 31 days.

## Documentation

- [Requirements and code mapping](docs/REQUIREMENTS.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Database](docs/DATABASE.md)
- [Handoff report: verification, limitations and testing notes](docs/HANDOFF.md)
