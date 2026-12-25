# Requirements

The 22 initial requirements, their rules, the code that implements them and one acceptance scenario each.
The only user is the shipping clerk. Every rejected request shows a message and leaves the database unchanged.
All limits and prices are constants in `config/BusinessRules.java`.

## Requirement to code

| ID | Requirement | Main method |
|---|---|---|
| REQ-001 | Register Customer | `CustomerService.register` |
| REQ-002 | Update Customer | `CustomerService.update` |
| REQ-003 | Search Customers | `CustomerService.search` |
| REQ-004 | Deactivate Customer | `CustomerService.deactivate` |
| REQ-005 | Create Shipment | `ShipmentService.create` |
| REQ-006 | Validate Parcel Weight | `ParcelValidator.validateWeight` |
| REQ-007 | Validate Parcel Dimensions | `ParcelValidator.validateDimensions` |
| REQ-008 | Edit Unpaid Shipment | `ShipmentService.editUnpaid` |
| REQ-009 | Cancel Shipment | `ShipmentService.cancel` |
| REQ-010 | Calculate Weight Base Price | `PricingService.basePrice` |
| REQ-011 | Calculate Distance Surcharge | `PricingService.distanceSurcharge` |
| REQ-012 | Calculate Oversize Surcharge | `PricingService.oversizeSurcharge` |
| REQ-013 | Apply Service Type | `PricingService.applyServiceType` |
| REQ-014 | Calculate Insurance Fee | `PricingService.insuranceFee` |
| REQ-015 | Apply Loyalty Discount | `PricingService.discountPercent` |
| REQ-016 | Calculate Shipment Total | `PricingService.calculateTotal`, called by `ShipmentService.quote` |
| REQ-017 | Record Payment | `PaymentService.pay` |
| REQ-018 | Track Shipment | `TrackingService.track` |
| REQ-019 | Advance Shipment Status | `TrackingService.advance` |
| REQ-020 | Confirm Delivery | `TrackingService.confirmDelivery` |
| REQ-021 | Record Failed Delivery Attempt | `TrackingService.recordFailedAttempt` |
| REQ-022 | Generate Period Report | `ReportService.generate` |

## Details

### REQ-001: Register Customer

- **Input:** name, phone, address
- **Rules:** Name 3-50 characters, phone 10 digits starting with 07 and not already used, address 5-100 characters

```gherkin
Scenario: Register a customer with valid data
  Given no customer has phone "0791234567"
  When the clerk registers "Sara Ali" with phone "0791234567" and address "Amman, Jubaiha"
  Then the customer is saved with status "ACTIVE"
  And the message "Customer registered successfully" is shown
```

### REQ-002: Update Customer

- **Input:** customer, name, phone, address
- **Rules:** Same rules as REQ-001; the customer may keep the same phone

```gherkin
Scenario: Reject a phone that belongs to another customer
  Given customer 1 has phone "0791234567"
  And customer 2 has phone "0781234567"
  When the clerk changes the phone of customer 2 to "0791234567"
  Then the update is rejected with "Phone number already exists"
  And customer 2 keeps phone "0781234567"
```

### REQ-003: Search Customers

- **Input:** search text
- **Rules:** Text of 3-50 characters; matches part of the name or phone

```gherkin
Scenario: Find a customer by part of the name
  Given a customer named "Sara Ali" exists
  When the clerk searches for "sar"
  Then "Sara Ali" appears in the results
```

### REQ-004: Deactivate Customer

- **Input:** customer
- **Rules:** The customer is active and has no unfinished shipment

```gherkin
Scenario: Prevent deactivation when an active shipment exists
  Given an active customer has 1 shipment with status "IN_TRANSIT"
  When the clerk deactivates the customer
  Then the request is rejected with "Customer has active shipments"
  And the customer remains "ACTIVE"
```

### REQ-005: Create Shipment

- **Input:** customer ID, receiver, parcel, distance, service, insurance
- **Rules:** The customer is active and every entered value is valid

```gherkin
Scenario: Create a shipment for an active customer
  Given an active customer exists
  And valid receiver and parcel details are entered
  When the clerk saves the shipment
  Then the shipment is saved as "CREATED" and "UNPAID"
  And a unique tracking number such as "PS000001" is shown
```

### REQ-006: Validate Parcel Weight

- **Input:** weight (kg)
- **Rules:** 0.1-30.0 kg with at most one decimal place

```gherkin
Scenario: Reject a parcel above the maximum weight
  Given the clerk is entering a new shipment
  When the clerk enters a weight of 30.1 kg
  Then the weight is rejected with "Weight must be between 0.1 and 30.0 kg"
```

### REQ-007: Validate Parcel Dimensions

- **Input:** length, width, height (cm)
- **Rules:** Each 1-150 cm; sum at most 300 cm

```gherkin
Scenario: Reject dimensions whose sum exceeds the limit
  Given the clerk is entering a new shipment
  When the clerk enters dimensions 150, 100 and 51 cm
  Then the parcel is rejected with "Sum of dimensions must not exceed 300 cm"
```

### REQ-008: Edit Unpaid Shipment

- **Input:** tracking number, new details
- **Rules:** Status CREATED and unpaid; the total is calculated again

```gherkin
Scenario: Recalculate the total after changing the weight
  Given an unpaid "STANDARD" shipment weighs 1.0 kg with a total of 2.00 JOD
  When the clerk changes the weight to 1.1 kg
  Then the new total is 3.50 JOD
```

### REQ-009: Cancel Shipment

- **Input:** tracking number, reason
- **Rules:** Status CREATED; reason of 5-100 characters; a paid shipment is refunded

