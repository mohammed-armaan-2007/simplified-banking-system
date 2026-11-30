# Test Cases Coverage Matrix

All 18 required assessment scenarios are covered by automated JUnit 5 + Spring Boot tests across System 1 and System 2, plus end-to-end live verification.

| # | Scenario | Automated Test Location | Expected Result |
|---|----------|------------------------|-----------------|
| 1 | Successful withdrawal with valid card and PIN | `System2ProcessingTests.testSuccessfulWithdrawalWithValidCardAndPin` | `200 OK`, balance debited |
| 2 | Successful top-up with valid card and PIN | `System2ProcessingTests.testSuccessfulTopupWithValidCardAndPin` | `200 OK`, balance credited |
| 3 | Invalid card number | `System2ProcessingTests.testInvalidCardNumberReturnsNotFound` | `404 Not Found`, `FAILED` recorded |
| 4 | Invalid PIN | `System2ProcessingTests.testInvalidPinReturnsUnauthorized` | `401 Unauthorized`, `FAILED` recorded |
| 5 | Insufficient balance | `System2ProcessingTests.testInsufficientBalanceReturnsBadRequest` | `400 Bad Request`, `FAILED` recorded |
| 6 | Unsupported card range (not starting with 4) | `System1RoutingTests.testUnsupportedCardRangeIsDeclinedWithoutCallingSystem2` | `400 Bad Request`, System 2 not called |
| 7 | Missing card number | `System1RoutingTests` & `System2ProcessingTests` | `400 Bad Request` |
| 8 | Missing PIN | `System1RoutingTests.testMissingRequiredFieldsAndInvalidAmountsAreRejected` | `400 Bad Request` |
| 9 | Missing transaction amount | `System1RoutingTests.testMissingRequiredFieldsAndInvalidAmountsAreRejected` | `400 Bad Request` |
| 10 | Negative transaction amount | `System1RoutingTests` & `System2ProcessingTests` | `400 Bad Request` |
| 11 | Zero transaction amount | `System1RoutingTests` & `System2ProcessingTests` | `400 Bad Request` |
| 12 | Invalid transaction type | `System1RoutingTests` & `System2ProcessingTests` | `400 Bad Request` |
| 13 | Super Admin can view all transactions | `System2ProcessingTests.testSuperAdminCanViewAllTransactionsAndDashboard` | `200 OK`, returns all customers' transactions |
| 14 | Customer views only own transaction history | `System2ProcessingTests.testCustomerCanViewBalanceAndOnlyOwnTransactions` | `200 OK`, strictly filtered to logged-in customer |
| 15 | Customer can view their balance | `System2ProcessingTests.testCustomerCanViewBalanceAndOnlyOwnTransactions` | `200 OK`, returns customer's balance |
| 16 | Customer can perform a top-up | `System1RoutingTests` + `System2ProcessingTests` + End-to-End check | `200 OK` via `POST /transaction` -> `POST /process` |
| 17 | Customer cannot access Super Admin APIs | `System2ProcessingTests.testCustomerCannotAccessSuperAdminApis` | `403 Forbidden` |
| 18 | System 1 communicates with System 2 | `System1RoutingTests.testHttpGatewayClientSendsExactJsonPayloadToSystem2ProcessEndpoint` + End-to-End live check | HTTP REST `POST /process` round-trip succeeds |

