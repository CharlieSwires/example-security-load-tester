# Example Security Load Tester

A Java 17 Swing load generator with virtual users, ramp-up, global requests-per-
second cap, think time, optional session login, live statistics and CSV/HTML
report export.

HTTP `429 Too Many Requests` responses are counted separately as
**Throttled**, rather than being mixed with other HTTP or transport failures.
This includes throttling during the optional login/setup request; login
responses are included in the request totals and latency statistics.
This makes the program useful for verifying that application protection starts
rejecting an abusive source while the service remains healthy for other
clients.

The default scenario is deliberately safe: five users, ten requests per second,
60 seconds and `GET /health` only. Multiple GET paths may be comma-separated.
Use a dedicated non-MFA test account for authenticated paths.

```bash
mvn clean package
java -jar target/example-security-load-tester-1.1.1.jar
```

The application asks for explicit authorisation and an additional confirmation
above 50 users or 100 requests per second. It never invokes password reset,
email verification, Authy, Twilio or data-changing endpoints.

## Testing throttling and friendly-client responsiveness

Run the authorised load generator above the application's configured rate and
confirm that the `Throttled (HTTP 429)` count increases while other HTTP and
transport failures remain zero.

To test isolation properly, run a friendly probe from another public IP while
the load test is active. Two laptops on the same home router usually share one
public IPv4 address and will be treated as the same client. Use a phone hotspot,
an authorised remote VM or another external location for the friendly probe.

This tool is bounded application testing, not a volumetric DDoS generator. Stop
the test if 5xx responses, transport errors, unexpected latency or provider
alarms appear.

