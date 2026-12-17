# Unified Product Migration — Gatling Load Test

A [Gatling](https://gatling.io/) (Java DSL, v3.13.5) script that starts unified-product
(bundle) migrations by calling the migration API on staging, once per row of test data
in a CSV file. Use it to smoke-test the migration endpoint with one account, or to start
migrations for many accounts in bulk / under load.

> ⚠️ **This is not a dry run.** Every virtual user fires a real
> `POST /bundle/v1/migrations` request that starts an actual migration on staging.
> Double-check the CSV data and the target environment before running it — and never
> point it at production without explicit approval.

---

## What the script does

The only simulation that Maven compiles and runs is
`src/test/java/com/freshworks/Main.java` (class `com.freshworks.Main`,
scenario name: *"POST API with Dynamic Data"*). One run does the following:

1. **Loads test data** — a CSV feeder reads `src/test/resources/data/bundle.csv`
   in `queue()` mode: rows are consumed in file order, one row per virtual user,
   and a row is never reused within a run.
2. **Injects virtual users** — by default `atOnceUsers(1)`: a single user, all at once.
   So out of the box this is a 1-request smoke test, not a load test (see
   [Scaling the load](#scaling-the-load)).
3. **Each user sends one request:**

   ```http
   POST https://staging.freshreportsdev.com/bundle/v1/migrations
   Content-Type: application/json
   Accept: application/json
   buName: support360
   auth: <hardcoded JWT — see Before you run>

   {
     "organizationId": "<organizationId from CSV>",
     "bundleId":       "<bundleId from CSV>",
     "accountId":      "<accountId from CSV>",
     "appName":        "<appName from CSV>"
   }
   ```

   The `#{...}` placeholders in the request body are filled from the CSV row that
   user was fed.
4. **Validates the response** — the request (named `Start migration` in reports)
   passes only if the HTTP status is **202 Accepted**. Any other status is marked
   `KO` in the report. The response body is saved and printed to the console as
   `Response: ...`, which is the easiest way to see the migration ID / error the
   API returned.

### Project layout

| File | Purpose |
|---|---|
| `src/test/java/com/freshworks/Main.java` | The simulation — endpoint, headers, body, checks, load injection. This is the file you edit. |
| `src/test/resources/data/bundle.csv` | **Active feeder file** (header + 5 data rows). One row = one migration. |
| `src/test/resources/data/bundle_10000.csv` | Larger dataset (~9,900 rows), **not used by default** — see [Scaling the load](#scaling-the-load). |
| `src/test/resources/data/bundle_sample.csv` | Single-row sample showing the expected CSV format. |
| `src/test/resources/logback-test.xml` | Logging config; enables DEBUG logging of full HTTP requests/responses (`io.gatling.http.engine.response`). |
| `pom.xml` | Gatling 3.13.5 dependencies and `gatling-maven-plugin` 4.21.0. |
| `src/test/resources/CloneApi.java`, `src/test/resources/migrationApi.java` | Old/experimental copies kept for reference. They live under `resources/`, so Maven does **not** compile or run them. Ignore them — edit `Main.java` instead. |

CSV format (header row is required and must keep these exact column names):

```csv
organizationId,bundleId,accountId,appName
221838474332184575,221838474554482691,11010124246,freshdesk
```

---

## Prerequisites

- **JDK 13 or newer** — `pom.xml` compiles to Java 13 and IntelliJ is configured
  for JDK 13. A current LTS (17 or 21) works fine.
- **Apache Maven 3.x** on your `PATH`.
- **Network access to staging** — the machine must be able to reach
  `https://staging.freshreportsdev.com` (connect to the office network / VPN if
  requests time out).
- **A valid `auth` token** for staging (see below).

Verify your setup:

```bash
java -version
mvn -version
```

If Maven complains that `JAVA_HOME is not defined correctly`, `JAVA_HOME` is unset
or — commonly on macOS — still points at a JDK that was deleted/replaced. Note that
`java` working in your terminal does **not** mean `JAVA_HOME` is right: `java`
resolves via `PATH`, Maven uses `JAVA_HOME`, and `JAVA_HOME` must point at the JDK's
`Contents/Home` directory, not the `java` binary. Point it at an installed JDK:

```bash
ls /Library/Java/JavaVirtualMachines/              # see which JDKs actually exist
export JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-25.jdk/Contents/Home
export PATH="$JAVA_HOME/bin:$PATH"
mvn -version   # should now print Maven + the Java version above
```

Make it permanent by putting the same `export JAVA_HOME=...` line in `~/.zshenv`
(or `~/.zshrc`) — and check there for a stale line pointing at an old JDK, which
will override everything else in every new terminal. An already-open terminal
won't pick the file change up automatically; run `source ~/.zshenv` or open a
new terminal.

## Before you run

1. **Check the `auth` header.** `Main.java` sends a JWT in the `auth` header that is
   hardcoded in the source. If the API returns `401`/`403`, that token has expired or
   is for the wrong account — replace the value of `.header("auth", "...")` in
   `Main.java` with a fresh staging token.
   > 🔒 Treat this token like a password: don't paste it into tickets/chats, and
   > ideally don't commit a live token to git.
2. **Check the data.** Open `src/test/resources/data/bundle.csv` and confirm every
   row is an account you actually want to migrate. Remember: **one row = one real
   migration started**.
3. **Check the target.** The base URL is hardcoded in `Main.java`:
   `https://staging.freshreportsdev.com`. Change `.baseUrl(...)` there only if you
   intend to run against a different environment.

## How to run

From a terminal, in this project's root directory (the one containing `pom.xml`):

```bash
cd unified-product-migration
mvn test-compile gatling:test -Dgatling.simulationClass=com.freshworks.Main
```

- `mvn gatling:test` on its own also works (there is only one simulation), but the
  explicit `-Dgatling.simulationClass=com.freshworks.Main` form is recommended — it
  keeps working if more simulations are added later, instead of stopping to ask
  which one to run.
- **From IntelliJ IDEA:** open the Maven tool window → `Plugins` → `gatling` →
  double-click `gatling:test`. (You can't run `Main` directly as a Java application —
  a Gatling `Simulation` has no `main` method and must be launched by the Gatling
  engine via Maven.)

With the default settings the run finishes in a few seconds: 1 user, 1 request,
using the **first data row** of `bundle.csv`.

### Reading the results

- **Console:** you'll see Gatling's live stats table (`Requests`, `OK`/`KO`,
  response times), one `Response: ...` line per request with the raw API response
  body, and a final summary. `OK` means the API returned 202.
- **HTML report:** generated at the end of every run under

  ```
  target/gatling/main-<timestamp>/index.html
  ```

  Open the latest one in a browser (macOS):

  ```bash
  open target/gatling/main-*/index.html
  ```

  It contains request counts, OK/KO breakdown, response-time percentiles and
  graphs for the `Start migration` request. The raw `simulation.log` in the same
  folder has per-request details if you need to dig into a failure.
- Because request/response DEBUG logging is on (see `logback-test.xml`), full
  request and response payloads also appear in the console output — handy when a
  request goes `KO`.

## Scaling the load

Load is controlled in the `setUp(...)` block at the bottom of `Main.java`. Note the
feeder constraint first: with `queue()` mode, **you cannot inject more users than
there are data rows** — once the CSV is exhausted, additional users fail
immediately. `bundle.csv` currently has 5 data rows.

**More users at once** — e.g. 100 simultaneous migrations (needs ≥ 100 CSV rows):

```java
setUp(
        scn.injectOpen(atOnceUsers(100))
).protocols(httpProtocol);
```

**Steady rate** — the file already contains this as a commented-out alternative
(2 users/sec for 60 s = 120 users, so ≥ 120 CSV rows):

```java
setUp(
        scn.injectOpen(constantUsersPerSec(2).during(60))
).protocols(httpProtocol);
```

Uncomment one block at a time — only one `setUp(...)` block should be active.

**Using the large dataset:** to run against the ~9,900-row file, either overwrite
the active feeder with it:

```bash
cp src/test/resources/data/bundle_10000.csv src/test/resources/data/bundle.csv
```

or change the feeder path in `Main.java` to `csv("data/bundle_10000.csv")`.

> Re-running the same rows re-triggers migrations for accounts that may already be
> migrated. If you need more users than unique rows, `.circular()` instead of
> `.queue()` reuses rows — only do that if duplicate migrations for the same
> account are safe/expected.

## Configuration quick reference

All of these are edited directly in `src/test/java/com/freshworks/Main.java`:

| Setting | Current value |
|---|---|
| Base URL | `https://staging.freshreportsdev.com` |
| Endpoint | `POST /bundle/v1/migrations` |
| Expected status | `202` |
| Headers | `auth: <JWT>`, `buName: support360`, `Accept: application/json`, `Content-Type: application/json` |
| Feeder file / mode | `data/bundle.csv`, `queue()` (in-order, no reuse) |
| Load (active) | `atOnceUsers(1)` |
| Load (commented alternative) | `constantUsersPerSec(2).during(60)` |

## Troubleshooting

| Symptom | Likely cause & fix |
|---|---|
| `JAVA_HOME is not defined correctly` / `Unable to locate a Java Runtime` | JDK not installed or `JAVA_HOME` unset — install JDK 13+ and set `JAVA_HOME` (see Prerequisites). |
| All requests `KO`, status `401`/`403` | Expired/wrong `auth` JWT — replace the token in `Main.java`. |
| Requests `KO` with a non-202 status | Check the printed `Response: ...` body and the HTML report for the API's error; often bad/duplicate data in the CSV row. |
| Users fail instantly, feeder/`Queue is empty` style errors | More users injected than CSV data rows — add rows, use `bundle_10000.csv`, or lower the user count. |
| Connection timeouts / unknown host | Not on the office network/VPN, or staging is down — verify `staging.freshreportsdev.com` is reachable. |
| Gatling asks which simulation to run / "more than one simulation" error | Pass `-Dgatling.simulationClass=com.freshworks.Main` as shown above. |
| Report not generated | Reports are only written on a completed run; check `target/gatling/` and re-run — also confirm the run wasn't killed mid-way. |
