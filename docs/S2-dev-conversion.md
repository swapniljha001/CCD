# Issue #12 · DEV three-player conversion

- **Starting DEV commit** `c3669dc9765ff055be006efa029d2383d435eeb9` (`Merge branch 'dev-swapnil' into 'DEV'`). The branch `12_PM_S2_3player_chess` started at this commit with zero commits ahead or behind `origin/DEV`.
- **Team rules** [S1 Three-Player Chess Rules](three-player-rules.md), D1–D4, with the Issue #12 clarifications that specify three 8×4 regions and retention of non-king pieces after stalemate.
- **Java target** Java 8 compiler and runtime. Step 1 used Oracle JDK 21.0.2 with Maven 3.9.16 and `--release 8`.
- **Open decisions**
  - Movement across the drawn seams and central junction, including cell transitions, pawn heading and promotion edges.
  - Whether retained pieces can attack or be captured, which checkmate removal rule applies under D3, and what happens to a resigning player's non-king pieces under D4.
  - The en passant window when the next player moves or is eliminated, handling old two-player saves, and automatic draw rules.

Issue #12 originally described an import. The revised scope converts the game and build already in DEV.

## Step 1 · Board and baseline

### Before

`Chessboard` allocated a single `Square[8][8]`. Its `getSquareAt(x, y)` checked the fixed range `0..7`, and `Square` stored only two coordinates. The copy constructor used by move history kept those two coordinates.

### After

- `joChess-1.0.1-sources/jchess/BoardTopology.java` defines the regional dimensions and coordinate bounds independently of occupants and Swing rendering. The three-player layout has three regions, each with eight files and four ranks.
- `joChess-1.0.1-sources/jchess/Chessboard.java` allocates one live `Square` per regional coordinate. `getSquareAt(region, file, rank)` returns that square or `null` for an invalid coordinate. The existing constructor and two-argument lookup use the DEV 8×8 shape for the current game while three-player setup and movement are pending.
- `joChess-1.0.1-sources/jchess/Square.java` stores immutable region, file and rank coordinates. The copy constructor carries the region along with the local coordinates.
- `tests/jchess/BoardTopologyTest.java` checks all 96 cells, every regional edge, copy lookup and compatibility with the current 8×8 constructor.

### Why

Every cell needs an unambiguous address for setup, movement, and history. For example, file 4 and rank 3 appear in every region. Adding the region to the address means a copied move destination can resolve to the original live square in region 2 even when another region has a piece at the same local coordinates.

D1 gives the 96-cell target and leaves exact geometry open. To define the three seams, the board specification needs to identify the edge segments connecting each pair of regions and the corresponding cell order along them. It also needs to specify the direction carried across each seam, the diagonals at the central junction, and how the pawn's forward direction and promotion edges are determined. The regional boundary tests verify valid addresses. Seam traversal and seam tests await those decisions.

### Verification

The commands were run with `JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home` and the Maven executable at `/Applications/IntelliJ IDEA.app/Contents/plugins/maven-plugin/lib/maven3/bin/mvn`.

| Check | Untouched DEV baseline | Step 1 |
| --- | --- | --- |
| `mvn --batch-mode --no-transfer-progress clean package` | First sandboxed attempt aborted in the fork running `PawnPromotionWindowTest` (exit 134). The display-enabled rerun packaged successfully with 10 tests, 0 failures, 0 errors, 0 skipped. | Display-enabled build packaged successfully with 14 tests, 0 failures, 0 errors, 0 skipped. The total includes 4 new board tests. |
| `java -cp target/test-classes:target/classes jchess.BoardSetupTest` | All 10 standalone checks passed. | All 10 standalone checks passed. |
| `test -s target/MyOpenChess-standalone.jar` | Passed. | Passed. |
| `javap -verbose -classpath target/MyOpenChess-standalone.jar` on the board classes | `Chessboard` reported class-file major version 52. | `BoardTopology`, `Chessboard` and `Square` reported class-file major version 52. |

Java 8 JAR execution, application gameplay, and a pipeline for the Step 1 commit are unverified.

## Step 2 · Setup and core rules

### Before

At `ba50dcb`, the board could allocate three regions, while `Game.newGame` still placed two sets of pieces on the classic board and always started White. `Game.switchActive` alternated White and Black. Clicks and incoming classic network moves each validated moves separately. Piece classes generated moves with fixed 8×8 coordinates. `King.isSafe` scanned for threats by piece type, and `Chessboard.getKingStatus` took a board-wide snapshot to recover from temporary moves during that analysis.

### After

