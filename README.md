# FinVault

**A Java banking simulator that shows what happens when a transfer fails halfway through.**

FinVault exposes eight REST endpoints for customer registration, accounts, deposits, withdrawals, transfers, balances and transaction history. Each transfer writes two ledger entries with one shared reference ID. If the recipient cannot accept the credit, Spring rolls back the sender's debit and the ledger changes together.

**Java 17 · Spring Boot 4.2.1 · Spring Data JPA · H2 / MySQL · Maven · JUnit**

## A ₹250 transfer

| Account | Before | Ledger entry | After |
|---|---:|---:|---:|
| Alice | ₹1,000.00 | −₹250.00 | ₹750.00 |
| Bob | ₹0.00 | +₹250.00 | ₹250.00 |
| **Total** | **₹1,000.00** | **₹0.00** | **₹1,000.00** |

Try withdrawing ₹300 from Bob's account next. The API returns HTTP 400 and leaves his ₹250 balance unchanged.

## Run locally

Install Git and JDK 17 or 21. The Maven wrapper downloads the build tools on first use. The default H2 database starts empty and resets when the app stops.

~~~sh
git clone https://github.com/rahulsingh-csit/FinVault.git
cd FinVault
~~~

**Windows PowerShell**

~~~powershell
.\mvnw.cmd clean test
.\mvnw.cmd spring-boot:run
~~~

**Linux or macOS**

~~~sh
sh mvnw clean test
sh mvnw spring-boot:run
~~~

Open [Swagger UI](http://127.0.0.1:8080/swagger-ui/index.html) or inspect the [OpenAPI specification](http://127.0.0.1:8080/v3/api-docs). To run the transfer automatically, open another PowerShell terminal in the project folder and run `.\demo.ps1`.

## How transfers work

1. [BankController](src/main/java/in/finvault/BankController.java) validates the account IDs and rejects amounts with more than two decimal places.
2. [BankService](src/main/java/in/finvault/BankService.java) rejects self-transfers and locks both accounts in ascending ID order. Requests in opposite directions therefore acquire the same locks in the same order.
3. [Account](src/main/java/in/finvault/Account.java) uses `BigDecimal` to enforce balance limits. The service records the debit and credit under a shared UUID.
4. Spring commits both changes in one transaction. An unchecked exception rolls back the changes.

### Why the rollback test matters

A withdrawal with insufficient funds fails before any money moves. To test a failure **after the debit**, [BankTest](src/test/java/in/finvault/BankTest.java) fills the recipient account to its maximum and attempts to transfer one more rupee. It checks that the sender keeps the original balance and has no extra ledger entry.

## API reference

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/customers` | Register a customer with a unique email |
| POST | `/api/accounts` | Open a zero-balance account |
| GET | `/api/accounts/{id}` | Read the account and owner ID |
| POST | `/api/accounts/deposit` | Credit an account |
| POST | `/api/accounts/withdraw` | Debit an account |
| POST | `/api/accounts/transfer` | Transfer funds and return a reference ID |
| GET | `/api/accounts/{id}/balance` | Check the current balance |
| GET | `/api/accounts/{id}/transactions` | List entries newest first |

## Try the API in Swagger

Expand the endpoint in Swagger, choose Try it out, replace the request body, then Execute. Write down every returned id. These examples assume a fresh H2 run. Replace sample IDs with the returned values if they differ.

| Step | Endpoint | Request or expected result |
|---|---|---|
|1|POST /api/customers|{"name":"Alice","email":"alice@example.org"}|
|2|POST /api/customers|{"name":"Bob","email":"bob@example.org"}|
|3|POST /api/accounts|{"customerId":1}|
|4|POST /api/accounts|{"customerId":2}|
|5|POST /api/accounts/deposit|{"accountId":1,"amount":1000}|
|6|POST /api/accounts/transfer|{"fromAccountId":1,"toAccountId":2,"amount":250}|
|7|GET /api/accounts/1|Alice has 750|
|8|GET /api/accounts/2/balance|Bob has 250|
|9|GET /api/accounts/1/transactions|Find the negative 250 entry|
|10|GET /api/accounts/2/transactions|Find the matching referenceId with positive 250|
|11|POST /api/accounts/withdraw|{"accountId":2,"amount":300}|
|12|GET /api/accounts/2/balance|After HTTP 400 Bob still has 250|

For a repeatable demo open demo.ps1, review it and run .\demo.ps1 in a second PowerShell terminal. Each run creates new fictional customers. If scripts are blocked, use Swagger instead.

## Persist data with MySQL

Install MySQL Community Server locally and start it. Workbench is an optional SQL client. With a local admin account run the following once on a development machine. Replace the password placeholder with a unique local password.

    CREATE DATABASE finvault;
    CREATE USER 'finvault_app'@'localhost' IDENTIFIED BY 'REPLACE_WITH_LOCAL_PASSWORD';
    GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES
      ON finvault.* TO 'finvault_app'@'localhost';

Stop the H2 server. Check that application-mysql.properties is in src/main/resources. In the same PowerShell terminal run

    $env:DB_USER = 'finvault_app'
    $env:DB_PASSWORD = (Get-Credential -UserName finvault_app -Message 'Local MySQL password').GetNetworkCredential().Password
    .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=mysql"

Enter the password you chose. Repeat the demo. Restart with the same MySQL command and fetch the account again. H2 data does not migrate. Check the records in MySQL with

    USE finvault;
    SELECT id, balance FROM account;
    SELECT id, kind, delta FROM ledger_entry ORDER BY id DESC;

After stopping the server run Remove-Item Env:DB_PASSWORD. Do not commit credentials. The update setting is for local practice. Use migrations before deploying any real application.

## Troubleshooting

- No javac or wrong version. Run Get-Command java,javac and check JAVA_HOME points to the JDK directory above bin. Reopen VS Code after changing environment variables.
- Wrapper missing. Run Get-ChildItem -Force and open the folder with pom.xml and .mvn. Extract the archive first.
- Port occupied. Stop the previous server or run .\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081" and change the browser port too.
- HTTP 409. Use a fresh email address. HTTP 404 on an account usually means the wrong ID or a restarted H2 database.
- MySQL connection refused. Check the MySQL service and port 3306. For access denied, check the local user, password and database grants.

## Scope

This is a local learning project. Use fictional data and keep the server bound to localhost. Authentication, access control and protection against duplicate retries are outside the current scope. Repeating a successful transfer creates a new transfer.

Built by [Rahul Singh](https://github.com/rahulsingh-csit).
