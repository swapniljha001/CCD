# Law of Demeter Encapsulation and Board Query Walkthrough

This report explains the Law of Demeter (LoD) changes made in Week 3. It
covers two separate refactoring branches that reduce knowledge of internal
object structure: network message encapsulation and board-level chess queries.
It is written as a walkthrough for someone new to this Java project.

## 1. The design problem: talking through objects

The Law of Demeter suggests that an object should limit the objects it talks
to and should not navigate deeply into another object's internal structure.
A caller should prefer a public operation on a responsible object instead of
directly manipulating several objects owned by that object.

Before these changes, two kinds of unnecessary knowledge appeared in the code:

- `Table` reached through `SClient` to use `ObjectOutputStream` directly for
  settings, moves, control messages, and chat messages.
- Chess code needed to inspect board and square internals directly to determine
  whether a square was empty, whether a piece could occupy it, or whether a
  king was safe.

These concerns are related to networking and chess rules, but the knowledge was
distributed across callers instead of being owned by the objects responsible
for those operations.

## 2. The network encapsulation refactor

### Branch

The work was implemented on branch
`4_MS_S1_lod_network_encapsulation`.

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

See [`SClient.java`](../joChess-1.0.1-sources/jchess/server/SClient.java).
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

See [`Table.java`](../joChess-1.0.1-sources/jchess/server/Table.java).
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

## 3. The board query refactor

### Branch

The work was implemented on branch `1_PM_S1_lod_board_helpers`.

### Before the change

Chess logic often needed to inspect `Chessboard.squares` or a `Square.piece`
field directly. That forced callers to understand board storage and piece
ownership details before asking a chess-domain question.

The board arrays and square objects are implementation details. A caller should
usually ask "can this piece occupy this position?" rather than independently
implementing array bounds checks and ownership comparisons.

### Board-level query helpers

The same [`Chessboard.java`](../joChess-1.0.1-sources/jchess/Chessboard.java)
now provides board-level operations near the square-access methods.

#### `getSquareAt(int x, int y)`

Returns the square at board coordinates or `null` outside the board. This keeps
bounds checking in the board instead of requiring each caller to duplicate it.

#### `isEmpty(int x, int y)`

Returns whether an in-bounds square is unoccupied.

#### `canOccupy(int x, int y, Player player)`

Returns whether a player may occupy a square:

- Empty squares are allowed.
- Opposing pieces other than a king are allowed.
- The player's own pieces and kings are not allowed.

The method validates that a player was supplied and performs the square lookup
inside `Chessboard`.

#### `hasOpposingPiece(int x, int y, Player player)`

Returns whether an in-bounds square contains a piece owned by another player.
It also validates that a player was supplied.

#### `isKingSafeAfterMove(Square from, Square to)`

Tests move safety for a source and destination. It checks the board validity,
moving piece, destination, king placement, and temporary occupant changes.
The original square contents are restored in a `finally` block.

#### `isKingInCheck(Player.colors color)`

Returns whether the placed king for a requested colour is in check.

#### `getKingStatus(Player.colors color)`

Returns:

- `0` for no checkmate or stalemate.
- `1` for checkmate.
- `2` for stalemate.

The board method preserves and restores the square contents because the legacy
check routines may temporarily change them.

### LoD effect

Before the helper methods, a caller could have to navigate through:

```text
Chessboard -> squares[x][y] -> Square.piece -> Piece.player/name
```

The board now allows callers to express the higher-level intent:

```text
Chessboard.isEmpty(...)
Chessboard.canOccupy(...)
Chessboard.hasOpposingPiece(...)
Chessboard.isKingSafeAfterMove(...)
```

The board becomes responsible for validating coordinates and understanding
square/piece internals. Callers use chess-domain operations instead of
reimplementing those checks.

## 4. What stayed unchanged

The LoD refactors do not change the application's visible behavior:

- Settings and moves are still delivered to the same players and observers.
- Chat and control protocol markers are unchanged.
- Move replay still writes historical moves before flushing.
- The board uses the same chess rules and piece ownership checks.
- Temporary move and king-safety probes restore board state.

The network branch changes who owns protocol writing. The board branch changes
who owns square and occupant inspection.

## 5. Tests and verification

No dedicated LoD unit tests were added in these two commits. Verification
should therefore include a focused source review and the existing Maven test
suite.

Run the tests from the repository root with:

```text
mvn test
```

The existing suite covers the other refactored areas of the project, but it
does not directly automate every network stream or board-helper path. New
tests should be added for:

1. `SClient` settings, move, control, and chat payload formats.
2. Replay queueing and flushing.
3. Out-of-bounds board queries.
4. Empty, friendly, opposing, and king-occupied squares.
5. King-safety rollback after a temporary move.

## 6. Files to explore

- [`SClient.java`](../joChess-1.0.1-sources/jchess/server/SClient.java) -
  owns connection stream writing and protocol payload formatting.
- [`Table.java`](../joChess-1.0.1-sources/jchess/server/Table.java) -
  selects recipients and delegates message sending to `SClient`.
- [`Chessboard.java`](../joChess-1.0.1-sources/jchess/Chessboard.java) -
  owns board bounds checks and chess-domain square queries.
