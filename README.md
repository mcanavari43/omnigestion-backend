# OmniGestion Edge — Backend

REST API built with Spring Boot for the OmniGestion Edge system. See [TROUBLESHOOTING.md](TROUBLESHOOTING.md) for bugs documented during development.

## Requirements

- Java 21
- Maven
- PostgreSQL

## Running standalone

Assuming a PostgreSQL database is already running and reachable with the configuration below:

```bash
mvn spring-boot:run
```

## Configuration

Relevant properties in `src/main/resources/application.properties`:

| Property | Description | Default |
| --- | --- | --- |
| `spring.datasource.url` | JDBC URL of the PostgreSQL database | `jdbc:postgresql://localhost:5432/omnigestion` |
| `spring.datasource.username` | Database user | `omnigestion` |
| `spring.datasource.password` | Database password | `omnigestion123` |
| `file.upload-dir` | Directory where uploaded product images are stored | `./uploads/products` |

> **Note:** the default credentials are development-only values. This repository is private; use different credentials in any other environment.

## Full system

To bring up the complete system (database included), we recommend using the `docker-compose.yml` from the `omnigestion-infra` repository instead of running the backend standalone.
