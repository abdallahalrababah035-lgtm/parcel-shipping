# Handoff report

State of the application on 2026-12-25, before the academic testing phase.

## Verified

| Check | Where | Result |
|---|---|---|
| `mvn clean package` | Windows 11, JDK 21.0.13.1, Maven 3.10.3 | BUILD SUCCESS |
| 14 JUnit smoke tests | Windows 11 | 14 passed |
| Data kept after a restart | Windows 11 | Passed |
| 8 manual workflows (below) | Windows 11 | 8 passed |
| 94 extra checks of the rules and forbidden status changes | Linux | 94 passed |

Manual workflows: duplicate phone, search and update, shipment price, edit and recalculate, dispatch
before payment, deactivation with an active shipment, payment with cancellation and refund, and return
after three failed attempts. No defect was found.

The smoke tests are not the academic tests. No final coverage percentage has been measured yet.

## Known limitations

- One user and no login.
- Cash only, paid in full.
- The clerk types the distance.
- Prices and limits change in the code. A limit that is also in `schema.sql` must change there too.
- Names are checked by length only, so digits are accepted.
- Search ignores letter case for English letters only.
- `parcels.db` is created in the folder where the application starts.

Not implemented on purpose: online or partial payment, maps, SMS or email, drivers and branches, labels
and barcodes.

## Notes for the testing phase

- Each requirement needs four tables: EP, 2-value BVA, statement coverage and branch coverage (88 tables).
- 2-value BVA means the boundary and its nearest value outside the partition (course slides, chapter 4,
  slides 33-34). For weight: 0.0, 0.1, 30.0 and 30.1.
- REQ-019 has no numeric input, so apply BVA to the tracking number length: 7, 8 and 9 characters.
- Use one invalid value in each EP test case (chapter 4, slide 25).
- Report the coverage of the logic as "Business Logic Coverage". Screens are not part of it.
- Fix the `Clock` in tests that depend on the date.
- Use `@TempDir` for database tests and close the database after each test.

## Files for the next conversation

The project ZIP, the project description, the chapter 4 slides and this report.
