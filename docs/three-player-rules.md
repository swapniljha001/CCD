# S1: Three-Player Chess Rules

**Owner:** Swapnil Jha  
**Status:** Accepted defaults with open implementation details  
**Scope:** The standard local three-player game for D1-D4

Later stories must cite this page instead of repeating these rules.

## D1 - Board

- Use a three-sided, non-donut board with no central hole.
- Pranav owns the final board artwork and theme. Keep the board geometry and theme independent from piece movement code.
- The board design should preserve the existing theme-selection concept and use a light, neutral, and dark square palette for each of the three sides.
- **Open:** the exact arm shape, square dimensions, and visual reference drawing.
- **Open:** whether the existing 2D square assets can be used or whether Pranav provides a replacement board image and piece set.

## D2 - Setup and Turn Order

- Each player starts with 16 standard pieces: one king, one queen, two rooks, two bishops, two knights, and eight pawns.
- Each side starts in one of the three outer sectors; pawns face toward the center and main pieces occupy the outer rank.
- One of the three players is selected at random to move first.
- Turns proceed clockwise around the board.
- There are no teams or alliances: every player is an independent opponent.
- Each move is one piece move and must end on or move through valid board squares only.
- Standard move families, castling, en passant, and promotion are not changed unless a future story defines a board-specific exception.

## D3 - Check, Mate, and Stalemate

- **Check:** a player is in check when an opposing piece attacks their king.
- The checked player must leave check on their next turn. The UI must show that the king is in check.
- **Mate:** if a checked player has no legal move, that king is checkmated and the player is eliminated.
- **Elimination:** remove the eliminated player's king from the board immediately; but keep their other pieces on the board, basically for hindering movement for other players.
- **Stalemate:** if a player is not in check and has no legal move, that player is eliminated and their pieces are removed.
    - Optionally we can introduce a mechanic of skipping turns.
    - Swapnil votes yes, (1 out of 4 votes in favour as of 1st December.)

#### Later update — 2026-12-07 (`17_SJ_S7_special_rules`)

The turn-skipping proposal is finalized: eliminated players cannot take another
turn, and play skips to the next surviving player. Their kings are removed
immediately, their other pieces remain as blockers, and all opponents made
immobile by the same move are resolved before selecting the winner.

- **Win:** the last surviving king wins. The game ends when only one player remains.
- **Draw:** agreed mutual draw or a board/move rule that later defines a dead position.
- **Open:** the exact handling of dead positions, repetition, and move-count draws.

### Milestone 2 mechanic

For now, eliminated pieces are removed. A later milestone may give removed pieces a random chance to join the opponent's army. This mechanic must not change S1 rules or be assumed by board or movement stories.

#### Later update — 2026-12-07 (`17_SJ_S7_special_rules`)


Eliminated players' non-king pieces remain on the board as blockers.

## D4 - Resignation and Session End

- A player may resign at any time on their turn.
- Resignation immediately eliminates that player and removes their king.
- If resignation leaves one player, that player wins.
- A game may end only by mate, stalemate elimination, resignation, mutual agreed draw, or a later-defined draw rule.
- Undo, pause, rematch, and save/restore behavior are open implementation questions and must not alter board ownership or turn order.

#### Later update — 2026-12-07 (`17_SJ_S7_special_rules`)

Resignation is limited to the active player, including when that player is in
check. It removes their king, and the last surviving king wins.

## D5 - Three-Player Promotion

- A pawn promotes on the back rank of an opponent's region through the existing `PromotionChooser`.
- Three-player promotion is deferred to Milestone 2 until the promotion choice can be represented in regional move history and save/load.

#### Later update — 2026-12-07 (`17_SJ_S7_special_rules`)

Promotion remains unimplemented until regional move history and save/load can
preserve the chosen piece.

## D6 - Three-Player En Passant

- En passant is available only to the next player, on that player's immediately following move, and only when both pawns are in the same region.
- The move history records the captured pawn and square so undo, redo, and save/load restore the capture correctly.

#### Later update — 2026-12-07 (`17_SJ_S7_special_rules`)

The immediate next move is the only en-passant opportunity; if it is not used,
the opportunity expires. History preserves the capture for undo, redo, and
save/load.

## Decision Record

| ID | Decision | Owner |
|---|---|---|
| D1 | Three-sided non-donut board; 96-square target | Pranav & Vedanti for exact design, Swapnil for rules |
| D2 | Random starting player; clockwise turns | Swapnil |
| D3 | Check, elimination on mate/stalemate, last survivor wins | Swapnil |
| D4 | Resignation causes immediate elimination | Swapnil |
| D5 | Three-player promotion on an opponent region's back rank; implementation deferred to Milestone 2 | Swapnil |
| D6 | Three-player en passant is limited to the immediately following move in the same region | Swapnil |

## Acceptance and Read Confirmation

- **AC1:** This page names the board, setup, turn order, check, mate, stalemate, and resignation.
- **AC2:** Read confirmation is required from all four team members: Pranav, Swapnil, Vedanti, and Manjit. Until recorded here, open confirmations are listed below.
- **AC3:** Later D1-D4 stories link to this page.

**Team read confirmation**

- [x] Pranav
- [x] Swapnil
- [x] Vedanti
- [x] Manjit
