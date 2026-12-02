# Week 3: Law of Demeter Network Encapsulation

This report explains the network encapsulation branch from Week 3. The change
reduces the server code's knowledge of connection internals and protocol
payload formatting.

## 1. The design problem: talking through objects

The Law of Demeter suggests that an object should limit the objects it talks
to and should not navigate deeply into another object's internal structure.
A caller should prefer a public operation on a responsible object instead of
directly manipulating several objects owned by that object.

Before this change, `Table` reached through `SClient` to use
`ObjectOutputStream` directly for settings, moves, control messages, and chat
messages.

## 2. Branch

The work was implemented on branch
`4_MS_S1_lod_network_encapsulation`.

## 3. The network encapsulation refactor

### Before the change

The server code created and managed `SClient` connections, but the `Table`
class knew that an `SClient` contained an `ObjectOutputStream`. It also knew
the wire-format details for several protocol messages:

- `#settings`
- `#move`
- `#errorConnection`
- `#undoAsk`
- `#undoAnswerPositive`
- `#undoAnswerNegative`
- `#message`

For example, sending a move required `Table` to write the marker and four
coordinates, and to call `flush()` at the correct point. That made `Table`
responsible for both choosing recipients and constructing protocol payloads.

### The new `SClient` operations

See [`SClient.java`](../../joChess-1.0.1-sources/jchess/server/SClient.java).
The connection now owns the wire format for messages sent through that
connection.

The new high-level operations include:

- `sendSettings(Settings settings)` writes and flushes game settings.
- `sendMove(...)` sends a move and flushes the stream.
- `sendControl(String marker)` sends control markers such as undo and connection
  errors.
- `sendMessage(String message)` sends a chat message.

For move replay, `SClient` also separates queueing from flushing:

- `queueReplayMove(...)` writes one historical move without flushing.
- `flushReplayMoves()` flushes the replayed move sequence.

The replay methods are intentionally separate because one observer may receive
multiple moves as a replay sequence. Writing and flushing remain inside
`SClient`, while `Table` decides which observer receives the sequence.

### What changed in `Table`

See [`Table.java`](../../joChess-1.0.1-sources/jchess/server/Table.java).
`Table` no longer writes protocol values through `SClient.output`.

Instead, it calls operations such as:

- `sendSettings(...)`
- `sendMove(...)`
- `sendControl(...)`
- `sendMessage(...)`

For each operation, `Table` retains responsibility for recipient selection:

1. Select player one and/or player two.
2. Include observers when observers are allowed.
3. Delegate the actual message format and stream handling to `SClient`.

This preserves the existing protocol behavior while reducing `Table`'s
knowledge of `SClient`'s stream implementation.

### LoD effect

The old chain exposed a connection internals:

```text
Table -> SClient.output -> ObjectOutputStream methods
```

The refactor replaces that chain with a semantically named operation:

```text
Table -> SClient.sendMove(...) / sendControl(...) / sendMessage(...)
```

This makes `SClient` the owner of connection writing and limits `Table` to
domain-level recipient and message decisions.

## 4. What stayed unchanged

The network LoD refactor does not change the application's visible behavior:

- Settings and moves are still delivered to the same players and observers.
- Chat and control protocol markers are unchanged.
- Move replay still writes historical moves before flushing.

The network branch changes who owns protocol writing.

## 5. Tests and verification

No dedicated LoD unit tests were added in this commit. Verification
should therefore include a focused source review and the existing Maven test
suite.

Run the tests from the repository root with:

```text
mvn test
```

The existing suite covers other refactored areas of the project, but it does
not directly automate every network stream path. New tests should be added for:

1. `SClient` settings, move, control, and chat payload formats.
2. Replay queueing and flushing.

## 6. Files to explore

- [`SClient.java`](../../joChess-1.0.1-sources/jchess/server/SClient.java) -
  owns connection stream writing and protocol payload formatting.
- [`Table.java`](../../joChess-1.0.1-sources/jchess/server/Table.java) -
  selects recipients and delegates message sending to `SClient`.
