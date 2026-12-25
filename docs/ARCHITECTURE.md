# Architecture

The application is split into layers. Calls go in one direction, so the rules can be tested without
opening a window.

```text
ui  ->  service  ->  dao (interfaces)  <-  dao.sqlite  ->  parcels.db
          |
          +->  validation, config
```

| Package | Responsibility |
|---|---|
| `com.parcelship` | `Main` opens the database, creates every object and shows the window |
| `ui` | Swing screens: read input, call a service, show the result or error |
| `service` | Workflows, status changes and prices |
| `validation` | Limits for contact details and parcels |
| `config` | `BusinessRules`: every limit and price |
| `model` | Records and enums passed between layers |
| `dao` | Interfaces for saving and finding data, and `TransactionRunner` |
| `dao.sqlite` | SQL and value conversion |
| `exception` | One exception type for each kind of error |

## Services

| Class | Work |
|---|---|
| `CustomerService` | Register, update, search and deactivate customers |
| `ShipmentService` | Quote, create, edit and cancel shipments |
| `PricingService` | Each part of the price and the total; uses no database |
| `PaymentService` | Full cash payment and change |
| `TrackingService` | Tracking, status changes, delivery and failed attempts |
| `ReportService` | Period totals |
| `ShipmentLookup` | Finds a shipment and its payment status for the other services |

## Shipment status

| From | To | Condition |
|---|---|---|
| CREATED | IN_TRANSIT | The shipment is paid |
| CREATED | CANCELLED | A reason is given |
| IN_TRANSIT | OUT_FOR_DELIVERY | None |
| OUT_FOR_DELIVERY | DELIVERED | The receiver name is given |
| OUT_FOR_DELIVERY | IN_TRANSIT | Failed attempt 1 or 2 |
| OUT_FOR_DELIVERY | RETURNED | Failed attempt 3 |

DELIVERED, RETURNED and CANCELLED are final.

## Decisions

- **Exact numbers:** Java uses `BigDecimal`. The database stores whole qirsh and grams.
- **Time:** services receive a `Clock`, so tests can fix the date.
- **Transactions:** changes to several tables are all saved or all undone.
- **Errors:** `ValidationException` (bad input), `NotFoundException` (missing record),
  `BusinessRuleException` (action not allowed now), `DataAccessException` (database problem).
