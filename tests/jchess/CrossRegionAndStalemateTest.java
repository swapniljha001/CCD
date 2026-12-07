package jchess;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static jchess.BoardSetup.Side.*;
import static jchess.BoardSetup.Type.*;
import static org.junit.Assert.*;

public class CrossRegionAndStalemateTest
{
    private static final BoardSetup.Side[] SIDES = {TOP, BOTTOM, THIRD};

    @Rule
    public TemporaryFolder files = new TemporaryFolder();

    @Test
    public void rookCarriesItsFileAndDirectionAcrossEverySeamBothWays()
    {
        for (int region = 0; region < 3; region++)
        {
            for (int file = 0; file < 8; file++)
            {
                int next = (region + (file < 4 ? 1 : 2)) % 3;
                int pairedFile = 7 - file;
                Game game = start(homeKings().place(ROOK, region, file, 2, SIDES[region]), region);
                Square from = at(game, region, file, 2);
                Square seam = at(game, next, pairedFile, 3);
                Square across = at(game, next, pairedFile, 2);
                assertTrue(from.piece.allMoves().contains(seam));
                assertTrue(from.piece.allMoves().contains(across));
                assertTrue("Crossing from region " + region + ", file " + file + " to region " + next,
                        game.playMove(from, across));
                assertTrue(across.piece instanceof Rook);
                assertEquals(region, game.moves.getLastMoveFromHistory().getFrom().getRegion());
                assertEquals(next, game.moves.getLastMoveFromHistory().getTo().getRegion());
            }
        }
        Game game = start(homeKings().place(ROOK, 0, 2, 2, TOP), 0);
        assertTrue(game.playMove(at(game, 0, 2, 2), at(game, 1, 5, 2)));
        assertEquals("RW:c3-B:f3", game.moves.getLastMoveNotation());
    }

    @Test
    public void rookCapturesOnlyTheFirstOpposingPieceAndChecksThroughASeam()
    {
        BoardSetup setup = BoardSetup.empty(BoardTopology.THREE_PLAYER).place(KING, 0, 4, 0, TOP)
                .place(KING, 1, 5, 0, BOTTOM).place(KING, 2, 4, 0, THIRD)
                .place(ROOK, 0, 2, 2, TOP).place(KNIGHT, 1, 5, 2, BOTTOM);
        Game game = start(setup, 0);
        Square from = at(game, 0, 2, 2);
        Square target = at(game, 1, 5, 2);
        Piece knight = target.piece;
        assertFalse(game.chessboard.isKingInCheck(Player.colors.black));
        assertFalse(from.piece.allMoves().contains(at(game, 1, 5, 1)));
        assertTrue(game.playMove(from, target));
        assertNull(knight.square);
        assertSame(knight, game.moves.getLastMoveFromHistory().getTakenPiece());
        assertTrue(game.chessboard.isKingInCheck(Player.colors.black));
        assertTrue(game.moves.getLastMoveNotation().endsWith("+"));
        assertTrue(game.undo());
        assertSame(knight, target.piece);
        assertTrue(game.redo());
        assertNull(knight.square);
        assertTrue(game.playMove(at(game, 1, 5, 0), at(game, 1, 6, 0)));

        Game check = start(BoardSetup.empty(BoardTopology.THREE_PLAYER).place(KING, 0, 4, 0, TOP)
                .place(KING, 1, 5, 0, BOTTOM).place(KING, 2, 4, 0, THIRD)
                .place(ROOK, 0, 2, 2, TOP), 1);
        assertTrue(check.chessboard.isKingInCheck(Player.colors.black));
        assertFalse(at(check, 0, 2, 2).piece.allMoves().contains(at(check, 1, 5, 0)));
        assertFalse(check.playMove(at(check, 1, 5, 0), at(check, 1, 5, 1)));
        assertTrue(check.playMove(at(check, 1, 5, 0), at(check, 1, 6, 0)));
    }

