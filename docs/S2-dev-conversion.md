# Issue #12 · DEV three-player conversion

- **Starting DEV commit** `c3669dc9765ff055be006efa029d2383d435eeb9` (`Merge branch 'dev-swapnil' into 'DEV'`). The branch `12_PM_S2_3player_chess` started at this commit with zero commits ahead or behind `origin/DEV`.
- **Team rules** [S1 Three-Player Chess Rules](three-player-rules.md), D1–D4, with the Issue #12 clarifications that specify three 8×4 regions and retention of non-king pieces after stalemate.
- **Java target** Java 8 compiler and runtime. Step 1 used Oracle JDK 21.0.2 with Maven 3.9.16 and `--release 8`.
- **Open decisions**
  - Seam pairings, direction changes and center transitions, including pawn heading and promotion edges.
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
