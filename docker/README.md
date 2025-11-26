## Local stack

`docker-compose.yml` provisions the full Phase 2/3 environment:

- Zookeeper + Kafka (Confluent images)
- Postgres 16
- Elasticsearch 8.15 + Kibana
- `integration-service` (built from `../integration-service/Dockerfile`)
- `universal-api` (built from `../universal-api/Dockerfile`)

### Usage

```bash
cd docker
docker compose up --build
```

All services expose their default ports (Kafka 9092, Postgres 5432, Elasticsearch 9200, Kibana 5601, integration-service 8081, universal-api 8082). Spring Boot apps automatically point at the in-cluster Postgres/Kafka/Elasticsearch via environment variables set in the compose file.

To produce a test message once the stack is up, use the bundled Kafka CLI image:

```bash
docker compose exec kafka kafka-console-producer \
  --bootstrap-server kafka:9092 \
  --topic fcp-tm-ads-topic
```

Paste a JSON payload containing the configured key fields (`alertId`, `detectionId`) and the integration-service will ingest it, persist it to Postgres, and index it into Elasticsearch. Query the record via:

```bash
curl http://localhost:8082/topics/fcp-tm-ads-topic/records
curl http://localhost:8082/search -H 'Content-Type: application/json' \
  -d '{"query":"123"}'
```

