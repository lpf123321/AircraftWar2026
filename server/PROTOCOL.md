# AircraftWar Server Protocol

## 1. Transport

- Protocol: TCP
- Encoding: UTF-8
- Port: `8888` (default)
- Framing: one JSON object per line
- Sender: `println` / append `\n`
- Receiver: `readLine()`

A TCP connection is a byte stream. The newline is the message boundary; do not
send pretty-printed JSON.

## 2. Handshake

After a client connects, the server sends:

```json
{"type":"CONNECTED","version":1,"message":"AircraftWar PvP server ready"}
```

The client can verify connectivity with:

```json
{"type":"PING"}
```

Server response:

```json
{"type":"PONG"}
```

## 3. Online battle messages

These messages are reserved for step 2 (matching and score relay).

### Client -> server

```json
{"type":"JOIN","name":"玩家A","difficulty":"EASY"}
{"type":"SCORE","score":120}
{"type":"DEAD","score":340}
{"type":"LEAVE"}
```

### Server -> client

```json
{"type":"WAITING"}
{"type":"START","player":1,"opponent":"玩家B","difficulty":"EASY"}
{"type":"SCORE","player":1,"score":120}
{"type":"OPPONENT_DEAD","score":340}
{"type":"RESULT","winner":1,"myScore":340,"opponentScore":280}
{"type":"OPPONENT_LEFT"}
{"type":"ERROR","message":"invalid JSON"}
```

## 4. Field rules

| Field | Type | Meaning |
|---|---|---|
| `type` | string | Message type |
| `version` | int | Protocol version, currently 1 |
| `name` | string | Player name, trimmed, 1-12 characters |
| `player` | int | Player index, 1 or 2 |
| `score` | int | Non-negative score |
| `winner` | int | 0 = draw, 1 or 2 = winner |
| `myScore` | int | Final score of the receiving player |
| `opponentScore` | int | Final score of the opponent |

## 5. Match rules

1. First client enters the waiting queue for its difficulty and receives `WAITING`.
2. Second client with the same difficulty creates a room; both receive `START`.
3. Every `SCORE` is forwarded to the opponent.
4. `DEAD` records the final score and notifies the opponent.
5. When both players are dead, the server sends `RESULT` to both.
6. Higher score wins; equal scores are a draw.
7. If a player disconnects, the opponent receives `OPPONENT_LEFT`.

## 6. Current implementation

Implemented:

- TCP server on port 8888
- Client connection and disconnect handling
- UTF-8 line-delimited JSON
- `CONNECTED`, `PING`/`PONG`, `JOIN`
- Waiting queue and pairing
- `START` with player index, opponent name and difficulty
- `SCORE` relay
- `DEAD` / `OPPONENT_DEAD`
- `RESULT` with winner and final scores
- Disconnect notification
- Multiple sequential rooms (third/fourth clients)

Not implemented yet:

- Cloud leaderboard HTTP endpoints
- Reconnect
- Authentication / rate limiting
