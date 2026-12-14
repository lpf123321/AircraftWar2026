# AircraftWar Java Server

Standalone Java server for the Android AircraftWar project.

## Requirements

- JDK 11 or newer
- The Gradle wrapper in this directory

## Build

```text
gradlew.bat build
```

## Run

```text
gradlew.bat run
```

Default port: `8888`. To use another port:

```text
gradlew.bat run --args="9000"
```

The same server also starts the cloud leaderboard HTTP service on port `8080`.
See `CLOUD_API.md` for the endpoints.

## Step 1 smoke test

The server sends a `CONNECTED` line after a client connects. Send:

```json
{"type":"PING"}
```

and expect:

```json
{"type":"PONG"}
```

See `PROTOCOL.md` for the complete message contract.
