## Universal Integration Service – Phase 1

This repository hosts the foundations for the Universal Integration Service platform described in `context.txt` / `steps.txt`. Phase 1 focuses on establishing a consistent project layout, aligning on the tech stack, and preparing for subsequent ingestion and API work.

### Repository layout
- `integration-service`: Spring Boot 3.4.x, Java 17 application that will consume Kafka topics, persist JSON payloads in Postgres, and index into Elasticsearch.
- `universal-api`: Spring Boot 3.4.x, Java 17 application that will expose CRUD/search APIs over the ingested data.
- `docker`: Placeholder for the shared local development stack (`docker-compose.yml`, env files, docs) that will be populated in later phases.

### Tech stack decisions
- Java 17, Spring Boot 3.4.x, Gradle (Groovy DSL) for both services.
- Spring Actuator enabled for basic health/metrics endpoints out of the box.
- Postgres is the default relational datastore; connection properties are provided via environment variables with sane local defaults.
- Kafka (integration-service) and future Elasticsearch usage are assumed; configuration placeholders are included for subsequent phases.
- OpenAPI contract lives in `universal-api/openapi.yml` and is exposed via springdoc (`/swagger-ui.html`).

### Getting started
```bash
cd integration-service
./gradlew bootRun

cd ../universal-api
./gradlew bootRun
```

Both projects include their own Gradle wrapper. Run `./gradlew test` inside each module to execute the default test suites. Docker assets and OpenAPI definitions will be added during Phases 2–4 per the plan in `steps.txt`.

> **Java requirement:** Spring Boot 3.4.x requires running Gradle with JDK 17 or newer. If your shell exports an older `JAVA_HOME`, override it before invoking the wrappers (e.g., `export JAVA_HOME=/usr/lib/jvm/java-21-openjdk`).

### Docker-based local stack

To run Kafka, Postgres, Elasticsearch, and both Spring Boot services together:

```bash
cd docker
docker compose up --build
```

This launches:
- Kafka (on `localhost:9092`) + Zookeeper
- Postgres (`localhost:5432`, db `fcp`, user/pass `fcp_user` / `fcp_pass`)
- Elasticsearch (`localhost:9200`) + Kibana (`localhost:5601`)
- Integration service (`localhost:8081`)
- Universal API (`localhost:8082`, Swagger UI at `/swagger-ui.html`)

### Load the sample dataset

With the stack running, you can publish the records from `example.json` to Kafka and verify they are queryable through the API:

```bash
./scripts/load_example_data.sh                 # uses example.json by default
# or ./scripts/load_example_data.sh /path/to/custom.json
```

The script:
- Enriches each record with `alertId`/`detectionId` fields derived from `ArrangementId` and `MainPartyId` (matching the ingestion business key requirements).
- Produces the records into Kafka via the running docker-compose stack.
- Retrieves the inserted records via `GET /topics/{topic}/records` and `GET /topics/{topic}/records/{businessKey}`.
- Executes a sample `POST /search` call to verify Elasticsearch indexing.

