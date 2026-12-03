# Promotion Rules Separation Walkthrough

This report explains what the pawn-promotion code did before the change, exactly
what changed, why it changed, and how the new behavior is tested. It is written
as a walkthrough for someone new to this Java project.

## 1. The design problem

Pawn promotion happens when a pawn reaches the final row of the board. The player
must choose whether the pawn becomes a queen, rook, bishop, or knight.

Before this change, that decision was split across the application without a
dedicated rule object:

- `PawnPromotionWindow` knew the four button choices and stored the player's
  result.
- `JChessView` knew how to open that Swing dialog and return `promotionBox.result`.
- `Chessboard` knew the promotion piece names while creating the replacement
  piece.
- The `Chessboard` fallback branch treated any selection other than Queen, Rook,
  or Bishop as Knight, because it had no independent rejection step.

This created two concerns in the same flow:

1. **Rules:** Which piece names are valid promotion choices?
2. **Selection:** How does the player choose one of those pieces?

The ticket asks to separate these concerns and to test the rules without opening
Swing. The implementation now uses `PromotionPolicy` for allowed values and a
separate `PromotionChooser` boundary for player selection.

## 2. Branch

The work was implemented on branch `8_SJ_S3_Promotion_Rules`.

## 3. What the code did before

### The promotion dialog

See [`PawnPromotionWindow.java`](../../joChess-1.0.1-sources/jchess/PawnPromotionWindow.java).
It was a `JDialog` containing four image buttons: Queen, Rook, Bishop, and Knight.
When a button was pressed, `actionPerformed(ActionEvent)` stored a capitalized
piece name in the public `String result` field:

- Queen button -> `"Queen"`
- Rook button -> `"Rook"`
- Bishop button -> `"Bishop"`
- Any other source -> `"Knight"`

The `"Any other source"` branch had an important weakness: it was not an explicit
Knight check. If the dialog received an unexpected action source, it still
treated the result as Knight. The normal UI only supplied the four intended
buttons, but the code did not have a rule layer guarding against invalid values.

The dialog also hid itself after a button action. It did not expose allowed
choices to an abstraction; the buttons themselves were the source of truth.

### The view wrapper

See [`JChessView.java`](../../joChess-1.0.1-sources/jchess/JChessView.java).
`showPawnPromotionBox(String color)` reused one `PawnPromotionWindow`, changed
the piece icons for the pawn's color, used `JChessApp.getApplication().show(...)`
to display it, and returned `promotionBox.result`.

This wrapper was responsible for Swing display but also defined no independent
validation or chooser abstraction.

### The board transformation

See [`Chessboard.java`](../../joChess-1.0.1-sources/jchess/Chessboard.java).
After a pawn move reached row `0` or row `7`, the board:

1. Determined `"W"` or `"B"` for the piece icons.
2. Called `JChessApp.jcv.showPawnPromotionBox(color)`.
3. Compared the returned string with `"Queen"`, `"Rook"`, and `"Bishop"`.
4. Created a Queen, Rook, or Bishop for an exact match.
5. Otherwise created a Knight.

The final fallback meant that an invalid string could silently become a Knight.
This also made promotion rules less explicit because valid names were repeated
across the dialog and board code.

## 4. The new promotion policy

The new
[`PromotionPolicy.java`](../../joChess-1.0.1-sources/jchess/PromotionPolicy.java)
owns the allowed promotion values.

It defines these choices in one ordered, unmodifiable list:

```text
Queen, Rook, Bishop, Knight
```

The policy provides the following operations:

- `allowedChoices()` returns the complete list.
- `isAllowed(String choice)` checks whether a value is one of the four allowed
  names and rejects `null`.
- `isValidChoice(String choice)` is an alternative boolean validation entry point.
- `validateChoice(String choice)` throws `IllegalArgumentException` for an invalid
  value.
- `requireValidChoice(String choice)` validates a value and returns it unchanged
  when valid.

The policy is a final utility class with a private constructor. It has no Swing
dependency and does not need to construct a chessboard or open a window.

Keeping the list unmodifiable prevents callers from changing the policy's shared
choice list. Callers that need to present or test choices receive the same
canonical values.

## 5. The separate chooser abstraction

The new
[`PromotionChooser.java`](../../joChess-1.0.1-sources/jchess/PromotionChooser.java)
defines:

```java
String choose(List<String> allowedChoices);
```

This interface separates **asking for a selection** from **deciding whether a
selection is valid**.

`PromotionPolicy` supplies the allowed list. A chooser receives that list and
returns a player's selected name. A separate implementation could use Swing,
the console, a test fake, or a network game UI without moving the rule list into
that implementation.

## 6. How the Swing dialog implements selection

