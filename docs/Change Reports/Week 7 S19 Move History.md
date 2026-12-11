# Week 7 - S19: Keep the move history (#33)

**Issue:** #33 (S19: show the move history on the page)
**Branch:** `33_MS_S19_move_history`
**Files:** `web/js/history.js` (new), `web/js/app.js`, `web/index.html`, `web/style.css`, `web/test/web-tests.js`. No Java file changed.

## What the page does now

Under the board there is a list, "Moves played". Every move the game has played is one line in it, in the order it was played:

```
1. Player 1 (White): region 0, file 0, rank 1 to region 0, file 0, rank 2
2. Player 2 (Black): region 1, file 0, rank 1 to region 1, file 0, rank 2
3. Player 3 (Neutral): region 2, file 0, rank 1 to region 2, file 0, rank 2
```

Each line names the player and both squares, using the same region, file and rank numbers the service uses, so a line can be read next to any answer the API gives.

## How it works

1. `web/js/history.js` is a small module with one job: turn the moves the page already keeps into list entries. It takes the moves and the player who started the game, and works out the player of each move by counting clockwise from the starter, which is the order the service applies. It reads nothing from the board and holds no rules.
2. `web/js/app.js` redraws the list at the three moments the moves change: after a move is played, after New game, and after a saved game is loaded. The load case matters most, because the page replaces its own move list with the file's moves there; without a redraw the list would keep the old game's moves or show none.
3. `web/index.html` gains the list and the script tag; `web/style.css` gains one block for it. The list scrolls after a few moves so it never pushes the board off the page.

Nothing else changes: no endpoint, no response shape, no Java file, no rule in the page.

## Acceptance criteria

- **AC1: every move, in order, with player and squares.** One line per move, numbered, naming the player and the from and to squares as region, file and rank. Checked in the browser: three moves by three different players, three lines in the order played.
- **AC2: a loaded game shows that game's moves.** The list is rebuilt from the moves of the loaded game, not left from the game before and not empty. Checked two ways: a node test that replays a saved game through the service and compares the list built from the replayed moves with the list built when the game was played, and the redraw on the load path.
- **AC3: no API or response shape changes.** No Java file and no route touched; `web/js/api.js` is unchanged.

## Tests

`web/test/web-tests.js` gains three tests, and the 24 that were there still pass:

- `history: every move is listed in order with its player and both squares`
- `history: a loaded game shows its own moves, not an empty list`
- `history: a new game starts empty and a broken move is skipped`

Node web tests: 27 pass.
