# Week 5: Information Hiding in Settings

This report describes the Settings encapsulation work for Week 5's
Information Hiding exercise. The change replaces direct access to mutable
configuration fields with a small API while keeping the existing game setup
and runtime behavior.

## 1. The design problem

Before the change, [`Settings.java`](../../joChess-1.0.1-sources/jchess/Settings.java)
exposed game configuration as public fields. Other classes could directly read
or assign values such as game type, board orientation, rendering preferences,
players, and clock state. This made the representation part of the public
interface and allowed related values to be updated separately.

The time limit was one example: callers had to update `timeForGame` and
`timeLimitSet` independently. A caller could therefore set a duration without
enabling the clock, or enable the clock without setting a duration.

## 2. Branch

The work was implemented on branch
`27_SJ_W5_Encapsulate_Mutable_Game_Settings-InfoHiding`.

## 3. The Settings API

All instance fields in `Settings` are now private. Callers use accessors to
read settings and named methods to change configuration:

- `getGameMode()` / `setGameMode(...)`
- `getGameType()` / `setGameType(...)`
- `isUpsideDown()` / `setUpsideDown(...)`
- `isRenderLabels()` / `setRenderLabels(...)`
- `isRunningChat()` / `setRunningChat(...)`
- `isRunningGameClock()` / `setRunningGameClock(...)`
- `getPlayerWhite()` and `getPlayerBlack()` to access the configured players
- `getTimeForGame()` and `isTimeLimitSet()` to read clock configuration

Time-limit changes are grouped into `setTimeLimit(seconds)` and
`clearTimeLimit()`. Setting a limit updates both the duration and enabled
state; clearing it resets the duration to zero and disables the limit.

## 4. Updating callers

Callers were migrated to use the Settings API instead of reading or writing
its fields directly. This includes local game setup, game and move
coordination, board orientation and rendering, clock initialization, and
network player settings in both server implementations.

The refactor changes how settings are accessed, not the intended game
configuration. Existing defaults remain unchanged, and local/network setup
continues to assign the same game types, orientations, players, and time
limits.

## 5. Tests and verification

[`SettingsTest.java`](../../tests/jchess/SettingsTest.java) verifies that
setting a time limit enables it and records the duration, and that clearing a
limit disables it and resets the duration.

Run the full test suite from the repository root with:

```text
mvn test
```

The latest run completed with **10 tests, 0 failures, 0 errors, 0 skipped**.

## 6. Files to explore

- [`Settings.java`](../../joChess-1.0.1-sources/jchess/Settings.java) —
  private settings state and its accessors and configuration methods.
- [`DrawLocalSettings.java`](../../joChess-1.0.1-sources/jchess/DrawLocalSettings.java) —
  local game configuration through the Settings API.
- [`Game.java`](../../joChess-1.0.1-sources/jchess/Game.java) —
  game setup, player access, and local/network behavior.
- [`GameClock.java`](../../joChess-1.0.1-sources/jchess/GameClock.java) —
  clock configuration and player display.
- [`SettingsTest.java`](../../tests/jchess/SettingsTest.java) —
  focused time-limit API test.