[`PawnPromotionWindow.java`](../../joChess-1.0.1-sources/jchess/PawnPromotionWindow.java)
now implements both `ActionListener` and `PromotionChooser`.

The normal choices remain the same. The dialog still contains the Queen, Rook,
Bishop, and Knight buttons, and the user still sees pieces of the correct color.

The button handling is now explicit:

- The Queen button sets `"Queen"`.
- The Rook button sets `"Rook"`.
- The Bishop button sets `"Bishop"`.
- The Knight button sets `"Knight"`.
- An unexpected action source no longer implicitly produces a piece name.

After a source is handled, the dialog asks `PromotionPolicy.isAllowed(result)`
before closing. This ensures a recognized button action closes the dialog while
an unknown source does not silently create a Knight.

The new `choose(List<String> allowedChoices)` method:

1. Clears the previous result so reused dialog state cannot leak an old choice.
2. Shows or hides each button according to the supplied allowed choices.
3. Displays the modal dialog.
4. Validates the result through `PromotionPolicy`.
5. Returns the selected value.

The dialog receives policy choices through the interface rather than defining
the list itself. It remains responsible only for selecting a value and displaying
the choice; validation is provided by `PromotionPolicy`.

## 7. How the view and board changed

### `JChessView`

See [`JChessView.java`](../../joChess-1.0.1-sources/jchess/JChessView.java).
The old sequence displayed the dialog directly and read `promotionBox.result`.
It now calls:

```java
return promotionBox.choose(PromotionPolicy.allowedChoices());
```

That change makes `JChessView` pass the centralized policy choices into the
dialog chooser.

### `Chessboard`

See [`Chessboard.java`](../../joChess-1.0.1-sources/jchess/Chessboard.java).
The board now validates the dialog's return value before transforming the pawn:

```java
String newPiece = PromotionPolicy.requireValidChoice(
        JChessApp.jcv.showPawnPromotionBox(color));
```

There is no replacement of an invalid result with Knight at this boundary.
Invalid `null`, empty, or unknown values now throw
`IllegalArgumentException`. The existing four `if`/`else if` branches still
construct the normal promoted piece classes.

## 8. Before and after behavior

| Case | Before | After |
|---|---|---|
| Queen chosen | Creates Queen | Creates Queen |
| Rook chosen | Creates Rook | Creates Rook |
| Bishop chosen | Creates Bishop | Creates Bishop |
| Knight chosen | Creates Knight | Creates Knight |
| `"King"` returned | Silently creates Knight | Rejected by `PromotionPolicy` |
| `"Pawn"` returned | Silently creates Knight | Rejected by `PromotionPolicy` |
| `null` or `""` returned | Could be treated as Knight | Rejected by `PromotionPolicy` |
| Unexpected dialog action source | Stored `"Knight"` | Explicitly does not close or store Knight |

The normal player-visible behavior is unchanged. The behavior for invalid values
is deliberately stricter.

## 9. Headless tests

See
[`PromotionPolicyTest.java`](../../tests/jchess/PromotionPolicyTest.java).
The tests exercise `PromotionPolicy` directly and do not construct or open
`PawnPromotionWindow`, `JDialog`, or `JFrame`.

The test suite covers:

1. The policy exposes exactly Queen, Rook, Bishop, and Knight in that order.
2. Each normal piece name is accepted.
3. King, Pawn, `null`, and an empty string are rejected.
4. `validateChoice("King")` throws `IllegalArgumentException`.

The test is intentionally headless: it is suitable for running in a build
environment without a graphical display. It verifies rule behavior independently
of Swing.

## 10. Verification performed

The Maven test suite was run from the repository root:

```text
mvn test
```

The result was:

- 8 tests run
- 0 failures
- 0 errors
- 0 skipped
- Maven build success

The suite includes the existing five `GameFileServiceTest` tests and the three
new promotion-policy tests.

## 11. Files to review

- [`PromotionPolicy.java`](../../joChess-1.0.1-sources/jchess/PromotionPolicy.java)
  — central allowed-choice and validation rules.
- [`PromotionChooser.java`](../../joChess-1.0.1-sources/jchess/PromotionChooser.java)
  — UI-independent selection boundary.
- [`PawnPromotionWindow.java`](../../joChess-1.0.1-sources/jchess/PawnPromotionWindow.java)
  — Swing implementation of the chooser.
- [`JChessView.java`](../../joChess-1.0.1-sources/jchess/JChessView.java)
  — passes policy choices to the dialog.
- [`Chessboard.java`](../../joChess-1.0.1-sources/jchess/Chessboard.java)
  — validates the returned choice before constructing the piece.
- [`PromotionPolicyTest.java`](../../tests/jchess/PromotionPolicyTest.java)
  — headless policy tests.
