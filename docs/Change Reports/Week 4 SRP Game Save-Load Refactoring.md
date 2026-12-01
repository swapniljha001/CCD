# Game Save/Load Refactoring Walkthrough

This report explains the changes made to separate saved-game file handling from
the `Game` class, along with the tests and project configuration added for them.
It is written as a walkthrough for someone new to this Java project.

## 1. The design problem: one class doing different jobs

The Single Responsibility Principle (SRP) says that a class should have one
cohesive responsibility: one main reason it would need to change.

Before the refactor, `Game` was responsible for coordinating an active chess
game and its Swing UI, and it also knew the details of the saved-game text
format. For example, it wrote the event, date, and player-name headers, opened
files, searched the file for player names and moves, and extracted values from
quoted header lines.

Those are related to saving a game, but they are separate concerns:

- `Game` coordinates the game and its user interface.
- A file service can own the saved-file format and file input/output.

The refactor separates the second responsibility without changing how callers
start saving or loading a game.

## 2. The new class: `GameFileService`

See [`GameFileService.java`](../joChess-1.0.1-sources/jchess/GameFileService.java).
It is a small, package-private helper dedicated to reading and writing the
game's saved-file format.

### Saving

`GameFileService.save(file, whiteName, blackName, moves)` receives the data it
needs as arguments. It does not reach into the `Game` object to find players or
the move list. That keeps the file service independent from the live game.

The method:

1. Gets the current date.
2. Builds the same text structure as before: `[Event]`, `[Date]`, `[White]`,
   `[Black]`, a blank line, then the move text.
3. Opens a `FileWriter` and writes the text.

The `try (...)` syntax is called **try-with-resources**. Java automatically
closes the writer when the block ends, even if writing reports an error. This
avoids leaving the file open.

### Loading

`GameFileService.load(file)`:

1. Opens the file with a `FileReader`, wrapped in a `BufferedReader` so the code
   can read one line at a time.
2. Finds the `[White ...]` line, then the `[Black ...]` line.
3. Extracts each name from between the quotation marks.
4. Finds the line beginning with `1.`, which is where this saved format's move
   text begins.
5. Returns the names and moves together in a `GameRecord`.

The `BufferedReader` is also in a try-with-resources block, so it is closed
automatically.

### Small helper methods and `GameRecord`

- `getLineWithVar(reader, prefix)` reads lines until one starts with the
  requested prefix. If the file ends before it finds the line, it reports a
  `ReadGameError`.
- `getValue(line)` returns the text between the first and last double quote.
  If the line has no valid quoted value, it reports a `ReadGameError`.
- `GameRecord` is a small data holder. It carries `whiteName`, `blackName`, and
  `moves` from the file service back to `Game`.

`IOException` represents a file input/output problem, such as a file that
cannot be opened. `ReadGameError` represents a file that does not contain the
expected saved-game data.

## 3. What remains in `Game`

See [`Game.java`](../joChess-1.0.1-sources/jchess/Game.java).

### Saving flow

`Game.saveGame(File)` remains the entry point used by the UI. It gathers the
two player names and the move text, then passes those values to
`GameFileService.save(...)`.

`Game` still handles the user-facing result:

- If saving fails, it displays the existing error dialog.
- If saving succeeds, it displays the success dialog.

So the UI does not need to know how the file is formatted or written.

### Loading flow

`Game.loadGame(File)` first asks `GameFileService.load(...)` to read and parse
the file. If reading or parsing fails, it displays the existing error message
and stops.

When loading succeeds, `Game` uses the returned `GameRecord` to:

1. Create a new tab titled with the two players' names.
2. Set up the players and mark this as a local loaded game.
3. Start a new board.
4. Restore the saved moves and repaint the board.

This part stays in `Game` because it coordinates application and UI state; it
is not just file parsing.

The existing `Game.getLineWithVar(...)` and `Game.getValue(...)` methods remain
as delegating methods. That preserves those method entry points while putting
the implementation in the new service.

## 4. How the refactor preserves behavior

- The saved file keeps the same headers and move-text layout.
- The UI continues to call `Game.saveGame(...)` and `Game.loadGame(...)`.
- `Game` still creates the tab and restores the loaded game.
- No chess move rules were changed.
- The file service now closes its reader and writer automatically.

The key change is **who owns file-format work**, not what the application does
when a user saves or loads.

## 5. Tests

See [`GameFileServiceTest.java`](../tests/jchess/GameFileServiceTest.java). It
contains five JUnit tests.

### Unit tests

Unit tests check a small piece of behavior in isolation:

1. A quoted header returns the expected player name.
2. A header without a quoted value is rejected.
3. The line-search helper finds a line with the requested prefix.

### Integration tests

Integration tests check multiple parts working together:

4. The service writes a real temporary file and loads it again. The test checks
   both player names, the moves, and the expected headers.
5. A file with a required player header removed is rejected.

JUnit's `TemporaryFolder` creates temporary test files and cleans them up,
instead of leaving sample save files in the repository.

Run the tests from the repository root with:

```text
mvn clean test
```

The most recent run reported **5 tests, 0 failures, 0 errors, 0 skipped**.

These tests verify the file service. They do not launch the Swing interface or
automate the complete tab-creation and board-restoration workflow.

## 6. Maven and Git setup

### `pom.xml`

The Maven configuration was updated to:

- Remove whitespace before the XML declaration. XML requires that declaration
  to be at the beginning of the file, and Maven could not parse the POM before
  this correction.
- Add JUnit 4.13.2 as a test-only dependency. It is available to tests but is
  not part of the application at runtime.
- Set `tests/` as Maven's test-source directory.
- Put build products and test reports in `test-output/`.

### `.gitignore`

`test-output/` is ignored so generated build files do not appear as source
changes. `Change Reports/` is also ignored as requested. The Markdown report
will remain in your local working copy, but Git will not include it in a
commit unless the ignore rule is changed or the file is explicitly force-added.

### `.gitattributes`

The attributes file asks Git to use Windows-style CRLF line endings for common
text formats, including `.java`, `.md`, `.xml`, `.yml`, `.yaml`, `.txt`, and
`.csv`. The general `text=auto` rule lets Git detect other text files while
avoiding line-ending conversion for binary files.

## 7. Files to explore

- [`Game.java`](../joChess-1.0.1-sources/jchess/Game.java) — game and UI
  coordination, including the save/load entry points.
- [`GameFileService.java`](../joChess-1.0.1-sources/jchess/GameFileService.java)
  — saved-file reading, writing, parsing, and returned data.
- [`GameFileServiceTest.java`](../tests/jchess/GameFileServiceTest.java) —
  focused tests for the extracted responsibility.
- [`pom.xml`](../pom.xml) — Java build and test configuration.
- [`.gitignore`](../.gitignore) and [`.gitattributes`](../.gitattributes) —
  generated-output exclusions and line-ending policy.
