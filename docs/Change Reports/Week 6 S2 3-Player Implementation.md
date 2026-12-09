# Issue #12 · DEV three-player conversion

- **Starting DEV commit** `c3669dc9765ff055be006efa029d2383d435eeb9` (`Merge branch 'dev-swapnil' into 'DEV'`). The branch `12_PM_S2_3player_chess` started at this commit with zero commits ahead or behind `origin/DEV`.
- **Team rules** [S1 Three-Player Chess Rules](three-player-rules.md), D1–D4, with the Issue #12 clarifications that specify three 8×4 regions and retention of non-king pieces after stalemate.
- **Java target** Java 8 compiler and runtime. Step 1 used Oracle JDK 21.0.2 with Maven 3.9.16 and `--release 8`.
- **Open decisions**
  - Regional promotion destinations and en passant eligibility when the next player moves, is skipped, or is eliminated.
  - The removal policy for a checkmated or resigning player, legacy two-player imports, and automatic draw rules.

#### Later update — 2026-12-07 (`17_SJ_S7_special_rules`)

S7 resolved the checkmate, resignation, turn-skipping, and en-passant questions
listed here. Details are recorded next to the corresponding questions below.
Legacy two-player imports and automatic draw rules remain open.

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

At the end of Step 4, local New Game started three human players with standard pieces, a randomly chosen starter, and clockwise turns. Pieces could move within their region and castle on a clear and safe home rank. The photo supplied the visual layout. Step 5 records the subsequent confirmation of seam movement and automatic stalemate.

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

## Step 5 · Cross-region play, stalemate, and merge request verification

### DEV comparison

GitLab reported `refs/heads/DEV` at `c3669dc9765ff055be006efa029d2383d435eeb9`, matching `origin/DEV` and the merge base of `d8823e133d155b39bed173850949d9e04ca868b6`. The proposed branch comparison with `--ignore-space-at-eol` covers 23 files, all Java sources or this record. The tracked `tests/` tree matches DEV exactly. The comparison contains no IDE metadata, ZIPs, `test-output/`, or generated build files. The four existing commits are `ba50dcb`, `13a7420`, `774e6cc`, and `d8823e1`. Cross-region play, automatic stalemate, and their verification form the proposed fifth commit.

The Swing New Game flow instantiates DEV's `Game` with the regional board. `Chessboard.getSquare` resolves a polygon hit to a live `Square`, and `Game.mousePressed` calls `Game.playMove`. It validates the active owner and the piece's legal destinations, then calls `Chessboard.move`. That method applies the move and records it through `Moves.addMove` before `Game` advances the turn. The three-player save loader replays the same move path. The JAR still enters through `jchess.JChessApp`.

### Confirmed rules and history

- **Seams.** At rank 4, files a–d lead to the next region in White → Black → Neutral order, and e–h lead to the previous region. Files pair as a↔h, b↔g, c↔f, and d↔e. Both local movement components reverse on crossing. For example, a rook can follow White c3 → White c4 → Black f4 → Black f3. It stops at the first occupied cell and can capture an opposing non-king piece there.
- **Center.** The diagonal from d4 through the center can reach d4 in either neighboring region. The e4 diagonal similarly branches to both other e4 cells. An occupied cell stops its branch independently. Sliding pieces, king steps, pawn advances and attacks, and the axial and diagonal legs of knight jumps use the same `BoardTopology` transitions. A crossed pawn continues toward the opponent region's outer rank.
- **Automatic stalemate.** At the start of a turn, a safe king and no legal moves eliminate the incoming player. Their king is removed and the remaining pieces stay on their cells. The retained pieces block rays and can be captured by either active player. They no longer contribute attacks. The game checks the next surviving player in clockwise order, with threats recalculated from the remaining active sides, and awards the win when one king remains.
- **History and saves.** A stalemate removal is a separate action following the triggering move. Undo or Redo can step across either action, and a save restores the exact history cursor, including an elimination still available for redo. The v2 save format stores how much of an imported v1 timeline was played under the old within-region movement rules so that it remains replayable after re-saving. Live play after loading uses the confirmed rules.

### Verification

