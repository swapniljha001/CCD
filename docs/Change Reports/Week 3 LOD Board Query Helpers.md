# Week 3: Law of Demeter Board Query Helpers

This report explains the board-helper branch from Week 3. The change reduces
callers' need to inspect chessboard storage, square objects, and piece
ownership directly.

## 1. The design problem

The Law of Demeter suggests that an object should limit the objects it talks
to and should not navigate deeply into another object's internal structure.
Callers should ask a responsible object for a chess-domain result instead of
implementing bounds checks and ownership comparisons themselves.

Before this change, chess logic often needed to inspect
`Chessboard.squares` or a `Square.piece` field directly. That forced callers
to understand board storage and piece ownership before determining whether a
square was empty, occupiable, or safe.

The board arrays and square objects are implementation details. A caller should
usually ask "can this piece occupy this position?" rather than independently
implementing those details.

## 2. Branch

The work was implemented on branch `1_PM_S1_lod_board_helpers`.

## 3. Board-level query helpers

The same [`Chessboard.java`](../../joChess-1.0.1-sources/jchess/Chessboard.java)
now provides board-level operations near the square-access methods.

### `getSquareAt(int x, int y)`

Returns the square at board coordinates or `null` outside the board. This keeps
bounds checking in the board instead of requiring each caller to duplicate it.

### `isEmpty(int x, int y)`

Returns whether an in-bounds square is unoccupied.

### `canOccupy(int x, int y, Player player)`

Returns whether a player may occupy a square:

- Empty squares are allowed.
- Opposing pieces other than a king are allowed.
- The player's own pieces and kings are not allowed.

The method validates that a player was supplied and performs the square lookup
inside `Chessboard`.

### `hasOpposingPiece(int x, int y, Player player)`

Returns whether an in-bounds square contains a piece owned by another player.
It also validates that a player was supplied.

### `isKingSafeAfterMove(Square from, Square to)`

Tests move safety for a source and destination. It checks the board validity,
moving piece, destination, king placement, and temporary occupant changes.
The original square contents are restored in a `finally` block.

### `isKingInCheck(Player.colors color)`

Returns whether the placed king for a requested colour is in check.

### `getKingStatus(Player.colors color)`

Returns:

- `0` for no checkmate or stalemate.
- `1` for checkmate.
- `2` for stalemate.

The board method preserves and restores the square contents because the legacy
check routines may temporarily change them.

## 4. LoD effect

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
square and piece internals. Callers use chess-domain operations instead of
reimplementing those checks.

## 5. What stayed unchanged

The board refactor does not change the application's chess rules or visible
behavior:

- The board uses the same piece ownership checks.
- Temporary move and king-safety probes restore board state.
- Checkmate and stalemate results use the existing board state rules.

## 6. Tests and verification

No dedicated LoD unit tests were added in this commit. Verification should
include a focused source review and the existing Maven test suite.

Run the tests from the repository root with:

```text
mvn test
```

The existing suite covers the other refactored areas of the project, but it
does not directly automate every board-helper path. Suggested tests include:

1. Out-of-bounds board queries.
2. Empty, friendly, opposing, and king-occupied squares.
3. King-safety rollback after a temporary move.
4. Checkmate and stalemate status for representative positions.

## 7. Files to explore

- [`Chessboard.java`](../../joChess-1.0.1-sources/jchess/Chessboard.java) -
  owns board bounds checks and chess-domain square queries.
- [`Square.java`](../../joChess-1.0.1-sources/jchess/Square.java) -
  owns square content and square position.
- [`Piece.java`](../../joChess-1.0.1-sources/jchess/Piece.java) -
  provides piece and owner information used by board queries.
