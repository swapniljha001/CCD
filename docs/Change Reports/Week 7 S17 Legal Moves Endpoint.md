# Week 7 - S17: Legal moves for the page (#31)

**Issue:** #31 (S17: legal moves endpoint)
**Branch:** `31_MS_S17_legal_moves_endpoint`
**Files:** `joChess-1.0.1-sources/jchess/GameService.java`, `joChess-1.0.1-sources/jchess/GameApi.java`, `tests/jchess/GameApiLegalMovesTest.java` (new).

## What the service answers now

`GET /games/{id}/moves` returns every move the player whose turn it is may play:

```json
{"moves":[{"from":{"region":0,"file":0,"rank":1},"to":{"region":0,"file":0,"rank":2}}]}
```

Each entry names the square the piece stands on and the square it goes to, both as region, file and rank, the same numbers `POST /games/{id}/moves` already takes. The list is empty when the game is over. An unknown game id answers 404 with `{"error":"Unknown game"}`, like the other game routes.

## Where the code is

- `GameApi.route` gets one more branch, `GET` on `/games/{id}/moves`, next to the two routes that were already there. It answers with `toMovesJson(game.legalMoves())`, a small text builder in the same style as `toJson(GameService.State)`, so no JSON library is added.
- `GameService.legalMoves()` walks the 3 x 8 x 4 squares, keeps the squares that hold a piece of the active player, and adds every square that piece may go to.
- `GameService.LegalMove` is a plain data class holding the six numbers, built from `Square.getRegion()`, `Square.pozX` and `Square.pozY`. The web layer only ever sees numbers and text, the same rule the rest of `GameService` follows.

## Why it cannot change the game

`legalMoves()` never calls `move()`. It only asks each piece for `allMoves()`, and that method already returns the squares the piece may legally reach: its own movement rules, filtered by `addIfKingSafe`, which asks the board `isKingSafeAfterMove`. That check plays the move on the board, looks at the king, and puts every square back before it returns, so the board is the same after the call as before it. Because nothing is played and no turn is switched, calling the route once or a hundred times leaves the turn, the status, the winner and all 96 cells exactly as they were.

## Acceptance criteria

- **AC1: every legal move, and no illegal one.** The list holds exactly the moves of the player to move, and each listed move is accepted by `POST /games/{id}/moves`. A test plays every listed move on a fresh game and expects 200 each time. Squares that hold no piece, squares of the other players, and captures of the player's own pieces never appear.
- **AC2: the route changes nothing.** `GET /games/{id}` is read before and after five calls of `GET /games/{id}/moves`; turn, status, winner and all 96 cells must be byte for byte the same, and the five answers must be identical to each other.
- **AC3: the existing routes keep their shape.** `POST /games` still answers 201 with the id, `POST /games/{id}/moves` still answers 200 with the whole state, `GET /games/{id}` still answers with `turn`, `status`, `winner` and `cells`. The tests that were already in `tests/jchess` are untouched and still pass.

## Tests added

`tests/jchess/GameApiLegalMovesTest.java`:

- `unknownGameGivesHttp404`
- `everyListedMoveStartsOnAPieceOfThePlayerToMove`
- `everyListedMoveIsAcceptedByTheMoveEndpoint`
- `movesTheServiceWouldRejectAreNotListed`
- `readingTheMovesChangesNothing`
- `theExistingEndpointsKeepTheirShape`

They start the real `GameApi` on a free port with a fixed starter, the way `GameApiTest` does, and talk to it over HTTP.
