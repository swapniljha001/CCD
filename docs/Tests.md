# Test Change Report

This report lists the individual automated and standalone tests and records the local validation performed for this report.

## Unit tests

These tests check focused behavior of board topology, promotion policy, geometry, and settings.

1. **`BoardTopologyTest.threeRegionsContain96DistinctSquares`** ([BoardTopologyTest.java](../tests/jchess/BoardTopologyTest.java)) — verifies all 96 three-region squares have distinct identities and correct coordinates.
2. **`BoardTopologyTest.coordinateLookupRejectsOutOfBoundsCellIds`** ([BoardTopologyTest.java](../tests/jchess/BoardTopologyTest.java)) — verifies invalid region, file, and rank lookups return no square.
3. **`BoardTopologyTest.squareCopyKeepsItsRegionForLookup`** ([BoardTopologyTest.java](../tests/jchess/BoardTopologyTest.java)) — checks a copied square retains the region coordinates needed to find its original.
4. **`BoardTopologyTest.existingBoardConstructorKeepsItsEightByEightLookup`** ([BoardTopologyTest.java](../tests/jchess/BoardTopologyTest.java)) — verifies the classic board's 8-by-8 lookup and invalid-coordinate handling.
5. **`PromotionPolicyTest.exposesTheFourNormalPromotionChoices`** ([PromotionPolicyTest.java](../tests/jchess/PromotionPolicyTest.java)) — checks the available promotion choices.
6. **`PromotionPolicyTest.acceptsEachNormalPromotionChoice`** ([PromotionPolicyTest.java](../tests/jchess/PromotionPolicyTest.java)) — checks each supported promotion choice is accepted.
7. **`PromotionPolicyTest.rejectsInvalidPromotionChoices`** ([PromotionPolicyTest.java](../tests/jchess/PromotionPolicyTest.java)) — checks unsupported, null, and empty choices are rejected.
8. **`RegionalBoardGeometryTest.allNinetySixCellPolygonsRotateWithTheirStableIds`** ([RegionalBoardGeometryTest.java](../tests/jchess/RegionalBoardGeometryTest.java)) — verifies cell geometry, rotation, identity, and point lookup across all regions.
9. **`RegionalBoardGeometryTest.everyNeighboringPairSharesFourEdgesWithIdenticalVertices`** ([RegionalBoardGeometryTest.java](../tests/jchess/RegionalBoardGeometryTest.java)) — checks neighboring regions share matching cell edges.
10. **`SettingsTest.settingAndClearingTimeLimitKeepsRelatedValuesConsistent`** ([SettingsTest.java](../tests/jchess/SettingsTest.java)) — verifies setting and clearing the game time limit updates related values.

The board-state encapsulation PR adds this unit test:

- **`BoardTopologyTest.boardStorageAndSquareContentsAreNotPublicFields`** ([BoardTopologyTest.java](../tests/jchess/BoardTopologyTest.java)) — verifies the chessboard backing array and square piece contents are not publicly exposed.

## Integration tests

These tests exercise interactions between game rules, board state, move history, and persistence.

