# Week 7 - S18: Mark the possible moves on the page board (#32)

**Issue:** #32 (S18: Mark the possible moves on the page board)
**Branch:** `32_VG_S18_legal_move_marks`
**Files:** `web/js/api.js`, `web/js/app.js`, `web/js/board.js`, `web/style.css`, `web/test/web-tests.js`. No Java file changed.

## What the page does now

When a player picks one of their own pieces, the board tints every square that piece may move to and puts a dot in the middle of it. Clicking a marked square plays that move. Clicking anywhere else only changes the selection, so a wrong guess no longer comes back as a rejected move after the click.

The squares come from the move list endpoint that S17 added to the service (#31), `GET /games/{id}/moves`. The page still keeps no copy of the chess rules: a square is marked because the service listed it as a move for that piece, and for no other reason.

## How it works

1. `web/js/api.js` reads the list: `GET /games/{id}/moves` answers `{ "moves": [ { "from": { "region": 0, "file": 0, "rank": 1 }, "to": { "region": 0, "file": 0, "rank": 2 } } ] }`. A missing or malformed answer reads as no moves at all.
2. `web/js/app.js` asks for the list when a piece is selected, keeps only the moves that start on the selected square, and hands the target squares to the board. An answer that arrives after the selection changed is thrown away, so a slow reply never marks the wrong piece.
3. `web/js/board.js` draws the mark inside the square it belongs to, with the same geometry as the square, and keeps it out of the pointer's way, so a click on a mark is a click on its square.
4. The marks go when the selection changes, after a move is played or refused, on New game, and when the turn changes.

## If the move list is not available

If the call fails, or the service sends no list at all (the page's demo mode with the fake service has no such endpoint), no square is marked and the page behaves exactly as it did before: any square can be tried and the service decides. Nothing is shown to the player, because nothing went wrong for them.

## Acceptance criteria

- **AC1: exactly the squares the service lists.** The page marks the targets of the moves the service returned for the selected square, and nothing else. Checked against the service's own answer for the same game: 2 marked, 2 listed.
- **AC2: a marked square plays, an unmarked one only changes the selection.** Clicking a marked square plays the move and the service moves the game on. Clicking an unmarked square sends no request at all: the turn stays as it was and the selection is dropped. The mark is drawn on its own square and ignores the pointer, so the click lands where the mark is.
- **AC3: the marks clear** when the selection changes, after a move is played, after a refused move, on New game, and when the turn changes.
- **AC4: no list, no change.** With no move list (demo mode) no square is marked, no message is shown, and a move still plays exactly as before.
- **AC5: visible everywhere on the board.** The mark is the page's own selection colour, lighter, with a dot: checked in a screenshot on a light square, on a dark square and in the neutral region that meets the centre.

## Tests

Node web tests: 27 pass (24 existing, 3 new for the move list reader and the selection filter).

Live checks in Chrome against the service jar built by the pipeline from this branch: 16 pass.

- the page starts a game on load
- the service lists legal moves for the player to move
- a selected piece marks exactly the squares the service lists
- each mark is drawn as a square tint with a dot
- a new selection replaces the marks
- clicking the selected square again clears the marks
- clicking an unmarked square sends no move
- the selection and its marks are gone after that click
- clicking a marked square plays that move
- the service moved the game on
- the marks clear after the move
- New game clears the marks
- demo mode starts a game
- no move list: no marks are drawn
- no move list: no error is shown
- no move list: the page still plays the move

## Not in this change

- No chess rules in the page: the service stays the only judge.
- No change to the service or to any Java file. The move list endpoint belongs to S17 (#31).
