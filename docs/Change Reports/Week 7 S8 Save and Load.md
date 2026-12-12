# Week 7 - S8: Save, load and history (#18)

**Issue:** #18 (S8: Save, load and history)
**Branch:** `18_VG_S8_save_and_load`
**Files:** `web/js/save.js` (new), `web/js/app.js`, `web/index.html`, `web/style.css`, `web/test/web-tests.js`. No Java file changed.

## What the page does now

Two buttons next to New game:

- **Save game** writes the game to a JSON file the player keeps on their own machine.
- **Load game** reads such a file back and puts that game on the board, ready to play on.

## The save file

```json
{
  "format": "galahad-page-save",
  "version": 1,
  "savedAt": "2026-12-10T22:07:11.062Z",
  "gameId": 1,
  "starter": 0,
  "moveCount": 45,
  "moves": [ { "from": { "region": 0, "file": 0, "rank": 1 }, "to": { "region": 0, "file": 0, "rank": 2 } } ],
  "position": "<96 cells in board order>#<turn>#<playing|over>#<winner>"
}
```

It holds the moves that were played and a fingerprint of the position they lead to. It does not hold a copy of the board alone, because the page has no chess rules of its own: only the service can say whether a position is legal, so only the service can restore one.

## How loading works

1. The file is checked: valid JSON, this page's format, a known version, a starting player, a move count that matches the list, and every move on a square of the board.
2. The service is asked for a game, and the saved moves are replayed through the same `POST /games/{id}/moves` the page uses for a real move.
3. The position that comes out is compared with the fingerprint in the file.
4. Only when all three steps pass does the page put the loaded game on the board. A file that fails at any step leaves the game that is already on the board untouched, and the player sees why.

Replaying also means a save keeps working after the service restarts, because the file never depends on a game the service still remembers.

### The starting player

The service picks the first player at random and has no way to be told which player starts, so a saved move list would otherwise be replayed for the wrong player and the first move would be refused. The page therefore asks the service for a game until one starts with the player the file records, then replays. In practice that is one to three tries; after forty it gives up with a message instead of guessing. No service change was needed for this.

## Acceptance criteria

- **AC1: A saved game reloads to the same position.** The replayed position is compared cell by cell with the recorded fingerprint, and in the browser the loaded board was compared with the board before saving: the same 96 squares and the same turn.
- **AC2: A broken or edited file is rejected with a message.** Rejected in the browser: a file that is not JSON, a file from another program, an edited move count, a move off the board, a move the service refuses, and a file whose recorded position does not match its moves. In every case the message names the problem and the game on the board stays as it was.
- **AC3: Undo behaves as the spec says, or is marked out of scope.** Undo is out of scope for this story, as the story owner decided on 10 December; it is recorded on the issue. The page offers no undo or redo, and a save file is the way back to an earlier position.

## Tests

Node web tests: 23 pass (12 existing, 11 new for the save format, the refusals and the replay).

Live checks in Chrome against the service jar built by the pipeline, driving the real page with real clicks: 15 checks pass.

- the page starts a game on load
- a game of 45 moves was played through the page, and the page and the service agree on the position
- Save game writes a file and says which file it wrote
- the saved file holds exactly the moves that were played, and names the game the page is playing
- Load game replays the saved moves
- the loaded board is the saved position, square for square, and the same turn
- a move after loading is accepted
- a file whose position does not match its moves is refused
- a file with an illegal move is refused, naming the move and the service's reason
- a file that is not JSON is refused
- the game on the board is untouched by a refused file, and the page still plays afterwards

## Not in this change

- No undo or redo (AC3, out of scope as above).
- No Java or service change: `POST /games`, `GET /games/{id}` and `POST /games/{id}/moves` keep their shapes.
- The save records moves only. The service has no promotion field today, so a save cannot carry a promoted piece choice; that is the Milestone 2 note in `docs/Milestone 2.md`, not something this page can fix on its own.
