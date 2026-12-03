# Week 3: Law of Demeter Game and Move History

This report explains the game-history branch from Week 3. The change moves
game, move-history, and client code from selecting nested board, king, and
history internals to asking their direct collaborators for the information
they need.

## 1. The design problem

The Law of Demeter suggests that an object should limit the objects it talks
to and should not navigate deeply into another object's internal structure.

Before this change, game code selected board squares through
`chessboard.squares[beginX][beginY]`, asked king objects about check and
mate status through nested paths, and client code read the move-history list
inside `Moves` to find the last notation string.

The board arrays, the king objects, and the history list are implementation
details of other classes. A caller should ask "what is the status of this
side?" or "what was the last move notation?" rather than navigating those
details itself.

## 2. Branch

The work was implemented on branch `3_VG_S1_LOD_game_history`.

## 3. Asking direct collaborators

### `Game.java`

Square selection and moves in
[`Game.java`](../../joChess-1.0.1-sources/jchess/Game.java) now use the
board-level lookup:

```text
chessboard.select(chessboard.getSquareAt(beginX, beginY))
chessboard.move(chessboard.getSquareAt(beginX, beginY), chessboard.getSquareAt(endX, endY))
```

Check and game-end decisions now ask the board for a chess-domain answer:

```text
chessboard.isKingInCheck(sideToMove)
chessboard.getKingStatus(sideToMove)
```

`getKingStatus` returns `0` for play on, `1` for checkmate, and `2` for
stalemate, so the caller keeps the existing mate-versus-stalemate
distinction without touching king objects.

### `Moves.getLastMoveNotation()`

New method in
[`Moves.java`](../../joChess-1.0.1-sources/jchess/Moves.java):

```text
public String getLastMoveNotation()
{
    if (this.move.isEmpty())
    {
        return "";
    }
    return this.move.get(this.move.size() - 1);
}
```

The empty-history result is defined as the empty string, as the issue
requires. This is a notation string query; the separate `Move`-object
history is untouched.

### `Client.java`

[`Client.java`](../../joChess-1.0.1-sources/jchess/Client.java) now reads
the last move through the new query:

```text
String lastMove = game.moves.getLastMoveNotation();
```

instead of navigating the history list internals.

## 4. LoD effect

Before, callers navigated:

```text
Chessboard -> squares[x][y] -> Square
Game -> chessboard -> king objects -> check status
Client -> game -> moves -> history list -> last element
```

Now each caller asks its direct collaborator:

```text
Chessboard.getSquareAt(...)
Chessboard.isKingInCheck(...)
Chessboard.getKingStatus(...)
Moves.getLastMoveNotation()
```

## 5. What stayed unchanged

- The '+' and '#' notation and the distinction between mate and stalemate
  are preserved.
- Client wire-message contents are unchanged; no network protocol change.
- No general undo bug fix is included.
- `Chessboard.java` remains Person 1's file and is unchanged here.

## 6. Tests and verification

No dedicated unit tests were added in this branch. Verification should
include a focused source review and the existing Maven test suite.

Run the tests from the repository root with:

```text
mvn test
```

Suggested tests include:

1. `getLastMoveNotation()` returns "" for an empty history and the last
   string otherwise.
2. Checkmate still ends the game with the mate message, stalemate with the
   stalemate path.
3. Loaded games still select and move squares through the board lookup.

## 7. Files to explore

- [`Game.java`](../../joChess-1.0.1-sources/jchess/Game.java) -
  asks the board for squares, check, and game status.
- [`Moves.java`](../../joChess-1.0.1-sources/jchess/Moves.java) -
  owns the new last-notation query.
- [`Client.java`](../../joChess-1.0.1-sources/jchess/Client.java) -
  reads the last move through the query.