| Files under `joChess-1.0.1-sources/jchess/` | Change |
| --- | --- |
| `BoardSetup.java`, `Player.java`, `Settings.java` | Add regional placements and a neutral player. Each home region gets its standard back rank at rank 0 and eight pawns at rank 1, facing increasing local ranks. The setup reuses the existing piece factory in `Chessboard`. |
| `Game.java` | `newGame` chooses one random starter per regional game and retains it in memory. `switchActive` cycles White → Black → Neutral in region order and skips players whose king is gone. The last active player wins. `playMove` replaces the duplicated validation and exception-based input handling in the click and classic network paths. The classic click path still presents the original mate and draw dialogs. |
| `Piece.java`, `Bishop.java`, `Knight.java`, `Queen.java`, `Rook.java` | Shared ray and step helpers replace the repeated direction loops and color-specific king lookups. Queen uses the same straight rays as Rook and diagonal rays as Bishop. Rays include the first occupied square for threat detection and stop there. `allMoves` filters the resulting targets through the shared occupancy and king-safety checks. |
| `King.java`, `Chessboard.java` | Replace King's dedicated, per-piece threat scans and temporary-move routines with attack generation on each piece and one board probe. The probe temporarily moves the piece, including the king when it is the mover, and restores the source, destination and mover's square reference in `finally`. The board tracks kings by color and checks attacks from every active opponent. A king's square can be attacked, and move validation rejects king captures. `getKingStatus` classifies mate or stalemate by checking the player's legal moves and king status. |
| `Pawn.java` | Replace the duplicated up/down and White/Black paths with the player's direction, empty forward squares and diagonal attacks. A regional double step starts on the pawn's home rank and in its home region, with both squares clear. The classic en passant candidate check uses the existing vulnerable-pawn reference. |
| `Moves.java` | Reuse DEV's `Moves.addMove` and `Move` records. The copied source and destination retain their regions and regional checking moves can be marked `+`. Starting a game clears the move lists and table. The on-screen table and notation still use the classic format. |

Step 2 exposes the regional game through `Game(BoardTopology.THREE_PLAYER, Random)` for core-rule tests. The New Game menu, board rendering and hit testing, regional undo/redo, and save/load are planned for Step 4. Regional offsets stop at each boundary, so check, mate and stalemate classification is provisional at seams. Automatic regional elimination awaits the complete move graph. An explicitly confirmed stalemate can remove the player's king, keep their other pieces in place and advance the turn. If two kings remain it pauses play while the team decides how retained pieces interact. If one king remains it records the winner and blocks play. Mate and resignation removal policies remain open as recorded above.

### Why

For example, Neutral moves its pawn from `(2, 0, 1)` to `(2, 0, 3)`, using `(region, file, rank)` coordinates. `Game.playMove` checks that both squares are live and that Neutral owns the pawn. `Pawn.allMoves` applies the existing forward and opening-double-step rules through `Chessboard.offset`. `Piece.addIfKingSafe` invokes the adapted DEV move probe in `Chessboard.isKingSafeAfterMove`. `King.isChecked` now checks piece attacks from both active opponents. `Chessboard.move` then uses DEV's board update and `Moves.addMove` records the move before `Game.nextMove` hands the turn to White. The debugger observed candidate rank `3`, the temporary board update during the probe and White as the next active player. The test asserts that both history squares preserve region `2`.

### Special moves carried forward

- **Castling.** `King.addClassicCastling` keeps the classic moved flags, clear path, and checks on the origin, transit, and destination. `Chessboard.move` already relocates the rook and `Moves` records the castle. Adapt the home-region paths and rook relocation to the confirmed board and check each king square against both opponents.
- **En passant.** `Pawn.allMoves` and `Chessboard.move` retain the classic vulnerable-pawn bookkeeping, capture and history flag. Confirm which active turn is eligible, including when a player is eliminated or skipped. Use regional coordinates for the landing and captured-pawn squares and remove the captured pawn during the king-safety probe.
- **Promotion.** The DEV trigger still uses classic ranks 0 and 7 in `Chessboard.move`. Confirm regional promotion edges and pawn heading after a seam crossing. Reuse `PromotionPolicy`, the chooser in `JChessView` and `PawnPromotionWindow`, and the promoted-piece history field for the regional path.

### Verification

The previous Step 2 session completed the focused Maven run with 12 `ThreePlayerGameTest` tests and four `BoardTopologyTest` tests passing. The session was interrupted during the request to run the display-enabled full build, before it recorded any test output. The earlier sandbox abort in `PawnPromotionWindowTest.closeButtonIsConfiguredToDoNothing` was part of the Step 1 baseline.

