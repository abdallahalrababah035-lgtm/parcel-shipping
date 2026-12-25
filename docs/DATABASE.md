# Database

SQLite keeps all data in one file, `parcels.db`. The application creates the tables from
`src/main/resources/schema.sql` when it starts.

## Tables

| Table | Holds | Relationship |
|---|---|---|
| `customers` | Senders | One customer has zero or more shipments |
| `shipments` | Receiver, parcel, price and current status | Belongs to one customer |
| `payments` | Cash payment and refund | At most one for each shipment |
| `status_history` | Every status change | One or more for each shipment |

```mermaid
erDiagram
    customers ||--o{ shipments : sends
    shipments ||--o| payments : "is paid by"
    shipments ||--|{ status_history : records
    customers {
        INTEGER id PK
        TEXT name
        TEXT phone UK
        TEXT address
        TEXT status
        TEXT created_at
    }
    shipments {
        INTEGER id PK
        TEXT tracking_number UK
        INTEGER customer_id FK
        TEXT receiver_name
        TEXT receiver_phone
        TEXT receiver_address
        INTEGER weight_grams
        INTEGER length_cm
        INTEGER width_cm
        INTEGER height_cm
        INTEGER distance_km
        TEXT service_type
        INTEGER declared_value_qirsh
        INTEGER discount_percent
        INTEGER total_qirsh
        TEXT status
        INTEGER failed_attempts
        TEXT cancel_reason
        TEXT received_by
        TEXT delivered_at
        TEXT created_at
    }
    payments {
        INTEGER id PK
        INTEGER shipment_id FK
        INTEGER amount_due_qirsh
        INTEGER amount_received_qirsh
        TEXT status
        TEXT paid_at
        TEXT refunded_at
    }
    status_history {
        INTEGER id PK
        INTEGER shipment_id FK
        TEXT from_status
        TEXT to_status
        TEXT changed_at
    }
```

## How values are stored

| Value | Stored as | Example |
|---|---|---|
| Money | Whole qirsh (1 JOD = 100 qirsh) | 21.10 JOD is `2110` |
| Weight | Whole grams | 5.1 kg is `5100` |
| Date and time | ISO text | `2026-12-24T19:30:00` |
| Unpaid shipment | No row in `payments` | |
| Uninsured parcel | Empty `declared_value_qirsh` | |

The table constraints repeat the main limits as a second line of defence. The services check the input
first and show a clear message.
