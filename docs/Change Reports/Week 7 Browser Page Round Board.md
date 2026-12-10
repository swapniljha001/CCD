# Week 7: Browser page draws the same round board as the desktop window

Issue: #30

## Why this change

Vedanti, 9 Dec: the browser page must show the same game view as the desktop
window, not a different board. The first version of the page drew three plain
rectangles that met only at their corners, which left an empty triangle in the
middle. The desktop window draws a round board where the three player regions
meet in the centre. This change makes the page draw that same round board, with
the desktop colours and the desktop piece pictures. Only files under `web/`
change. No Java file changes and the game service is untouched.

## What changed, file by file

### `web/js/board.js` (rewritten)

- Old: placed three rectangles of 8 x 4 squares, one per player, turned 120
  degrees around the centre.
- New: computes the same cell shapes as the desktop code
  (`RegionalBoardGeometry.java`) and draws them as one SVG picture: beige
  surround, dark rim, green and cream cells, the region names White / Black /
  Neutral, and pieces as coloured discs with the theme piece picture on top.
- Why: the page should show the same board as the desktop. Java cannot run in
  the browser, so the geometry is written again in JavaScript with the exact
  same constants and formulas as `RegionalBoardGeometry.java` (seam length
  0.54, back edge 0.74, back width 0.59). A unit test compares the computed
  corners against the Java values, so the two cannot drift apart silently.
- The colours come from `Chessboard.java`: beige surround, dark green and
  cream cells, blue selection overlay, and the blue / salmon / green piece
  discs.
- The piece pictures are the desktop theme images, at the desktop size
  (`clearance * 1.8`). The desktop gives the black player the black set and
  every other player the white set (`Piece.setImage`), so the page does the
  same: White and Neutral share the white pictures and only the disc colour
  tells them apart, exactly as on the desktop.
- What stays the same: clicks still report `region, file, rank`, the selected
  square is still highlighted, and the file still knows nothing about the
  network. `api.js` and `mock-api.js` are used unchanged.

### `web/theme/default/images/` (new, 12 pictures)

- The piece pictures copied from
  `joChess-1.0.1-sources/jchess/theme/default/images` (King, Queen, Rook,
  Bishop, Knight, Pawn, each in a white and a black version). They are copied
  because the browser can only load files inside `web/`: the desktop keeps
  using the originals, so the same pictures exist twice in the repository.
- No code changes if the team later switches themes: only this folder is read.

### `web/style.css` (board part rewritten)

- Old: a different cell colour pair per region block (brown, green, blue).
- New: the desktop colours (see above). The player legend swatches show the
  piece disc colours, so the legend matches the board.

### `web/js/app.js` (two lines)

- Old: `SQUARE_SIZE = 52`, the edge of one square in the old rectangles.
- New: `BOARD_SIZE = 680`, the width of the round board in pixels.
- Everything else is untouched: starting a game, picking a piece, sending a
  move, and showing whose turn it is and the rejection reason.

### `web/test/web-tests.js` (one test replaced, two added)

- Old: checked the rectangle layout (three blocks, 120 degrees apart).
- New: checks the round geometry (96 cells, 3 regions of 32, every corner
  inside the surround circle, the middle cells touch the centre), that the
  corners equal the values `RegionalBoardGeometry.java` computes, and that the
  piece pictures are named the way the desktop names them (black set only for
  the black player, all twelve files present).

### Not changed

`web/index.html`, `web/js/api.js`, `web/js/mock-api.js`, `web/nginx.conf`,
`docker-compose.yml`, and every Java file of the game and the service.

## Acceptance criteria (#30)

- AC1: 96 squares, no empty triangle in the middle, the 24 inner squares form
  a closed ring around the centre.
- AC2: a click anywhere inside a square selects that square and no neighbour,
  and the move sent carries those coordinates.
- AC3: same region orientation, same square colours, same piece pictures as
  the desktop, with a side-by-side screenshot attached to the merge request.

## How to look at it

`docker compose up` in the repository root starts the game service and the
page together: the `web` container serves `web/` and forwards `/games` to the
service, so the page and the API share one address and no CORS headers are
needed. Open `http://localhost:8080`. The service alone cannot serve the page,
and a plain static file server cannot talk to it from a different address.

## How it was tested

- `node web/test/web-tests.js`: 12 tests pass.
- Click map: every one of the 96 squares was hit-tested at its centre and at
  points just inside each edge (864 points). Every point lands on its own
  square, none on a neighbour. A 2 px grid over the middle of the board (1832
  points) found no point outside a square, so there is no gap at the centre.
- Real browser against the real service, using the jar built by the pipeline
  for the current DEV: 18 checks passed, new game, one move each by Black,
  Neutral and White plus a second Black move, a move across the centre seam, a
  capture, a selection highlight, an illegal move showing the reason, and the
  New game button.
- An inner square next to the centre was clicked and the request captured: it
  carried exactly that square's region, file and rank.
- The desktop window was run side by side for the visual comparison, and the
  two board colours were compared pixel by pixel: identical values.