    @Test
    public void bothCenterDiagonalsBranchIntoBothNeighborsAndStopIndependently()
    {
        for (int region = 0; region < 3; region++)
        {
            for (int centerFile : new int[] {3, 4})
            {
                int direction = centerFile == 3 ? 1 : -1;
                int firstBranch = (region + 1) % 3;
                int secondBranch = (region + 2) % 3;
                Game game = start(homeKings().place(BISHOP, region, centerFile - direction, 2, SIDES[region])
                        .place(ROOK, firstBranch, centerFile, 3, SIDES[firstBranch]), region);
                Piece bishop = at(game, region, centerFile - direction, 2).piece;
                assertTrue(bishop.allMoves().contains(at(game, region, centerFile, 3)));
                assertTrue(bishop.allMoves().contains(at(game, firstBranch, centerFile, 3)));
                assertTrue(bishop.allMoves().contains(at(game, secondBranch, centerFile, 3)));
                assertFalse(bishop.allMoves().contains(at(game, firstBranch, centerFile - direction, 2)));
                assertTrue(bishop.allMoves().contains(at(game, secondBranch, centerFile - direction, 2)));
                assertFalse(bishop.attackSquares().contains(at(game, firstBranch, 7 - centerFile, 3)));
            }
        }
    }

    @Test
    public void kingsKnightsAndPawnsUseTheSameSeams()
    {
        Game knightGame = start(homeKings().place(KNIGHT, 0, 2, 2, TOP)
                .place(PAWN, 0, 2, 3, TOP), 0);
        assertTrue(knightGame.playMove(at(knightGame, 0, 2, 2), at(knightGame, 1, 6, 3)));
        Game kingGame = start(BoardSetup.empty(BoardTopology.THREE_PLAYER).place(KING, 0, 1, 3, TOP)
                .place(KING, 1, 4, 0, BOTTOM).place(KING, 2, 4, 0, THIRD), 0);
        assertTrue(kingGame.playMove(at(kingGame, 0, 1, 3), at(kingGame, 1, 6, 3)));
        Game pawnGame = start(homeKings().place(PAWN, 0, 2, 3, TOP), 0);
        assertTrue(pawnGame.playMove(at(pawnGame, 0, 2, 3), at(pawnGame, 1, 5, 3)));
        Pawn crossed = (Pawn) at(pawnGame, 1, 5, 3).piece;
        assertTrue(crossed.allMoves().contains(at(pawnGame, 1, 5, 2)));
        assertFalse(crossed.allMoves().contains(at(pawnGame, 0, 2, 3)));
        assertTrue(crossed.attackSquares().contains(at(pawnGame, 1, 4, 2)));
        assertTrue(pawnGame.undo());
        assertSame(crossed, at(pawnGame, 0, 2, 3).piece);
        assertTrue(pawnGame.redo());
        assertTrue(crossed.allMoves().contains(at(pawnGame, 1, 5, 2)));
    }

    @Test
    public void aNonActivePlayerMadeStalematedByAMoveIsEliminatedAndCanBeLoaded() throws IOException
    {
        BoardSetup setup = BoardSetup.empty(BoardTopology.THREE_PLAYER)
                .place(KING, 0, 4, 0, TOP).place(KING, 1, 0, 0, BOTTOM).place(KING, 2, 4, 0, THIRD)
                .place(QUEEN, 1, 1, 3, THIRD);
        Game game = start(setup, 2);
        Player black = game.settings.getPlayerBlack();
        assertFalse(game.chessboard.isKingInCheck(black.color));
        assertTrue(game.chessboard.hasLegalMove(black));

        assertTrue(game.playMove(at(game, 1, 1, 3), at(game, 1, 1, 2)));

        assertFalse(game.chessboard.hasKing(black));
        assertSame(game.settings.getPlayerWhite(), game.getActivePlayer());
        assertNull(game.getWinner());
        File saved = files.newFile("non-active-stalemate.jchess");
        save(game, saved);
        Game loaded = Game.readSavedGame(saved);
        assertFalse(loaded.chessboard.hasKing(loaded.settings.getPlayerBlack()));
        assertSame(loaded.settings.getPlayerWhite(), loaded.getActivePlayer());
    }