```gherkin
Scenario: Cancel a paid shipment before dispatch
  Given a "CREATED" shipment is "PAID" with a total of 3.50 JOD
  When the clerk cancels it with reason "Customer request"
  Then the shipment status becomes "CANCELLED"
  And the payment status becomes "REFUNDED" with 3.50 JOD
```

### REQ-010: Calculate Weight Base Price

- **Input:** weight (kg)
- **Rules:** Up to 1.0: 2.00; up to 5.0: 3.50; up to 15.0: 6.00; up to 30.0: 10.00 JOD

```gherkin
Scenario: Apply the next price tier above 5.0 kg
  Given a parcel weighs 5.1 kg
  When the base price is calculated
  Then the base price is 6.00 JOD
```

### REQ-011: Calculate Distance Surcharge

- **Input:** distance (km)
- **Rules:** 1-50: 0.00; 51-200: 2.00; 201-500: 4.00 JOD

```gherkin
Scenario: Charge for a distance above 50 km
  Given the delivery distance is 51 km
  When the distance surcharge is calculated
  Then the surcharge is 2.00 JOD
```

### REQ-012: Calculate Oversize Surcharge

- **Input:** length, width, height (cm)
- **Rules:** Sum up to 150: 0.00; 151-300: 2.00 JOD

```gherkin
Scenario: Charge an oversize parcel
  Given a parcel has dimensions 60, 50 and 41 cm
  When the oversize surcharge is calculated
  Then the surcharge is 2.00 JOD
```

### REQ-013: Apply Service Type

- **Input:** service, weight, subtotal
- **Rules:** STANDARD x 1.0; EXPRESS x 1.5, up to 20.0 kg

```gherkin
Scenario: Reject express service for a heavy parcel
  Given a parcel weighs 20.1 kg
  When the clerk selects "EXPRESS"
  Then the request is rejected with "Express service is limited to 20.0 kg"
```

### REQ-014: Calculate Insurance Fee

- **Input:** insured or not, declared value (JOD)
- **Rules:** Value 10.00-100.00: 1.00 JOD; 100.01-1000.00: 2 percent; not insured: 0.00

```gherkin
Scenario: Use the percentage fee above 100.00 JOD
  Given the clerk selects insurance
  And the declared value is 200.00 JOD
  When the insurance fee is calculated
  Then the fee is 4.00 JOD
```

### REQ-015: Apply Loyalty Discount

- **Input:** number of delivered shipments
- **Rules:** 0-4: 0 percent; 5-9: 5 percent; 10 or more: 10 percent

```gherkin
Scenario: Give a discount after five delivered shipments
  Given a customer has 5 delivered shipments
  When the loyalty discount is calculated
  Then the discount is 5 percent
```

### REQ-016: Calculate Shipment Total

- **Input:** all shipment details
- **Rules:** (base + distance + oversize) x service x (1 - discount) + insurance, rounded HALF_UP to 2 decimals

```gherkin
Scenario: Calculate a total that includes every price component
  Given a parcel weighs 5.1 kg and its dimensions total 151 cm
  And the distance is 201 km with "EXPRESS" service
  And the customer has 5 delivered shipments
  And the parcel is insured for 200.00 JOD
  When the total is calculated
  Then the total is 21.10 JOD
```

### REQ-017: Record Payment

- **Input:** tracking number, amount received
- **Rules:** Status CREATED and unpaid; amount from the total up to 100.00 JOD

```gherkin
Scenario: Pay with more than the total
  Given an unpaid shipment has a total of 21.10 JOD
  When the clerk records 25.00 JOD
  Then the payment status becomes "PAID"
  And the change is 3.90 JOD
```

### REQ-018: Track Shipment

- **Input:** tracking number
- **Rules:** PS followed by 6 digits (8 characters)

```gherkin
Scenario: Reject a tracking number that is too short
  Given the clerk is on the tracking screen
  When the clerk enters "PS00001"
  Then the request is rejected with "Invalid tracking number format"
```

### REQ-019: Advance Shipment Status

- **Input:** tracking number
- **Rules:** CREATED to IN_TRANSIT when paid; IN_TRANSIT to OUT_FOR_DELIVERY

```gherkin
Scenario: Prevent dispatch of an unpaid shipment
  Given a shipment is "CREATED" and "UNPAID"
  When the clerk advances its status
  Then the request is rejected with "Shipment must be paid before dispatch"
  And the shipment remains "CREATED"
```

### REQ-020: Confirm Delivery

- **Input:** tracking number, received by
- **Rules:** Status OUT_FOR_DELIVERY; name of 3-50 characters

```gherkin
Scenario: Confirm a delivery
  Given a shipment is "OUT_FOR_DELIVERY"
  When the clerk confirms delivery to "Omar Saleh"
  Then the shipment status becomes "DELIVERED"
  And the delivery time is saved
```

### REQ-021: Record Failed Delivery Attempt

- **Input:** tracking number
- **Rules:** Status OUT_FOR_DELIVERY; attempts 1 and 2 go back to IN_TRANSIT, attempt 3 becomes RETURNED

```gherkin
Scenario: Return the shipment after the third failed attempt
  Given a shipment is "OUT_FOR_DELIVERY" with 2 failed attempts
  When the clerk records another failed attempt
  Then the failed attempts become 3
  And the shipment status becomes "RETURNED"
```

### REQ-022: Generate Period Report

- **Input:** from date, to date
- **Rules:** 1-31 days including both dates; the end date is not in the future; refunds are not revenue

```gherkin
Scenario: Exclude refunded payments from revenue
  Given two payments of 10.00 and 5.00 JOD were recorded on 2026-12-01
  And the 5.00 JOD payment was refunded
  And today is 2026-12-31
  When the clerk generates a report from 2026-12-01 to 2026-12-31
  Then the revenue is 10.00 JOD
```
