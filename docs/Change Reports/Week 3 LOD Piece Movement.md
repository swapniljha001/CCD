# Week 3: Law of Demeter Piece Movement

This report explains the piece-movement branch from Week 3. The change moves
piece movement code from inspecting board storage and king objects directly
to using the board-level query helpers from the board-helper branch.

## 1. The design problem

The Law of Demeter suggests that an object should limit the objects it talks
to and should not navigate deeply into another object's internal structure.

Before this change, piece movement code reached through several objects for
every candidate move:

```text
Chessboard -> squares[x][y] -> Square.piece -> Piece.player
Chessboard -> kingWhite / kingBlack -> willBeSafeWhenMoveOtherPiece(...)
```

Each piece subclass re-implemented bounds checks, ownership comparisons, and
king-safety probes. The four direction loops in `Rook` duplicated the same
step logic with only the direction changed.

## 2. Branch

The work was implemented on branch `2_VG_S1_LOD_Piece_Movement`.

## 3. Piece movement on board queries

The same permitted and rejected moves are now expressed with the board-level
queries instead of direct field access.

### `Piece.canOccupy`-style check

The occupancy decision in
[`Piece.java`](../../joChess-1.0.1-sources/jchess/Piece.java) is now a single
call:

```text
chessboard.canOccupy(x, y, this.player)
```

An empty square, or another player's piece that is not a king, is allowed.
The player's own pieces and kings are rejected. The old version navigated
`squares[x][y].piece` and compared ownership itself.

### `Piece.otherOwner`

The opposing-piece test is now:

```text
chessboard.hasOpposingPiece(x, y, this.player)
```

### `Piece.addIfKingSafe(ArrayList list, int x, int y)`

New protected helper. It adds the target square to the move list only when
the move keeps the own king safe:

```text
Square target = chessboard.getSquareAt(x, y);
if (chessboard.isKingSafeAfterMove(this.square, target))
    list.add(target);
```

This replaces the white/black `if` chains that called
`kingWhite.willBeSafeWhenMoveOtherPiece(...)` or
`kingBlack.willBeSafeWhenMoveOtherPiece(...)` depending on the player's
colour. The piece no longer talks to the king objects at all.

### `Rook.tryStep(ArrayList list, int x, y)`

New private helper in
[`Rook.java`](../../joChess-1.0.1-sources/jchess/Rook.java). It performs one
step along a line:

1. Stop when the square is blocked by an own piece or a king.
2. Add the square when the move keeps the own king safe.
3. Stop after capturing another player's piece.

The four copied loops (up, down, left, right) now each call `tryStep` and
only differ in the direction they iterate.

## 4. LoD effect

Before, a piece navigated board storage, square contents, piece ownership,
and king objects to decide one move. Now the piece asks the board:

```text
Chessboard.canOccupy(...)
Chessboard.hasOpposingPiece(...)
Chessboard.getSquareAt(...)
Chessboard.isKingSafeAfterMove(...)
```

The board owns bounds checks, square contents, and safety probes. The piece
only expresses chess-domain intent.

## 5. What stayed unchanged

- The permitted and rejected moves are exactly the same as before.
- Empty-cell behaviour, same-owner rejection, and king destination
  restrictions are preserved.
- No chess-rule fix was added under this refactoring.
- `Chessboard.java` itself is unchanged; it remains Person 1's file.

## 6. Tests and verification

No dedicated unit tests were added in this branch. Verification should
include a focused source review and the existing Maven test suite.

Run the tests from the repository root with:

```text
mvn test
```

Suggested tests include:

1. Rook moves stop before an own piece and after a capture, in all four
   directions.
2. Moves that would leave the own king in check are rejected.
3. King destination squares are never listed as permitted moves.

## 7. Files to explore

- [`Piece.java`](../../joChess-1.0.1-sources/jchess/Piece.java) -
  movement checks now use board-level queries.
- [`Rook.java`](../../joChess-1.0.1-sources/jchess/Rook.java) -
  four direction loops share one step helper.
- [`Chessboard.java`](../../joChess-1.0.1-sources/jchess/Chessboard.java) -
  owns the query helpers used here.
