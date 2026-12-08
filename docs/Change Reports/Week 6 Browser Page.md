# Week 6: Browser page for the three-player game (#16)

This report explains the browser page for story S6. It shows the 96-square
board, lets three players take turns in one browser, and shows the reason
when a move is rejected. It is plain HTML, CSS and JavaScript. No Java file
changes.

## 1. The design problem

The page must draw whatever the game service says and send moves back. It
must not contain chess rules. The rules live in the Java engine (S1, S2) and
reach the page through the service (#15). So the page is split into parts
that each do one job.

## 2. Branch

The work was implemented on branch `16_VG_S6_browser_page`.

## 3. Files

All files are under `web/`.

- `js/api.js`: talks to the service. `POST /games` starts a game,
  `GET /games/{id}` reads the state, `POST /games/{id}/moves` sends a move.
  It turns the answer into one simple state object. If the service answers
  HTTP 400, the reason text becomes an error message.
- `js/board.js`: draws the state. Three blocks of 8 x 4 squares, one per
  player, turned 120 degrees around the centre. Rank 3 of every block
  touches the centre. It knows nothing about the network.
- `js/app.js`: connects the two. First click picks a piece of the player
  whose turn it is, second click sends the move. It shows whose turn it is,
  the winner, and the rejection reason.
- `js/mock-api.js`: a fake service for trying the page without #15. Open
  `index.html?mock=1`. It checks turn order only, not chess rules.
- `index.html`, `style.css`: the page and its look.
- `test/web-tests.js`: tests for the parts above, run with
  `node web/test/web-tests.js`.

## 4. Mode (D2)

One page, one browser, three players taking turns clockwise. This is the
"standard local three-player game" from `docs/three-player-rules.md`.

## 5. Acceptance criteria

- AC1: the board is drawn from the state returned by `GET /games/{id}`.
- AC2: a move is made by clicking two squares. An illegal move returns
  HTTP 400 and the page shows the reason.
- AC3: the page shows whose turn it is and, when the service reports a
  winner, the game result. A king in check is outlined in red when the
  service lists the player under `check` (the service does not send this yet).
- There is no promotion screen: the service has no promotion field (Manjit, 8 Dec).

## 6. Service format

The page follows the service from #15 (`GameApi`): a move is sent as
`{fromRegion, fromFile, fromRank, toRegion, toFile, toRank}`, a cell is
`{region, file, rank, piece, owner}`, and an error comes back as
`{error: "reason"}` with HTTP 400. Only `js/api.js` knows these names. The
page must be opened from the same address as the service, because the
service does not allow other origins.