| Check | Result |
| --- | --- |
| `mvn --batch-mode --no-transfer-progress -Dsurefire.timeout=60 clean package` | Maven 3.9.16 with Oracle JDK 21.0.2 and `--release 8`. Display-enabled run passed all 26 tests with zero failures, errors or skips, including all 12 tests in the preserved `ThreePlayerGameTest.java` and the Swing promotion-window test. |
| `java -Djava.awt.headless=true -cp target/test-classes:target/classes jchess.BoardSetupTest` | All 10 standalone checks passed. |
| Stalemate guard check against the packaged classes | The explicit stalemate action rejected a side with legal moves and a checkmated side. In both cases the active player and king stayed in place. |
| Inspect `target/MyOpenChess-standalone.jar` | All 70 application classes have major version 52. Bundled dependencies have major version 49. The manifest declares `jchess.JChessApp` as the entry point. |

Java 8 runtime execution of the JAR, menu-driven three-player gameplay, and CI for Step 2 await verification.

## Step 3 · Special moves

### Before

At `13a7420`, only the classic board offered castling, promotion or en passant. Castling moved the rook through a second call to `Chessboard.move`, then replaced its notation with the castle. The en passant safety probe left the captured pawn in place, and the classic eligibility could survive a king or rook move. `Move` inferred whether a pawn had promoted from the classic end ranks.

### After

| Files under `joChess-1.0.1-sources/jchess/` | Change |
| --- | --- |
| `King.java`, `Chessboard.java` | Apply D2's standard castling rules on each player's home rank. Require an unmoved king and a same-owner unmoved corner rook with an empty path. Check attacks from every active opponent on the king's origin, transit square and destination. The final safety probe includes the rook's new position. |
| `Chessboard.java`, `Move.java`, `Moves.java` | Apply the king and rook together, record one move and one notation entry, and reverse or replay both board changes as a unit. The live squares resolve from their regional coordinates. The existing `Game.playMove` flow advances the turn once. |
| `Pawn.java`, `Chessboard.java`, `Move.java`, `Moves.java` | Use the same en passant capture-square lookup for move generation, king safety and execution. The probe removes the captured pawn and restores it afterwards. History saves the pawn and its actual square. Classic eligibility ends after the next move, including a king or rook move. Regional eligibility stays disabled while the timing is open. |
| `Chessboard.java`, `Move.java` | Use DEV's `PromotionPolicy`, chooser and piece factory. Validate the choice before changing the board. History stores the actual promoted piece, so redo reuses it without prompting. The classic promotion edge follows the player's direction. A regional edge has to be designated by the board rules before it can trigger promotion. |

### Why

For example, Neutral can castle from `(2, 4, 0)` to `(2, 6, 0)` when both opponents leave the king's route safe. The rook moves from `(2, 7, 0)` to `(2, 5, 0)` with the same `Move` record. An attack by either opponent on `(2, 5, 0)` blocks the castle even if the destination is safe.

### Pending decisions

- **Pawn direction after a seam crossing.** If a pawn leaves its home region at rank 3, the seam map must say which square it enters and which local direction counts as forward there. That direction also controls its next diagonal captures.
- **Promotion destinations.** The rules must identify which edge squares in either opponent's region qualify after crossing. Reaching rank 3 in the pawn's own region leaves it a pawn.
- **En passant timing.** If White double-steps and Black declines a capture, can Neutral capture on the following turn? If Black is eliminated or skipped before moving, does Neutral inherit Black's opportunity? The proposed next-active-turn window is still open. Seam-dependent capture geometry also awaits the seam map.

New Game menu integration, regional turn restoration for undo/redo, and save/load remain in Step 4.

### Verification

| Check | Result |
| --- | --- |
| `mvn --batch-mode --no-transfer-progress -Dsurefire.timeout=60 clean package` | Oracle JDK 21.0.2 with Maven 3.9.16 and `--release 8`. The display-enabled build passed all 26 Surefire tests with zero failures, errors or skips. This includes 10 DEV-tracked JUnit tests, including the Swing promotion-window test, and 16 existing local-only tests in `BoardTopologyTest` and `ThreePlayerGameTest`. |
| `jchess.BoardSetupTest` standalone entry point | All 10 DEV-tracked setup checks passed. |
| `test-output/step3/SpecialMovesLocalTest.java` | All 11 new local-only JUnit checks passed against the packaged classes. They cover both castles in all three regions, attacks from either opponent, one history action with undo and redo, en passant safety and expiry, promotion choices and rejection, and the unconfirmed regional promotion edge. The source and class files are under the existing ignored `test-output/` directory. |
| Inspect `target/MyOpenChess-standalone.jar` | All 70 application classes have major version 52. Java 8 runtime execution and CI for Step 3 await verification. |

