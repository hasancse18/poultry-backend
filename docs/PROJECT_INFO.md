# PoultrySaas — Poultry Dealer-Farmer SaaS Backend

Project documentation and structure reference.

- Artifact: `com.poultrysaas:poultrysaas:0.0.1-SNAPSHOT`
- Language: Java 21
- Framework: Spring Boot 3.5.16 (Web, Data JPA, Validation, Security)
- Database: PostgreSQL 15 (migrations via Flyway)
- Auth: JWT (jjwt 0.12.6), BCrypt password encoding
- Build: Gradle 8.14.3 (no wrapper committed for runtime; `gradlew` scripts exist)

---

## 1. Project Structure

```
/workspace
├── build.gradle                # Gradle build: plugins, deps, toolchain
├── settings.gradle             # rootProject.name = 'poultrysaas'
├── gradle.properties
├── gradlew / gradlew.bat
├── src/main/java/com/poultrysaas
│   ├── PoultrySaasApplication.java
│   ├── auth                     # login, JWT issuance, /me
│   │   ├── controller
│   │   ├── dto
│   │   └── service
│   ├── batch                    # farmer batches + daily records
│   ├── broker                   # brokers, sales, payments, ledger
│   ├── common                   # audit, config, response, exception, security, util
│   │   ├── audit
│   │   ├── config
│   │   ├── controller           # /api/v1/test probe
│   │   ├── entity
│   │   ├── exception            # GlobalExceptionHandler + typed exceptions
│   │   ├── response             # ApiResponse<T> envelope, paging
│   │   ├── security             # JWT filter, AuthorizationService, tenant access
│   │   ├── service
│   │   └── util
│   ├── dealer                    # dealer CRUD
│   ├── farmer                    # farmer CRUD + ledger/statement/outstanding
│   ├── inventory                 # stock points, purchase/transfer/adjust/return
│   ├── ledger                    # farmer ledger entries
│   ├── organization              # multi-tenant organizations
│   ├── payment                   # farmer payments + reversal
│   ├── product / productcategory
│   ├── returns                   # farmer returns (approve/reject/cancel/complete/reverse)
│   ├── reversal                  # TransactionReversal audit records + document types
│   ├── salelot                   # sale lots + reversal
│   ├── user                      # users, roles, password change
│   └── voucher                   # vouchers (farmer <-> dealer) + reversal
│       ├── controller / dto / entity / mapper / repository / service
├── src/main/resources
│   ├── application.yml
│   └── db/migration              # Flyway scripts V1..V16
└── src/test/java/com/poultrysaas
    ├── PoultrySaasApplicationTests     # context loads + migration count (16)
    ├── audit / auth / batch / broker / common / dealer / farmer
    ├── inventory / organization / payment / product / productcategory
    ├── returns / salelot / scoping / security / voucher
```

Each feature module follows the same layered layout:
`controller → service → repository → entity + dto + mapper`.

**File counts:** 208 main Java files, 36 test Java files.

### 1.1 Test suite (32 suites / 211 tests, all GREEN)

| Suite | Tests | Purpose |
| --- | --- | --- |
| PoultrySaasApplicationTests | 3 | context load, Flyway applied (16), entity-schema validation |
| auth.AuthIntegrationTest | 6 | login, JWT, /me |
| auth.SecurityIntegrationTest | 5 | endpoint authorization |
| batch.BatchIntegrationTest | 9 | batches + daily records |
| broker.BrokerIntegrationTest | 10 | broker CRUD, sales, ledger, payments |
| broker.BrokerReversalIntegrationTest | 6 | sale/payment reversal, re-sell, double-reversal |
| common.FinancialConsistencyIntegrationTest | 2 | ledger math consistency |
| common.IdempotencyIntegrationTest | 4 | idempotency keys |
| common.ReversalConcurrencyIntegrationTest | 1 | exactly-one-success concurrent reversal |
| common.exception.GlobalExceptionHandlerTest | 13 | error envelope mapping |
| common.security.JwtServiceTest / PasswordEncoderTest | 9 | token & hashing units |
| dealer.DealerIntegrationTest | 13 | dealer CRUD, stock, tenant scoping |
| farmer.FarmerIntegrationTest | 10 | farmer CRUD |
| inventory.InventoryConcurrencyTest / IntegrationTest | 23 | stock concurrency + CRUD |
| organization.* | 16 | org types, tenant isolation |
| payment.FarmerPaymentIntegrationTest / PaymentReversalIntegrationTest | 10 | payments + reversal |
| product / productcategory | 17 | CRUD |
| returns.ReturnIntegrationTest / ReturnReversalIntegrationTest | 12 | lifecycle + reversal |
| salelot.SaleLotIntegrationTest / SaleLotReversalIntegrationTest | 17 | sale lots + reversal |
| scoping.UserScopingTest / security.TenantBypassTest | 9 | data scoping, tenant bypass |
| voucher.VoucherFlowIntegrationTest / VoucherReversalIntegrationTest | 13 | voucher lifecycle + reversal |

