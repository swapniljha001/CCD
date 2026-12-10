# Milestone 2 — Deferred Three-Player Rules and Decisions

- **Status as of:** 2026-12-07
- **Related S7 branch:** `17_SJ_S7_special_rules`
- **Rule source:** [Three-Player Chess Rules](three-player-rules.md)

This document separates work explicitly deferred to Milestone 2 from open
decisions that still need team agreement. An open question is not an approved
feature or implementation requirement.

## Confirmed Milestone 2 implementation task

### Three-player pawn promotion (D5)

The agreed intent is for a pawn to promote when it reaches the back rank of an
opponent's region, using the existing `PromotionChooser`. Three-player
promotion is not implemented in S7 and is deferred to Milestone 2.

Regional move history and save/load currently do not preserve which piece was
chosen. Before enabling promotion, agree on and implement a history/save
representation for the selected piece. Any save-format change must be reviewed
for compatibility with existing saves before implementation.

**Work to complete**

- Recognize the correct opponent-region back-rank destinations.
- Ask the existing chooser for the promoted piece and apply the chosen piece.
- Preserve the promotion choice through move history, undo, redo, and save/load.
- Add tests for promotion and its history/replay behavior.

## Open decisions to resolve before scheduling further work

These items are open in the rules or prior change reports. They are not yet
confirmed Milestone 2 deliverables.

### Draw behavior

- Who may offer a mutual draw, and which players must accept?
- What exact rules define a dead position?
- What repetition condition produces a draw?
- What move-count rule produces a draw?

Draw behavior remains unimplemented.

### Retained pieces and possible army transfer

Eliminated players' non-king pieces currently remain as blockers. The rules
mention a possible later mechanic in which retained pieces have a random chance
to join an opponent's army, but that is only a proposal. Decide whether to adopt
it and, if so, define eligibility, probability, timing, and destination before
implementation. Do not change the current blocker behavior without that
decision.

### Session and compatibility behavior (D4)

- Define the intended undo, pause, and rematch behavior.
- Clarify any remaining save/restore policy. Regional move history already
  supports tested undo, redo, and save/load for current moves and eliminations;
  that does not settle every session-level policy.
- Decide how legacy two-player saves should be handled by three-player code.

Preserve board ownership and turn order when making any agreed changes.

## Decisions already finalized in S7

These are not deferred Milestone 2 tasks:

- Checkmate and stalemate eliminate the player by removing their king; their
  other pieces remain as blockers.
- Eliminated players' turns are skipped.
- If one move leaves multiple opponents immobile, all are resolved before
  selecting the winner.
- Resignation is allowed on the active player's turn, including while in check.
  The last surviving king wins.
- En passant is limited to the next player's immediately following move in the
  same region, with history support for undo, redo, and save/load. If that
  immediate next move does not use en passant, the opportunity expires.

The exact D5/D6 wording still requires Manjit's approval before the S7 changes
are merged. That approval is an S7 pre-merge requirement, not Milestone 2 work.

## Outside this document's scope

The game page's display of the outcome belongs to the separate page issue
(Issue #16), not this Milestone 2 list.

The three-player chessboard is already implemented; board creation is not a
Milestone 2 task.
