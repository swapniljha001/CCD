# S7 Game End and Special Rules Walkthrough

This report explains the rule gaps addressed by S7, how the three-player code
behaved before the change, what changed, and how the new behavior is tested.

## 1. The problem

Three-player games needed consistent behavior when a player could no longer
move, when a player resigned, and when a pawn was eligible for en passant. The
engine already supported some regional game-end behavior, but checkmate and
resignation did not use a complete three-player flow, and regional en passant
was disabled.

## 2. Branch and scope

The work was implemented on branch `17_SJ_S7_special_rules`.

This branch addresses:

- Checkmate elimination and the last-surviving-king win.
- Resignation by the active player.
- En passant on the next player's immediately following move in the same region.

Three-player promotion is left for **Milestone 2**. D5 specifies promotion on
the back rank of an opponent's region through the existing `PromotionChooser`,
but regional move history and save/load do not preserve which piece was chosen.
Manjit's exact D5/D6 wording approval is required before merge.

Draw behavior is not implemented. The exact mutual-draw offer/acceptance,
dead-position, repetition, and move-count rules remain open. The game page's
display of an outcome belongs to the separate page issue (Issue #16).

## 3. What the code did before

### Checkmate elimination

After a three-player move, the regional turn resolver could eliminate an
incoming stalemated player. It did not eliminate a checked player with no legal
move; the checkmate handling was limited to the two-player click path.

### Resignation

The three-player `Game` API had no resignation action to validate the active
player, record an elimination, advance the turn, and determine whether a winner
remained.

### Regional en passant

`Chessboard.enPassantCapture()` returned no capture in three-player mode, so a
pawn could not capture en passant in a regional game.

## 4. Checkmate elimination and winner

Three-player resolution now eliminates a checked player with no legal move
through the existing elimination-history path. The engine removes their king
immediately, retains their other pieces as blockers, skips eliminated players'
turns, and awards the win when one king remains. When a move leaves multiple
opponents immobile, all are resolved before choosing the survivor.

## 5. Resignation

`Game.resign(Player)` accepts resignation only from the active player and uses
the existing elimination path. It removes the player's king and advances the
turn. Resignation is allowed while in check; the last surviving king wins.

## 6. Regional en passant

The regional board allows en passant only on the next player's immediately
following move and only within the same region. The move history retains the
captured pawn and square so undo, redo, and save/load can restore the capture.
If the immediate next move does not use en passant, the opportunity expires.

## 7. Before and after behavior

| Case | Before | After |
|---|---|---|
| Checked player has no legal move | Could remain in the game in three-player mode | Eliminated through the existing history path; king removed |
| Eliminated player's non-king pieces | Stalemated players' pieces remained as blockers; checkmated players were not eliminated | Checkmated players use the same blocker behavior |
| Eliminated player's turn | Existing turn logic skipped players without kings, but the rule decision was not recorded | Confirmed: turns are skipped; play advances to a surviving player |
| One move leaves multiple opponents immobile | No agreed resolution order | Resolve all immobile opponents before choosing the winner |
| Active player resigns | No three-player resignation API | King removed; game advances and awards a last-survivor win |
| En-passant attempt in three-player mode | No capture returned | Allowed only to the next player, on the immediate next move, in the same region |
| Pawn promotion | Not supported | Still deferred to Milestone 2 |
| Draw conditions | Not defined | Still open and not implemented |

## 8. Regression tests

- [`ThreePlayerGameTest.java`](../../tests/jchess/ThreePlayerGameTest.java) covers checkmate elimination, retained pieces, the last-survivor win, skipped turns, and multiple immobile opponents.
- [`CrossRegionAndStalemateTest.java`](../../tests/jchess/CrossRegionAndStalemateTest.java) continues to cover regional stalemate behavior and history.
- [`ResignationTest.java`](../../tests/jchess/ResignationTest.java) covers active and out-of-turn resignation, resignation while in check, the last-survivor win, and save/load replay.
- [`RegionalEnPassantTest.java`](../../tests/jchess/RegionalEnPassantTest.java) covers en-passant eligibility, capture, and history behavior.

## 9. Verification performed

The headless Maven suite was run from the repository root:

```text
JAVA_TOOL_OPTIONS=-Djava.awt.headless=true
mvn --batch-mode --no-transfer-progress clean test
```

Surefire reported 49 tests run, 0 failures, 0 errors, and 1 skipped. The skipped
`PawnPromotionWindowTest` requires a display.

## 10. Files to review

- [`Game.java`](../../joChess-1.0.1-sources/jchess/Game.java) — three-player elimination, winner selection, and resignation.
- [`Chessboard.java`](../../joChess-1.0.1-sources/jchess/Chessboard.java) — regional en-passant eligibility and capture history.
- [`Pawn.java`](../../joChess-1.0.1-sources/jchess/Pawn.java) — regional pawn direction used by en passant.
- [`ThreePlayerGameTest.java`](../../tests/jchess/ThreePlayerGameTest.java) — checkmate and winner behavior.
- [`ResignationTest.java`](../../tests/jchess/ResignationTest.java) — resignation behavior.
- [`RegionalEnPassantTest.java`](../../tests/jchess/RegionalEnPassantTest.java) — regional en-passant behavior.