## Step 4 · Swing play, history, and saves

### Before

At `774e6cc`, New Game used the classic two-player local setup. Swing painted and hit-tested the 8×8 board. Regional undo advanced the turn instead of restoring the mover, and the text save only carried two names and classic move notation.

### After

| Files under `joChess-1.0.1-sources/jchess/` | Change |
| --- | --- |
| `DrawLocalSettings.java`, `NewGameWindow.java`, `JChessView.java`, `JChessTabbedPane.java` | New Game opens on local play with three editable names. Start opens and selects a regional `Game` tab. Save and Load use the existing Swing file choosers. The tab strip tolerates the platform withholding a tab's bounds while laying out the tabs. |
| `RegionalBoardGeometry.java`, `Chessboard.java`, `Game.java` | The reference photo supplies the top-down layout for the 96 live squares. Three 8×4 regions meet in a connected Y, with White at the bottom, Black upper left, and Neutral upper right. Neighboring arms share exact seam vertices and the board geometry repeats every 120 degrees. Java2D uses the same cell polygons for drawing, hit testing, selection and move highlights. The circular surround has no playable cells. Piece sprites stay upright and their blue, red and green bases distinguish the three owners. Clicks still reach `Game.playMove`, and the region, file, rank and player IDs remain stable in saves and history. The sidebar reports the starter, current player, check, paused play, eliminations and winner when applicable. |
| `Move.java`, `Moves.java`, `Chessboard.java`, `Game.java` | Show one history row per action with the acting player and region-qualified coordinates. Castling remains one action. Undo restores the mover and any changed player status, and redo advances to the next surviving player. A confirmed stalemate is a reversible history action that removes the king and retains the other pieces. Rewind uses the same turn restoration. |
| `GameFileService.java`, `Game.java` | Save player names, initial placement, original starter, the complete action list, and the current history cursor in a versioned UTF-8 format. On load, replay with the existing move validation and undo back to the cursor. This reconstructs the board, turn, eliminations and result, including actions still available for redo. The new tab is added only after the history has been validated. |

### Available rules and remaining decisions

Local New Game starts three human players with standard pieces, a randomly chosen starter, and clockwise turns. Pieces can use ordinary moves and opening pawn double steps within their current region, and players can castle on a clear and safe home rank. The board highlights check and legal destinations under the current rules. All inter-region moves and attacks remain disabled at the three shared seams and the central junction. The photo defines the visual layout and leaves those movements open. Regional promotion, en passant and automatic elimination remain pending. The result-restoration tests use prepared positions and a confirmed stalemate.

**Legacy two-player saves.** Import compatibility remains undecided. The three-player Load action gives an explicit error for a legacy file. DEV's legacy file-service methods and their tests remain available. The existing classic network path was outside the local conversion.

### Verification

| Check | Result |
| --- | --- |
| `mvn --batch-mode --no-transfer-progress -Dsurefire.timeout=60 clean package` | Maven 3.9.16 with Oracle JDK 21.0.2 and `--release 8`. The display-enabled build passed all 26 Surefire tests with zero failures, errors or skips. This includes 10 DEV-tracked JUnit tests and 16 previously local-only board and game tests. |
| `jchess.BoardSetupTest` standalone entry point | All 10 DEV-tracked setup checks passed. The tracked `tests/` tree matches `origin/DEV`. |
| `test-output/step4/RegionalBoardGeometryLocalTest.java` | Two local-only checks passed. They verified all 96 polygon IDs, 120-degree rotational symmetry, four shared edges per neighboring region pair, and a playable center. |
| `test-output/step4/Step4SwingLocalTest.java` | Five local-only tests passed against the packaged app. At window sizes 800×600 and 1080×810, they verified all 96 rendered cells and hit targets, continuous paint along all seams and at the center, ignored surround clicks, and rejection of a move across a shared edge. They also exercised the New Game menu, legal movement, turn advancement, Undo, Redo, Rewind, Save and Load, and single-action castling. |
| `test-output/step4/PreRevisionSaveLocalCheck.java` | Four pre-revision three-player saves restored successfully. The check verified the saved cursor and redo, Neutral's castling in region 2, the paused state, and the winner. |
| `test-output/step3/SpecialMovesLocalTest.java` | All 11 earlier local-only special-move checks passed against the packaged classes. |
| Inspect `target/MyOpenChess-standalone.jar` | All 74 application classes have major version 52. The Swing tests ran on JDK 21.0.2. Java 8 runtime execution and CI for Step 4 await verification. |
