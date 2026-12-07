# transfer-market-microservices

A football transfer market built as three small Spring Boot 4 services (Java 25): **teams**,
**players** and **transfers**. The transfer service prices a transfer and moves a player between
teams by calling the other two services over HTTP.

The interesting part is that last sentence. Splitting a write across services means there is no
single transaction to lean on, so the order of operations, the failure handling and the tests that
prove it are what this project is about.

| Service | Port | Responsibility |
|---|---|---|
| `team-service` | 8081 | Teams and the commission each one takes when it sells a player |
| `player-service` | 8082 | Players and the team each one currently plays for |
| `transfer-service` | 8083 | Creates transfers, prices them, moves the player; keeps the history |

Each service has its own in-memory H2 database and its own contract in
`src/main/resources/rest-api.yaml`. The controller interfaces and the request/response records are
**generated from that file** by the OpenAPI generator, so the spec cannot drift from the code.

## Run it

```bash
./mvnw -DskipTests package
java -jar team-service/target/team-service-1.0.0.jar &
java -jar player-service/target/player-service-1.0.0.jar &
java -jar transfer-service/target/transfer-service-1.0.0.jar &
```

The transfer service finds the others at `TEAM_SERVICE_URL` / `PLAYER_SERVICE_URL`
(defaults `http://localhost:8081` and `:8082`).

```bash
J='Content-Type: application/json'
curl -X POST localhost:8081/team   -H "$J" -d '{"name":"Reds","teamCommissionPercentage":10}'
curl -X POST localhost:8081/team   -H "$J" -d '{"name":"Blues","teamCommissionPercentage":5}'
curl -X POST localhost:8082/player -H "$J" -d '{"teamId":1,"firstName":"Ada","lastName":"Lovelace","birthDate":"1995-05-05","careerStart":"2013-01-01"}'

curl -X POST localhost:8083/transfer -H "$J" -d '{"playerId":1,"teamIdFrom":1,"teamIdTo":2,"transferDate":"2025-01-01"}'
# {"id":1,"playerId":1,"teamIdFrom":1,"teamIdTo":2,"transferFee":546206.89,"transferDate":"2025-01-01"}

curl localhost:8082/player/1             # now plays for team 2
curl localhost:8083/transfer/player/1    # [{"teamId":2,"teamName":"Blues","transferDate":"2025-01-01"}]
```

## API

| Service | Endpoints |
|---|---|
| team | `POST /team`, `GET/PUT/DELETE /team/{id}` |
| player | `GET /player`, `POST /player`, `GET/PUT/DELETE /player/{id}` |
| transfer | `POST /transfer`, `GET /transfer/{id}`, `GET /transfer/player/{id}` |

`PUT` changes only the fields present in the body. Errors share one body,
`{"message": "...", "details": ["field: problem"]}`, with `400` for invalid input, `404` for a
missing resource, `409` when the player does not play for the source team, and `502` when a service
this one depends on is down or answers with an error.

## How a transfer works

The fee is `months of experience x 100,000 / age in years`, plus the commission percentage of the
**selling** team. A transfer is accepted only if:

- the source and destination teams differ and both exist,
- the player exists and currently plays for the source team,
- the player is at least one year old on the transfer date (the formula divides by age) and has not
  yet "started" their career after it.

## Design notes

- **No distributed transaction, so the order is deliberate.** Everything is validated first, the
  transfer is then written to the local database, and the call that moves the player is **last**. If
  that call fails, the exception rolls the local write back, so a failed transfer leaves no row
  behind (`TransferApiPostgresTest` checks this against a real database; removing `@Transactional`
  makes it fail). An earlier version updated the player first and saved the transfer second, so a
  failed save left a moved player with no record. What remains is a failure *after* the player
  service answered but *before* the local commit; closing that gap properly takes an outbox or a
  saga, which this project does not implement.
- **Remote failures are translated, not leaked.** A `404` from the player or team service becomes a
  `404` here; a timeout, connection error or `5xx` becomes `502`. Calls have a 2 s connect and 5 s
  read timeout so a dead service cannot hang request threads.
- **History survives a deleted team**: it shows `Unknown team (id)` instead of failing, and each
  team is looked up once per request rather than once per transfer.
- **Contract first**: the OpenAPI file declares required fields and ranges, and the generated
  Bean Validation turns violations into `400` with per-field details through one
  `@RestControllerAdvice` per service.
- **Time is injected** (`Clock`), so "defaults to today" is testable.

## Tests

```bash
./mvnw verify
```

58 tests across the three modules: service logic with Mockito, each API end to end on H2, HTTP client
behaviour against a mock server (404, 5xx, timeouts, unknown fields), and in `transfer-service` an
integration suite on a **real PostgreSQL started by Testcontainers** with the peer services mocked,
including the rollback case. Needs a running Docker daemon. `verify` also runs a JaCoCo check per
module and **fails the build below 80% line coverage** (the generated model classes are excluded).
CI runs the same command on every push.

## Known limitations

A demo, and it says so:

- No authentication, and every service trusts every caller.
- The services find each other by configured URL (no discovery) and there are no retries or
  circuit breakers.
- H2 in memory, so data disappears on restart; the schema comes from Hibernate, not migrations.
- Deleting a team or player does not check whether the other services still refer to it.

## License

MIT, see [LICENSE](LICENSE).

---

Built by [Filip Stevanović](https://fstevanovic.com).
