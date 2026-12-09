# Week 6 Ex6 Deliverables (Issue #19)

## Goal
Do what Ex6 asks beyond tests written with each feature: a mocking framework in a test, a written
explanation of Dependency Inversion, Javadoc for the new public classes, and unit test results in CI.

## What changed
- `pom.xml`: adds Mockito (`mockito-core` 4.11.0) as a test-only dependency. It is not part of the
  standalone jar. Version 4.x is used because the project compiles for Java 8.
- `tests/jchess/GameApiMockTest.java`: four tests for `GameApi` with a fake (mocked) `GameService`.
- `GameApi.java`, `GameService.java`, `WebMain.java`: Javadoc added where it was missing. Only comments
  changed, no code.
- `.gitlab-ci.yml`: the build job now publishes the JUnit result files, so GitLab shows the test results
  on the pipeline and the merge request ("Tests" tab).

## Dependency Inversion, in plain words
`GameApi` is the part that talks HTTP. It does not build its own game. Its constructor takes a
"supplier", a small function that hands it a game when one is needed. The normal startup hands it a real
`GameService`. A test can hand it something else.

Without this, `GameApi` would write `new GameService()` inside itself. Every test of the web layer would
then also run the whole chess engine: slow, random (a random player starts) and unable to force rare
cases such as "the engine crashes". With the supplier, the web layer depends on "something that plays
moves", not on one fixed class. The mock is that something.

Benefits seen in the tests:
- The web layer is tested alone. A failing chess rule cannot fail a web test, and the reverse.
- Rare cases are easy: the mock is told to refuse a move with a reason, or to crash. The test then checks
  that `GameApi` answers 400 with the reason, or 500 without leaking the internal message.
- The test can check what was passed on: the six numbers of a move reach `GameService.move` unchanged,
  and reading a game never plays a move.
- The engine can change later (for example Swapnil's end-of-game rules in MR !16) without touching these tests.

The existing `GameApiTest` keeps testing the real pair together; the new tests cover the web layer alone.
No DI framework (such as Spring) is used. A supplier passed to the constructor is enough here, and the
issue only asks for one if it is confirmed as required.

## Tests
`GameApiMockTest`:
1. A move request reaches `GameService.move(0, 1, 1, 0, 1, 2)` with the same numbers and answers 200.
2. A refused move (reason "This piece cannot move there") answers 400 and shows the reason.
3. An unexpected crash inside the service answers 500 and does not show the internal message.
4. Reading a game returns the state from the service and never calls `move`.

## Scope of the Javadoc
"New code" means the classes added for the web service: `GameApi`, `GameService` (with its `Cell` and
`State`) and `WebMain`. `javadoc -Xdoclint:all` reports no warning on these three files. Older classes were
not changed, to avoid conflicts with other open branches.

## Checks
- `mvn clean package` with `-Djava.awt.headless=true` on DEV (e1021235) plus this change: 50 tests, 0 failures,
  0 errors, 1 skipped (`PawnPromotionWindowTest` needs a display).
- Check that the mock test can fail: with `GameApi` changed to answer 418 instead of 400, test 2 fails.
