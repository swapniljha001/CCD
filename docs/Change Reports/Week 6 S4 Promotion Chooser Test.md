# S4 Promotion Chooser Test (Issue #9)

## Goal
Run the pawn promotion rule without a graphical interface or a test framework helper.

## How it works
- `Chessboard.move(..., PromotionChooser chooser)` asks the chooser for the new piece.
- Normal startup uses the default helper, which opens the promotion dialog (`JChessView`).
- A test passes its own chooser (a lambda such as `choices -> "Queen"`). No window opens.

## Test
`tests/jchess/PromotionChooserTest.java`
- A pawn reaches the last rank and becomes a Queen from the injected chooser.
- A chooser that returns "King" is rejected with `IllegalArgumentException`.

## Checks
- `mvn clean test` with `-Djava.awt.headless=true`: 37 tests, 0 failures, 1 skipped
  (`PawnPromotionWindowTest` needs a display).
- Tested on DEV commit 343dded5 plus this change.
