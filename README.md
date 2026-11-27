# Automatic Expense Tracker for Android (with Fastify Sync Backend)

An Android expense-tracking application that automatically detects financial transactions from incoming notifications and records them as expenses or income, eliminating manual transaction entry.

---

## Architecture Overview

```
                                      Incoming Notification
                                                │
                                                ▼
                                    [ NotificationListener ]
                                                │
                                                ▼
                                      [ SourceIdentifier ]
                                 (GPay, PhonePe, Bank SMS, etc.)
                                                │
                                                ▼
                                     [ TransactionDetector ]
                            (CONFIRMED, REVIEW_REQUIRED, NOT_A_TRANSACTION)
                                                │
                                                ▼
                                      [ TransactionParser ]
                                (Amount, Currency, Type, Merchant, Ref)
                                                │
                                                ▼
                                    [ TransactionValidator ]
                                 (Category assignment & review flagging)
                                                │
                                                ▼
                                  [ TransactionDeduplicator ]
                               (Ref-ID & Multi-field proximity matching)
                                                │
                                                ▼
                                        [ Room Database ]
                               (Transactions, Sources, Categories)
                                                │
                                                ▼
                                  [ Jetpack Compose Dashboard ]
                                (Summary, Review Queue, Settings)
```

---

## Core Product & Privacy Principles

1. **Local-First Processing**: All notification evaluation and transaction parsing happen entirely on-device. No network access is required for core tracking.
2. **Privacy by Default**:
   - Only recognized financial apps and bank SMS senders are processed.
   - Unrelated notification contents, OTPs, and passwords are never parsed, saved, or logged.
   - Non-transaction messages (e.g. card dispatches, promotional offers) are dropped immediately.
3. **Deterministic & Rule-Based**: Avoids heavy ML/LLM models for transaction parsing. Uses robust regular expressions and structured format validators.
4. **Duplicate Prevention**: Priority-based deduplication using transaction reference IDs (e.g. UPI / UTR) or exact (amount + type + account + time window) matching.
5. **Review Queue**: Ambiguous transactions or transactions from unknown sources are automatically placed into the `Review Queue` for manual user approval.
6. **Backend Synchronization (Fastify)**: Replaced Express with Fastify + TypeScript + Zod. Backend sync is completely decoupled and receives only normalized transaction data.

---

## Directory Structure

```text
tracker/
├── app/
│   ├── src/main/java/com/expensetracker/
│   │   ├── MainActivity.kt                      # Compose entrypoint & Navigation
│   │   ├── domain/model/                        # Domain models (Transaction, NotificationSource)
│   │   ├── notification/
│   │   │   ├── DefaultSources.kt                # Allowlist of packages & bank SMS headers
│   │   │   ├── SourceIdentifier.kt              # App & SMS sender identification
│   │   │   ├── NotificationListener.kt          # Android NotificationListenerService
│   │   │   └── NotificationProcessor.kt         # Async pipeline coordinator
│   │   ├── transaction/
│   │   │   ├── TransactionDetector.kt           # Keyword & context detection engine
│   │   │   ├── TransactionParser.kt             # Amount, merchant, date, ref extraction
│   │   │   ├── TransactionValidator.kt          # Validation & rule-based categorization
│   │   │   └── TransactionDeduplicator.kt       # Duplicate detection engine
│   │   ├── data/
│   │   │   ├── database/                        # Room AppDatabase, DAOs & Entities
│   │   │   └── repository/                      # TransactionRepository
│   │   └── ui/
│   │       ├── dashboard/                       # DashboardScreen & DashboardViewModel
│   │       ├── review/                          # ReviewQueueScreen
│   │       └── settings/                        # SettingsScreen
│   └── src/test/java/com/expensetracker/        # Comprehensive unit & Robolectric tests
└── backend/                                     # Fastify TypeScript synchronization API
    ├── src/
    │   ├── server.ts                            # Fastify server with Zod validation
    │   └── server.test.ts                       # Node test suite
    └── package.json
```

---

## Development & Testing (TDD)

### 1. Running Android Unit Tests
Unit tests cover Source Identification, Transaction Detection, Parsing, Deduplication, Repository operations, and End-to-End Pipeline simulation:

```bash
JAVA_HOME="/opt/homebrew/Cellar/openjdk@21/21.0.12.1/libexec/openjdk.jdk/Contents/Home" ./gradlew testDebugUnitTest
```

### 2. Building Android Debug APK
```bash
JAVA_HOME="/opt/homebrew/Cellar/openjdk@21/21.0.12.1/libexec/openjdk.jdk/Contents/Home" ./gradlew assembleDebug
```
The resulting APK is generated at: `app/build/outputs/apk/debug/app-debug.apk`.

### 3. Running Backend Tests (Fastify)
```bash
cd backend
npm install
npm run build
npm test
```
