PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS customers (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    name        TEXT    NOT NULL CHECK (length(name) BETWEEN 3 AND 50),
    phone       TEXT    NOT NULL UNIQUE CHECK (length(phone) = 10),
    address     TEXT    NOT NULL CHECK (length(address) BETWEEN 5 AND 100),
    status      TEXT    NOT NULL DEFAULT 'ACTIVE'
                CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at  TEXT    NOT NULL
);

CREATE TABLE IF NOT EXISTS shipments (
    id                    INTEGER PRIMARY KEY AUTOINCREMENT,
    tracking_number       TEXT    NOT NULL UNIQUE CHECK (length(tracking_number) = 8),
    customer_id           INTEGER NOT NULL REFERENCES customers(id),
    receiver_name         TEXT    NOT NULL,
    receiver_phone        TEXT    NOT NULL,
    receiver_address      TEXT    NOT NULL,
    weight_grams          INTEGER NOT NULL CHECK (weight_grams BETWEEN 100 AND 30000),
    length_cm             INTEGER NOT NULL CHECK (length_cm BETWEEN 1 AND 150),
    width_cm              INTEGER NOT NULL CHECK (width_cm BETWEEN 1 AND 150),
    height_cm             INTEGER NOT NULL CHECK (height_cm BETWEEN 1 AND 150),
    distance_km           INTEGER NOT NULL CHECK (distance_km BETWEEN 1 AND 500),
    service_type          TEXT    NOT NULL CHECK (service_type IN ('STANDARD', 'EXPRESS')),
    declared_value_qirsh  INTEGER CHECK (declared_value_qirsh BETWEEN 1000 AND 100000),
    discount_percent      INTEGER NOT NULL CHECK (discount_percent IN (0, 5, 10)),
    total_qirsh           INTEGER NOT NULL CHECK (total_qirsh > 0),
    status                TEXT    NOT NULL DEFAULT 'CREATED'
                          CHECK (status IN ('CREATED', 'IN_TRANSIT', 'OUT_FOR_DELIVERY',
                                            'DELIVERED', 'RETURNED', 'CANCELLED')),
    failed_attempts       INTEGER NOT NULL DEFAULT 0 CHECK (failed_attempts BETWEEN 0 AND 3),
    cancel_reason         TEXT,
    received_by           TEXT,
    delivered_at          TEXT,
    created_at            TEXT    NOT NULL,
    CHECK (length_cm + width_cm + height_cm <= 300)
);

CREATE TABLE IF NOT EXISTS payments (
    id                     INTEGER PRIMARY KEY AUTOINCREMENT,
    shipment_id            INTEGER NOT NULL UNIQUE REFERENCES shipments(id),
    amount_due_qirsh       INTEGER NOT NULL CHECK (amount_due_qirsh > 0),
    amount_received_qirsh  INTEGER NOT NULL,
    status                 TEXT    NOT NULL CHECK (status IN ('PAID', 'REFUNDED')),
    paid_at                TEXT    NOT NULL,
    refunded_at            TEXT,
    CHECK (amount_received_qirsh BETWEEN amount_due_qirsh AND 10000)
);

CREATE TABLE IF NOT EXISTS status_history (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    shipment_id  INTEGER NOT NULL REFERENCES shipments(id),
    from_status  TEXT,
    to_status    TEXT    NOT NULL,
    changed_at   TEXT    NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_shipments_customer ON shipments(customer_id);
CREATE INDEX IF NOT EXISTS idx_history_shipment   ON status_history(shipment_id);
