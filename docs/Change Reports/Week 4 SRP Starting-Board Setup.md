# Week 4: Separating the Starting-Board Setup

This report explains the board-setup branch from Week 4. The change moves
the starting-piece placement out of `Chessboard` into a new `BoardSetup`
class, so the setup can be described and tested on its own.

## 1. The design problem

A class should have one clear responsibility. Before this change,
`Chessboard` owned two jobs at once: running the game board (moves, checks,
history) and knowing the exact starting position of every piece. The start
position was hardcoded inside the board, so a test could not ask for a small
custom setup without editing the normal setup rules.

The start position is data, not board behaviour. It belongs in its own
class.

## 2. Branch

The work was implemented on branch `7_VG_S3_board_setup`.

## 3. The new `BoardSetup` class

[`BoardSetup.java`](../../joChess-1.0.1-sources/jchess/BoardSetup.java)
says which piece starts on which square. It only holds a list of
placements. It does not create pieces and does not know about windows, so
it can be tested without Swing. The board stays 8 x 8 with two sides.

### `Type` and `Side` enums

`Type` names the kinds of pieces. `Side` names the two armies: `TOP` (rows
0 and 1) and `BOTTOM` (rows 6 and 7).

### `Placement`

One piece on one square: the piece type, the column `x` (0-7), the row `y`
(0-7), and the side.

### `BoardSetup.empty()`

A setup with no pieces. Tests fill it with `place(...)`:

```text
BoardSetup.empty().place(Type.ROOK, 0, 0, Side.TOP).place(...)
```

### `BoardSetup.standard(boolean upsideDown)`

The normal two-player start position, used as the default. With
`upsideDown` true, white is on top and queen and king swap columns, exactly
as the old hardcoded code did.

### `place(Type type, int x, int y, Side side)`

Adds one piece. It rejects squares outside the 8 x 8 board and squares that
are already used, and returns the setup so calls can be chained.

## 4. `Chessboard` uses the setup

[`Chessboard.java`](../../joChess-1.0.1-sources/jchess/Chessboard.java) no
longer contains the hardcoded starting layout. It takes the placements from
`BoardSetup.standard(...)` and puts the matching pieces on the squares. The
board keeps its single job: running the game.

## 5. What stayed unchanged

- The same starting pieces on the same starting positions.
- The board is still 8 x 8 with two players.
- No three-player rules were added; that belongs to a later decision.

## 6. Tests and verification

The branch adds
[`BoardSetupTest.java`](../../tests/jchess/BoardSetupTest.java), which
checks that a small custom setup can be built with `empty().place(...)`
and that the standard setup keeps the known positions.

Run the tests from the repository root with:

```text
mvn test
```

## 7. Files to explore

- [`BoardSetup.java`](../../joChess-1.0.1-sources/jchess/BoardSetup.java) -
  owns the starting-piece placements.
- [`Chessboard.java`](../../joChess-1.0.1-sources/jchess/Chessboard.java) -
  uses the setup instead of hardcoding it.
- [`BoardSetupTest.java`](../../tests/jchess/BoardSetupTest.java) -
  tests the setup without Swing.