11. **`ThreePlayerGameTest.standardSetupHasSixteenPiecesPerPlayerInTheirHomeRanks`** ([ThreePlayerGameTest.java](../tests/jchess/ThreePlayerGameTest.java)) — checks each player's 16-piece home setup in the three-player game (3 kings and 24 pawns total).
12. **`ThreePlayerGameTest.choosesStarterOnceAndRecordsOnlyLegalMovesInClockwiseOrder`** ([ThreePlayerGameTest.java](../tests/jchess/ThreePlayerGameTest.java)) — verifies starter selection, legal move recording, turn order, and new-game reset.
13. **`ThreePlayerGameTest.eitherActiveOpponentCanGiveCheck`** ([ThreePlayerGameTest.java](../tests/jchess/ThreePlayerGameTest.java)) — checks that either opponent can give check and that the king can escape it.
14. **`ThreePlayerGameTest.blockingOneOpponentDoesNotExcuseCheckFromTheOther`** ([ThreePlayerGameTest.java](../tests/jchess/ThreePlayerGameTest.java)) — verifies a move is rejected if it leaves check from another opponent.
15. **`ThreePlayerGameTest.kingCannotCaptureADefendedPieceOrWalkIntoARookRay`** ([ThreePlayerGameTest.java](../tests/jchess/ThreePlayerGameTest.java)) — checks the king cannot capture a defended piece.
16. **`ThreePlayerGameTest.aThreatenedKingIsNeverACaptureDestination`** ([ThreePlayerGameTest.java](../tests/jchess/ThreePlayerGameTest.java)) — verifies threatened kings cannot be captured as move destinations.
17. **`ThreePlayerGameTest.slidersStopAtOccupantsAndPawnsUseDifferentCaptureSquares`** ([ThreePlayerGameTest.java](../tests/jchess/ThreePlayerGameTest.java)) — checks slider blocking and pawn movement and capture behavior.
18. **`ThreePlayerGameTest.clockwiseTurnSkipsAPlayerWithoutAKing`** ([ThreePlayerGameTest.java](../tests/jchess/ThreePlayerGameTest.java)) — verifies turn order skips an eliminated player.
19. **`ThreePlayerGameTest.initialStalemateKeepsTheOtherPiecesAndContinues`** ([ThreePlayerGameTest.java](../tests/jchess/ThreePlayerGameTest.java)) — checks an initially stalemated player is eliminated without ending play.
20. **`ThreePlayerGameTest.regionalMateIsEliminatedWhenThePlayerTurnArrives`** ([ThreePlayerGameTest.java](../tests/jchess/ThreePlayerGameTest.java)) — verifies a mated player is eliminated at the appropriate turn.
21. **`ThreePlayerGameTest.checkmatedPlayerIsEliminatedWhenTheirTurnArrives`** ([ThreePlayerGameTest.java](../tests/jchess/ThreePlayerGameTest.java)) — checks elimination and retained pieces when a checkmated player's turn arrives.
22. **`ThreePlayerGameTest.checkmateWithTwoPlayersLeftAwardsTheLastSurvivingKing`** ([ThreePlayerGameTest.java](../tests/jchess/ThreePlayerGameTest.java)) — verifies the last surviving player wins.
23. **`ThreePlayerGameTest.allImmobileOpponentsAreEliminatedBeforeChoosingTheWinner`** ([ThreePlayerGameTest.java](../tests/jchess/ThreePlayerGameTest.java)) — checks multiple immobile opponents are eliminated before selecting the winner.
24. **`ThreePlayerGameTest.classicMoveEntryStillReachesCheckmateThroughTheSharedValidation`** ([ThreePlayerGameTest.java](../tests/jchess/ThreePlayerGameTest.java)) — verifies classic move entry still uses shared validation.
25. **`CrossRegionAndStalemateTest.rookCarriesItsFileAndDirectionAcrossEverySeamBothWays`** ([CrossRegionAndStalemateTest.java](../tests/jchess/CrossRegionAndStalemateTest.java)) — checks rook seam movement and regional move notation.
26. **`CrossRegionAndStalemateTest.rookCapturesOnlyTheFirstOpposingPieceAndChecksThroughASeam`** ([CrossRegionAndStalemateTest.java](../tests/jchess/CrossRegionAndStalemateTest.java)) — checks seam captures, check, and move-history restoration.
27. **`CrossRegionAndStalemateTest.bothCenterDiagonalsBranchIntoBothNeighborsAndStopIndependently`** ([CrossRegionAndStalemateTest.java](../tests/jchess/CrossRegionAndStalemateTest.java)) — verifies bishop movement branches across both neighboring regions.
28. **`CrossRegionAndStalemateTest.kingsKnightsAndPawnsUseTheSameSeams`** ([CrossRegionAndStalemateTest.java](../tests/jchess/CrossRegionAndStalemateTest.java)) — checks king, knight, and pawn seam moves and pawn undo/redo.
29. **`CrossRegionAndStalemateTest.aNonActivePlayerMadeStalematedByAMoveIsEliminatedAndCanBeLoaded`** ([CrossRegionAndStalemateTest.java](../tests/jchess/CrossRegionAndStalemateTest.java)) — verifies elimination of a newly stalemated player and save/load behavior.
30. **`CrossRegionAndStalemateTest.aSeamMoveAutomaticallyEliminatesTheIncomingSideAndRetainedPiecesAreInert`** ([CrossRegionAndStalemateTest.java](../tests/jchess/CrossRegionAndStalemateTest.java)) — checks seam-move elimination, retained pieces, and subsequent play.
31. **`CrossRegionAndStalemateTest.undoRedoAndSaveLoadRestoreSeamMoveAndElimination`** ([CrossRegionAndStalemateTest.java](../tests/jchess/CrossRegionAndStalemateTest.java)) — verifies seam moves and elimination survive undo/redo and save/load.
32. **`CrossRegionAndStalemateTest.initialStalemateAwardsTheLastSurvivorWithoutRemovingOtherPieces`** ([CrossRegionAndStalemateTest.java](../tests/jchess/CrossRegionAndStalemateTest.java)) — checks initial stalemate winner selection, retained pieces, and history.
33. **`CrossRegionAndStalemateTest.aLegacyTimelineCanBeContinuedAndResavedWithASeamMove`** ([CrossRegionAndStalemateTest.java](../tests/jchess/CrossRegionAndStalemateTest.java)) — verifies a legacy game timeline can continue with a seam move and be resaved.
34. **`GameFileServiceTest.extractsValueFromQuotedHeader`** ([GameFileServiceTest.java](../tests/jchess/GameFileServiceTest.java)) — checks extraction of a quoted game-file header value.
35. **`GameFileServiceTest.rejectsHeaderWithoutQuotedValue`** ([GameFileServiceTest.java](../tests/jchess/GameFileServiceTest.java)) — verifies malformed headers are rejected.
36. **`GameFileServiceTest.findsLineWithRequestedPrefix`** ([GameFileServiceTest.java](../tests/jchess/GameFileServiceTest.java)) — checks lookup of a header line by prefix.
37. **`GameFileServiceTest.savingAndLoadingFilePreservesNamesAndMoves`** ([GameFileServiceTest.java](../tests/jchess/GameFileServiceTest.java)) — verifies temporary-file save/load preserves player names and moves.
38. **`GameFileServiceTest.loadingFileWithoutRequiredHeaderRejectsIt`** ([GameFileServiceTest.java](../tests/jchess/GameFileServiceTest.java)) — checks a saved file missing a required header is rejected.
39. **`PromotionChooserTest.pawnPromotesToTheChoiceOfAnInjectedChooser`** ([PromotionChooserTest.java](../tests/jchess/PromotionChooserTest.java)) — verifies a pawn promotes to an injected choice without a dialog.
40. **`PromotionChooserTest.invalidChoiceFromTheChooserIsRejected`** ([PromotionChooserTest.java](../tests/jchess/PromotionChooserTest.java)) — checks an invalid injected promotion choice is rejected.
41. **`RegionalEnPassantTest.regionalEnPassantCapturesTheDoubleMovedPawn`** ([RegionalEnPassantTest.java](../tests/jchess/RegionalEnPassantTest.java)) — verifies the regional en passant capture and captured-piece history.
42. **`RegionalEnPassantTest.regionalEnPassantHistorySupportsUndoRedoAndSaveLoad`** ([RegionalEnPassantTest.java](../tests/jchess/RegionalEnPassantTest.java)) — checks en passant state through undo/redo and save/load.
43. **`RegionalEnPassantTest.regionalEnPassantIsLimitedToTheSameRegionAndNextMove`** ([RegionalEnPassantTest.java](../tests/jchess/RegionalEnPassantTest.java)) — verifies en passant is limited to the same region and following move.
44. **`ResignationTest.resignationEliminatesOnlyTheActivePlayerAndContinues`** ([ResignationTest.java](../tests/jchess/ResignationTest.java)) — checks resignation eliminates only the active player and play continues.
45. **`ResignationTest.resignationOfTheSecondToLastPlayerAwardsTheRemainingKing`** ([ResignationTest.java](../tests/jchess/ResignationTest.java)) — verifies the remaining player wins when the second-to-last player resigns.
46. **`ResignationTest.outOfTurnResignationIsRefusedWithoutChangingTheGame`** ([ResignationTest.java](../tests/jchess/ResignationTest.java)) — checks out-of-turn resignation is rejected without changing game state.
47. **`ResignationTest.activePlayerMayResignWhileInCheck`** ([ResignationTest.java](../tests/jchess/ResignationTest.java)) — verifies an active player may resign while in check.
48. **`ResignationTest.resignationIsRestoredFromRegionalMoveHistory`** ([ResignationTest.java](../tests/jchess/ResignationTest.java)) — checks resignation state is preserved when regional history is saved and loaded.