    @Test
    public void aSeamMoveAutomaticallyEliminatesTheIncomingSideAndRetainedPiecesAreInert()
    {
        Game game = start(seamThenStalemate(), 2);
        Square retainedRookSquare = at(game, 1, 0, 0);
        Square retainedPawnSquare = at(game, 1, 0, 1);
        Piece retainedRook = retainedRookSquare.piece;
        Piece retainedPawn = retainedPawnSquare.piece;
        assertEquals(2, game.chessboard.getKingStatus(Player.colors.white));
        assertTrue(game.chessboard.isAttacked(retainedPawnSquare, game.settings.getPlayerNeutral()));
        assertTrue(game.playMove(at(game, 2, 6, 2), at(game, 1, 1, 2)));
        assertFalse(game.chessboard.hasKing(game.settings.getPlayerWhite()));
        assertNull(at(game, 0, 0, 0).piece);
        assertSame(retainedRook, retainedRookSquare.piece);
        assertSame(retainedPawn, retainedPawnSquare.piece);
        assertFalse(game.chessboard.isAttacked(retainedPawnSquare, game.settings.getPlayerNeutral()));
        assertTrue(retainedRook.allMoves().isEmpty());
        assertSame(game.settings.getPlayerBlack(), game.getActivePlayer());
        assertFalse(game.blockedChessboard);
        assertEquals(2, game.moves.getRowCount());
        assertTrue(game.moves.getLastMoveFromHistory().isStalemate());
        assertTrue(at(game, 1, 7, 0).piece.allMoves().contains(at(game, 1, 1, 0)));
        assertFalse(at(game, 1, 7, 0).piece.allMoves().contains(retainedRookSquare));
        assertTrue(game.playMove(at(game, 1, 7, 0), at(game, 1, 1, 0)));
        assertSame(game.settings.getPlayerNeutral(), game.getActivePlayer());
        assertTrue(game.playMove(at(game, 1, 7, 1), retainedPawnSquare));
        assertSame(retainedPawn, game.moves.getLastMoveFromHistory().getTakenPiece());
    }

    @Test
    public void undoRedoAndSaveLoadRestoreSeamMoveAndElimination() throws IOException
    {
        Game game = start(seamThenStalemate(), 2);
        assertTrue(game.playMove(at(game, 2, 6, 2), at(game, 1, 1, 2)));
        assertTrue(game.undo());
        assertSame(game.settings.getPlayerWhite(), game.getActivePlayer());
        assertTrue(at(game, 0, 0, 0).piece instanceof King);
        assertTrue(at(game, 1, 1, 2).piece instanceof Rook);
        assertTrue(game.undo());
        assertTrue(at(game, 2, 6, 2).piece instanceof Rook);
        assertSame(game.getStartingPlayer(), game.getActivePlayer());
        assertTrue(game.redo());
        assertEquals(1, game.moves.getRowCount());
        assertTrue(game.moves.getNextMoveFromHistory().isStalemate());

        File saved = files.newFile("seam-move.jchess");
        save(game, saved);
        Game loaded = Game.readSavedGame(saved);
        assertEquals(Player.colors.neutral, loaded.getStartingPlayer().color);
        assertEquals(Player.colors.white, loaded.getActivePlayer().color);
        assertTrue(at(loaded, 0, 0, 0).piece instanceof King);
        assertTrue(at(loaded, 1, 1, 2).piece instanceof Rook);
        assertTrue(loaded.redo());
        assertEquals(Player.colors.black, loaded.getActivePlayer().color);
        assertNull(at(loaded, 0, 0, 0).piece);
        assertTrue(at(loaded, 1, 0, 1).piece instanceof Pawn);
        save(loaded, saved);
        Game after = Game.readSavedGame(saved);
        assertEquals(2, after.chessboard.activePlayerCount());
        assertEquals(Player.colors.black, after.getActivePlayer().color);
        assertEquals(2, after.moves.getRowCount());
        assertFalse(after.blockedChessboard);
        assertTrue(after.undo());
        assertTrue(after.undo());
        assertEquals(Player.colors.neutral, after.getActivePlayer().color);
        assertTrue(at(after, 2, 6, 2).piece instanceof Rook);
    }