---

## 2. Database Schema (Flyway migrations V1..V16)

| Migration | Contents |
| --- | --- |
| V1 | organizations |
| V2 | roles, users |
| V3 | dealers |
| V4 | farmers |
| V5 | products |
| V6 | inventory (stock points: COMPANY/DEALER, inventory, inventory_transactions) |
| V7 | vouchers + voucher_items |
| V8 | ledger_entries (farmer ledger) |
| V9 | payments |
| V10 | phase-3 performance indexes |
| V11 | organization_type |
| V12 | phase-5a batches + daily_records |
| V13 | voucher_items audit columns |
| V14 | phase-5b poultry sales, brokers, returns |
| V15 | phase-6 reversals + idempotency hardening (`transaction_reversals`, unique backstop) |
| V16 | phase-6 reversals for sale lots / returns / broker sales / broker payments |

Key integrity constraints introduced in Phase 6:

- `transaction_reversals` has a UNIQUE constraint on `(document_type, original_document_id)` — the double-reversal backstop.
- `sale_lots`, `return_requests`, `broker_sales`, `broker_payments` carry `reversal_of_id` self-FKs + `reversal_reason`, `reversed_at`, `reversed_by`.
- `uk_broker_sales_sale_lot_active` partial unique index on `broker_sales(sale_lot_id)` WHERE `reversal_of_id IS NULL AND reversed_at IS NULL` — a reversed lot becomes re-sellable, but an active sale stays unique per lot.
- `ck_ledger_reference` / `ck_broker_ledger_reference` allow only exact compensating entry pairs (e.g. DEBIT + sale_lot_id, CREDIT + sale_id).
- `ck_broker_payments_status`: POSTED/REVERSED. Reference CHECK relaxed so a reversal payment may be created without a reference number.

---

## 3. API Reference

Base path `/api/v1`. Response envelope: `ApiResponse<T>` `{ status, code, message, data, timestamp }`. Errors: `{ status, code, message, ... }` with HTTP statuses — 400 BUSINESS_ERROR / INVALID_VOUCHER / INVALID_PAYMENT, 404 NOT_FOUND, 409 INSUFFICIENT_STOCK, 401/403 for security.

### Auth
| Method | Path | Notes |
| --- | --- | --- |
| POST | /auth/login | returns JWT |
| GET | /auth/me | current principal |

### Organizations
| Method | Path |
| --- | --- |
| POST / GET | /organizations |
| GET / PUT / DELETE | /organizations/{id} |

### Dealers / Farmers / Users / Products / Product Categories
| Method | Path |
| --- | --- |
| POST / GET | /dealers, /farmers, /users, /products, /product-categories |
| GET / PUT / DELETE | /{base}/{id} |
| PUT | /users/{id}/password |

### Batches
| Method | Path |
| --- | --- |
| POST / GET | /batches |
| GET / PUT | /batches/{id} |
| POST / GET | /batches/{id}/entries |
| PUT | /batches/{id}/entries/{entryId} |

### Vouchers
| Method | Path |
| --- | --- |
| POST / GET | /vouchers |
| GET | /vouchers/{id} |
| POST | /vouchers/{id}/reverse |

### Farmer Ledger
| Method | Path |
| --- | --- |
| GET | /farmers/{farmerId}/ledger |
| GET | /farmers/{farmerId}/statement |
| GET | /farmers/{farmerId}/outstanding |

### Farmer Payments
| Method | Path |
| --- | --- |
| POST | /farmers/{farmerId}/payments |
| POST | /farmers/{farmerId}/payments/{paymentId}/reverse |
| GET | /farmers/{farmerId}/payments |