## Network integration tests

These tests use a local loopback peer to exercise the network client's join handshake. They check client protocol behavior but do not start the production server or verify a full two-player game.

49. **`ClientNetworkHandshakeTest.successfulJoinSendsTheExpectedPlayerDetails`** ([ClientNetworkHandshakeTest.java](../tests/jchess/ClientNetworkHandshakeTest.java)) — verifies a successful response and the table ID, player role, nickname, and password sent by the client.
50. **`ClientNetworkHandshakeTest.rejectedJoinReturnsFalse`** ([ClientNetworkHandshakeTest.java](../tests/jchess/ClientNetworkHandshakeTest.java)) — verifies the client reports a rejected password response as a failed join.

## UI test

51. **`PawnPromotionWindowTest.closeButtonIsConfiguredToDoNothing`** ([PawnPromotionWindowTest.java](../tests/jchess/PawnPromotionWindowTest.java)) — checks the Swing promotion window's close behavior on the event dispatch thread. It requires a graphical display and is skipped in headless environments.

## Standalone checks

These checks use `main` rather than JUnit, so Maven Surefire does not include them in the automated count. Run them from the repository root with `java -cp "target\test-classes;target\classes" jchess.BoardSetupTest` on Windows, or `java -cp "target/test-classes:target/classes" jchess.BoardSetupTest` on Linux and macOS.