    @Test
    public void initialStalemateAwardsTheLastSurvivorWithoutRemovingOtherPieces() throws IOException
    {
        BoardSetup setup = BoardSetup.empty(BoardTopology.THREE_PLAYER).place(KING, 0, 0, 0, TOP)
                .place(KING, 0, 2, 2, BOTTOM).place(QUEEN, 0, 1, 2, BOTTOM).place(PAWN, 1, 7, 0, TOP);
        Game game = start(setup, 0);
        assertEquals(Player.colors.white, game.getStartingPlayer().color);
        assertEquals(Player.colors.black, game.getWinner().color);
        assertTrue(game.blockedChessboard);
        assertTrue(at(game, 1, 7, 0).piece instanceof Pawn);
        assertNull(at(game, 0, 0, 0).piece);
        File saved = files.newFile("winner.jchess");
        save(game, saved);
        Game loaded = Game.readSavedGame(saved);
        assertEquals(Player.colors.black, loaded.getWinner().color);
        assertTrue(loaded.undo());
        assertNull(loaded.getWinner());
        assertTrue(loaded.redo());
        assertEquals(Player.colors.black, loaded.getWinner().color);
    }

    @Test
    public void aLegacyTimelineCanBeContinuedAndResavedWithASeamMove() throws IOException
    {
        File original = files.newFile("before-seams.jchess");
        Files.write(original.toPath(), Arrays.asList(
                "#JChess three-player save v1",
                "name.0=White", "name.1=Black", "name.2=Neutral",
                "starter=white", "cursor=1", "actions=1", "pieces=4",
                "piece.0=KING,TOP,0,4,0", "piece.1=KING,BOTTOM,1,4,0",
                "piece.2=KING,THIRD,2,4,0", "piece.3=ROOK,TOP,0,2,1",
                "action.0=0,2,1;0,2,2"), StandardCharsets.UTF_8);

        Game loaded = Game.readSavedGame(original);
        assertTrue(loaded.moves.getLastMoveFromHistory().legacyRegionalRules);
        assertTrue(loaded.playMove(at(loaded, 1, 4, 0), at(loaded, 1, 3, 0)));
        assertTrue(loaded.playMove(at(loaded, 2, 4, 0), at(loaded, 2, 3, 0)));
        assertTrue(loaded.playMove(at(loaded, 0, 2, 2), at(loaded, 1, 5, 2)));
        File upgraded = files.newFile("with-seam-move.jchess");
        save(loaded, upgraded);

        Game replayed = Game.readSavedGame(upgraded);
        assertTrue(replayed.moves.timeline().get(0).legacyRegionalRules);
        assertFalse(replayed.moves.getLastMoveFromHistory().legacyRegionalRules);
        assertEquals(4, replayed.moves.getRowCount());
        assertEquals(Player.colors.black, replayed.getActivePlayer().color);
        assertTrue(at(replayed, 1, 5, 2).piece instanceof Rook);
    }

    private static BoardSetup seamThenStalemate()
    {
        return BoardSetup.empty(BoardTopology.THREE_PLAYER).place(KING, 0, 0, 0, TOP)
                .place(KING, 0, 2, 2, BOTTOM).place(QUEEN, 0, 1, 2, BOTTOM).place(KING, 2, 7, 0, THIRD)
                .place(ROOK, 1, 0, 0, TOP).place(PAWN, 1, 1, 0, TOP).place(PAWN, 1, 0, 1, TOP)
                .place(ROOK, 1, 7, 0, BOTTOM).place(ROOK, 1, 7, 1, THIRD).place(PAWN, 1, 7, 2, BOTTOM).place(ROOK, 2, 6, 2, THIRD);
    }

    private static BoardSetup homeKings()
    {
        return BoardSetup.empty(BoardTopology.THREE_PLAYER).place(KING, 0, 4, 0, TOP)
                .place(KING, 1, 4, 0, BOTTOM).place(KING, 2, 4, 0, THIRD);
    }

    private static void save(Game game, File file) throws IOException
    {
        List<Player> players = Arrays.asList(game.settings.getPlayerWhite(), game.settings.getPlayerBlack(),
                game.settings.getPlayerNeutral());
        GameFileService.saveRegional(file, players, game.getStartingPlayer(), game.chessboard.getInitialRegionalSetup(),
                game.moves.timeline(), game.moves.appliedActionCount());
    }

    private static Game start(BoardSetup setup, int starter)
    {
        Game game = new Game(BoardTopology.THREE_PLAYER, new Random()
        {
            @Override
            public int nextInt(int bound)
            {
                return starter;
            }
        });
        game.chessboard.setBoardSetup(setup);
        game.newGame();
        return game;
    }

    private static Square at(Game game, int region, int file, int rank)
    {
        return game.chessboard.getSquareAt(region, file, rank);
    }
}
