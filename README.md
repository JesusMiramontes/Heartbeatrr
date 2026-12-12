# Heartbeatrr

[![CI](https://github.com/JesusMiramontes/Heartbeatrr/actions/workflows/ci.yml/badge.svg)](https://github.com/JesusMiramontes/Heartbeatrr/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21-orange)
![Spring Boot 3.3](https://img.shields.io/badge/Spring%20Boot-3.3-6db33f)
[![License: Apache 2.0](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)
[![Docker Hub](https://img.shields.io/docker/pulls/moonscape1840/heartbeatrr)](https://hub.docker.com/r/moonscape1840/heartbeatrr)

A small Spring Boot service that checks your HTTP endpoints on a schedule, retries transient failures, and posts a Discord alert when something is down. I built it to watch the services on my home server.

> **Status:** feature-complete, in maintenance mode. It does what I need, and no new features are planned.

## How it works

```mermaid
flowchart LR
    S[HealthCheckScheduler<br/>@Scheduled, fixed delay] --> H[HealthCheckService]
    H -->|each service| R[RetryableHealthCheckService<br/>RestTemplate + RetryTemplate]
    R -->|2xx / 4xx| H
    R -->|network error or 5xx<br/>after N attempts| H
    H -->|services down| D[DiscordService<br/>webhook]
```

- On startup it posts the list of monitored services to Discord.
- Every round it calls each URL. Network errors and 5xx responses are retried with a fixed backoff, and a service still failing after the last attempt is reported as down.
- 4xx responses mean the service is reachable, so they are not treated as failures.
- All services that are down go into one Discord message per round.

## Quick start (Docker)

Edit the services and webhook in [`docker-compose.yml`](docker-compose.yml), then:

```bash
docker compose up -d
```

## Configuration

Every setting is a Spring property and can also be set as an environment variable:

| Environment variable | Property | Default | Description |
| --- | --- | --- | --- |
| `HEARTBEATRR_SERVICES_URLS` | `heartbeatrr.services.urls` | `{Google: 'http://google.com'}` | Map of service name to URL, e.g. `{"Plex":"http://nas:32400"}` |
| `HEARTBEATRR_DISCORD_SERVICE_WEBHOOK` | `heartbeatrr.discord.service.webhook` | **required** | Discord webhook URL that receives the alerts. The app posts to it on startup and will not start without a valid one |
| `HEARTBEATRR_HEALTHCHECK_SCHEDULE_DELAY` | `heartbeatrr.healthcheck.schedule.delay` | `60` | Seconds between two rounds of checks |
| `HEARTBEATRR_RETRY_MAX_ATTEMPTS` | `heartbeatrr.retry.max.attempts` | `3` | Attempts per service before it counts as down |
| `HEARTBEATRR_RETRY_BACKOFF_DELAY` | `heartbeatrr.retry.backoff.delay` | `100` | Milliseconds between attempts |
| `HEARTBEATRR_CONNECTION_TIMEOUT` | `heartbeatrr.connection.timeout` | `3000` | Connect and read timeout, in milliseconds |

## Running locally

Requires JDK 21. The Maven wrapper downloads Maven for you.

```bash
./mvnw verify                 # compile, check formatting (Spotless) and run the tests
./mvnw spring-boot:run \
  -Dspring-boot.run.arguments="--heartbeatrr.discord.service.webhook=https://discord.com/api/webhooks/<id>/<token>"
make build                    # multi-stage Docker image, tagged with the version in VERSION
```

## Project layout

```
src/main/java/xyz/miramontes/heartbeatrr
├── config/RetryConfig.java                    # RetryTemplate: max attempts + fixed backoff
├── scheduler/HealthCheckScheduler.java        # runs a round of checks at a fixed delay
├── service/HealthCheckService.java            # checks every service, collects the ones that are down
├── service/RetryableHealthCheckService.java   # one endpoint, with retries
├── service/DiscordService.java                # posts messages to the webhook
└── util/DisplayFormatter.java                 # readable durations and service lists
```

The tests cover the formatting, the alerting decision (with Mockito), and the real retry policy against the JDK's built-in HTTP server.

## License

[Apache License 2.0](LICENSE)