1. **Standard setup matches the prior layout** — checks the standard pieces and positions.
2. **Upside-down standard setup swaps queen and king** — checks the alternate back-rank arrangement.
3. **Standard setup has 32 pieces** — verifies the total piece count.
4. **Classic setup has two kings and 16 pawns** — checks piece counts for the standard two-player 8×8 board; the separate three-player setup is checked in test 11.
5. **Custom setup contains only placed pieces** — checks a small custom board layout.
6. **Custom setup does not change standard setup** — verifies setup isolation.
7. **Rejects column 8** ([BoardSetupTest.java](../tests/jchess/BoardSetupTest.java)) — attempts a placement at zero-indexed column 8 (valid columns are 0–7) and expects `IllegalArgumentException`. This checks rejection of the invalid coordinate; it does not separately assert the board's dimensions.
8. **Rejects row -1** — checks the board's row bounds.
9. **Rejects an already-used square** — checks duplicate placement validation.
10. **Placement list cannot be changed externally** — checks the returned placements are immutable.

## Validation results

- `mvn --batch-mode --no-transfer-progress test` — run with this branch merged into DEV on 10 December 2026: 64 tests, 0 failures, 0 errors, 1 skipped (`PawnPromotionWindowTest`, which needs a display). DEV alone runs 62 tests; the two network handshake tests added in this branch make 64. The numbered list above describes 51 of those 64 tests; the other 13 come from `GameApiMockTest`, `GameApiTest`, `GameServiceTest` and `WebMainTest`.
- The standalone `BoardSetupTest` command — passed: all 10 numbered checks.