### Sale Lots
| Method | Path |
| --- | --- |
| POST / GET | /sale-lots |
| GET | /sale-lots/{id} |
| POST | /sale-lots/{id}/reverse |

### Returns
| Method | Path |
| --- | --- |
| POST / GET | /returns |
| GET | /returns/{id} |
| POST | /returns/{id}/approve, /reject, /cancel, /complete, /reverse |

### Brokers
| Method | Path |
| --- | --- |
| POST / GET | /brokers |
| GET / PUT / DELETE | /brokers/{id} |
| POST | /brokers/{id}/sales |
| GET | /brokers/{id}/purchases |
| POST | /brokers/{id}/sales/{saleId}/reverse |
| GET | /brokers/{id}/ledger, /statement, /outstanding |
| POST | /brokers/{id}/payments |
| GET | /brokers/{id}/payments |
| POST | /brokers/{id}/payments/{paymentId}/reverse |

### Inventory
| Method | Path |
| --- | --- |
| GET | /inventory, /inventory/{id} |
| POST | /inventory/purchase, /transfer, /adjustment, /return |
| GET | /inventory/transactions, /inventory/transactions/{id} |

### Probe
| GET | /api/v1/test |

---

## 4. Domain Rules

- **Multi-tenancy:** every business row carries `organization_id`; all queries scope by the current tenant; cross-tenant access returns 404.
- **Farmer ledger:** entries are DEBIT (farmer owes / voucher credit) or CREDIT (sale lot, return). Outstanding = DEBIT − CREDIT, always recomputed from the ledger.
- **Broker ledger:** sale → DEBIT, payment → CREDIT; outstanding = DEBIT − CREDIT.
- **Reversal model:** a posted document is never mutated or deleted. Corrections create a NEW compensating document with status `REVERSED`, linked to the original via `reversal_of_id`, and record a `transaction_reversals` row storing reason, acting user, and timestamp. Originals stay in history marked `REVERSED`.
  - Voucher reversal → farmer DEBIT (undo voucher credit) + dealer stock rollback.
  - Farmer payment reversal → farmer CREDIT (undo payment DEBIT).
  - Sale-lot reversal → restore batch quantity; DEALER → farmer DEBIT (EXTERNAL: batch only).
  - Return reversal → dealer stock decrease (REVERSAL inventory tx, 409 if consumed) + farmer DEBIT.
  - Broker-sale reversal → lot back to AVAILABLE + broker CREDIT (re-sellable).
  - Broker-payment reversal → broker DEBIT.
- **Double-reversal prevention:** friendly 400 via `existsByDocumentTypeAndOriginalDocumentId` plus the DB UNIQUE backstop; concurrent reversals resolve to exactly one success.
- **Idempotency:** voucher/payment POSTs accept an idempotency key to prevent duplicate posting.

---

## 5. Build & Run

```bash
export JAVA_HOME=/tmp/opencode/jdk-21.0.12+8
export PATH=$JAVA_HOME/bin:$PATH
export GRADLE_OPTS="-Dorg.gradle.jvmargs=-Xmx1024m"

gradle compileJava compileTestJava        # compile
gradle test --console=plain --no-daemon   # full suite (211 tests)
gradle bootRun                            # run server (port 8080)
```

Environment configuration (`application.yml`): `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` (default `poultry` / `poultry_pass`), `JWT_SECRET`, `JWT_EXPIRATION_MS`, `JWT_ISSUER`, `BOOTSTRAP_ADMIN_USERNAME`, `BOOTSTRAP_ADMIN_PASSWORD`, `SERVER_PORT`.

---

## 6. Recent Phase: 6 — Financial Integrity & Reversal Rules

All four remaining posted financial document types are now immutable and reversible only via linked compensating reversals, in addition to the voucher/payment reversals from earlier in the phase. Status: **GREEN** (32 suites / 211 tests, 0 failures).

- Scope decision: reversal added to sale lots, returns, broker sales, and broker payments (user-selected "All four").
- New schema: V16 (see section 2).
- New services: `SaleLotService.reverse`, `ReturnService.reverse`, `BrokerService.reverseSale` / `reversePayment`; `LedgerService.recordSaleLotReversalDebit` / `recordReturnReversalDebit`; `InventoryService.deductReturnedStock`.
- New tests: `SaleLotReversalIntegrationTest` (6), `ReturnReversalIntegrationTest` (5), `BrokerReversalIntegrationTest` (6).