| Check | Result |
| --- | --- |
| Clean tracked-only package | Copied the 181 tracked paths with the proposed production edits into a clean directory, excluding every local test. Ran `mvn --batch-mode --no-transfer-progress clean package` using Maven 3.9.16 and Oracle JDK 21.0.2 on arm64 macOS with display access. All 10 DEV-tracked Surefire tests passed with zero failures, errors or skips, including the Swing promotion-window test. All 10 standalone checks in the tracked `BoardSetupTest` also passed. |
| CI artifact and Java target | The build created a nonempty `target/MyOpenChess-standalone.jar`, matching the path in `.gitlab-ci.yml`. The POM compiles with `--release 8`. All 75 application classes have class-file major version 52, and the 121 bundled library classes have major version 49. The manifest declares `Java-Version: 8` and `Main-Class: jchess.JChessApp`. A GitLab runner result for this revision has yet to be verified. |
| Standalone JAR from an empty directory | Launched the clean artifact with `java -jar` from an initially empty directory. A temporary Java agent drove the Swing menus, board clicks and file dialogs. New Game showed 96 hit targets. A pawn advanced from its standard starting square, crossed a seam after clockwise turn changes, and survived Undo and Redo. Save and Load restored its crossed position, original starter, current player, history, and game status. Oracle Java `21.0.2+13-LTS-58` ran the JAR. A Java 8 runtime was unavailable locally. |
| Local-only regression checks | All 42 JUnit tests passed against the clean JAR. They covered 24 directed rook crossings across all three seams, cross-region capture and check, both center branches in all three regions, neutralization and capture of retained pieces, victory, and undo/redo and save/load across a seam move and elimination. Swing also verified all 96 cells and a legal seam click at 800×600 and 1080×810. Four pre-seam three-player saves restored the cursor and redo, castling, an elimination with continued play, and a winner. |

### Rules pending team decisions

- **Regional promotion.** Confirm which opposing edge squares trigger promotion.

#### Later update — 2026-12-07 (`17_SJ_S7_special_rules`)

D5 specifies the back rank of an opponent's region and use of the existing
`PromotionChooser`. Three-player promotion is deferred to Milestone 2 because
regional move history and save/load do not preserve the selected piece. Manjit's
exact D5 wording approval remains required before merge.

- **Regional en passant.** Confirm the eligible active turn and what happens if the next player declines, is skipped, or is eliminated.

#### Later update — 2026-12-07 (`17_SJ_S7_special_rules`)

D6 limits en passant to the next player's immediately following move in the
same region. If that move does not capture en passant, the opportunity expires.
History supports undo, redo, and save/load. Manjit's exact D6 wording approval
remains required before merge.

- **Checkmate.** Check and mate can be identified. Confirm the removal policy for a checkmated player and their pieces before enabling automatic mate elimination.

#### Later update — 2026-12-07 (`17_SJ_S7_special_rules`)

A checkmated player is eliminated by removing their king immediately; their
other pieces remain as blockers. Eliminated players' turns are skipped, and all
opponents made immobile by the same move are resolved before choosing a winner.

- **Resignation.** Confirm how the resigning player's remaining pieces are handled before applying regional resignation.

#### Later update — 2026-12-07 (`17_SJ_S7_special_rules`)

Only the active player may resign, including while in check. The king is removed,
the player's other pieces remain as blockers, and the last surviving king wins.

**Still open:** the exact automatic draw rules and the policy for importing
legacy two-player saves. S7 did not implement either.

## Issue #13 · Three-player regression tests

### Before

The tracked-only Maven build ran 10 existing JUnit tests. The three-player regression tests were available only in the local working copy, so GitLab CI could not run them.

### After

| Test file | Coverage | Passed locally |
| --- | --- | ---: |
| `tests/jchess/BoardTopologyTest.java` | All 96 distinct regional cells, coordinate bounds, region IDs on copied squares, and the classic 8×8 lookup. | 4 |
| `tests/jchess/RegionalBoardGeometryTest.java` | Stable cell IDs under 120-degree rotation, four shared edges per neighboring region pair, a playable center, and an unplayable surround. | 2 |
| `tests/jchess/CrossRegionAndStalemateTest.java` | Crossings both ways at all three seams, cross-region captures and checks, center diagonal branches, automatic stalemate and continued play, victory, and undo/redo and save/load across seam moves and elimination. It also checks that a legacy three-player save can be continued with a seam move and saved again. | 8 |
| `tests/jchess/ThreePlayerGameTest.java` | Starting positions, randomized first player, clockwise turns, king safety against both opponents, legal captures, and continued play after stalemate. | 11 |

### Why

Once these sources are committed, Surefire will discover them during GitLab CI's existing Maven package job. The rook capture test, for example, verifies that a white rook on c3 crosses into Black's region, captures the first opposing piece on f3, and puts the black king in check. If a change blocks that legal crossing or lets the rook pass through the occupied square, the test will fail in CI.

### Verification

Ran the following in a clean copy containing the files tracked at `b9a5461` and the four proposed test sources, using Maven 3.9.16 and Oracle JDK 21.0.2.

```sh
export JAVA_TOOL_OPTIONS='-Djava.awt.headless=true'
mvn --batch-mode --no-transfer-progress clean test
```

Surefire reported **35 tests, 34 passed, 0 failures, 0 errors, and 1 skipped**. All 25 new tests passed. The existing `PawnPromotionWindowTest` requires a display and was skipped in headless mode.

**GitLab CI is pending** until the pushed Issue #13 commit runs.
