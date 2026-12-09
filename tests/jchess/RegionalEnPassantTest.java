package jchess;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static jchess.BoardSetup.Side.*;
import static jchess.BoardSetup.Type.*;
import static org.junit.Assert.*;

public class RegionalEnPassantTest
{
    @Rule
    public TemporaryFolder files = new TemporaryFolder();

    @Test
    public void regionalEnPassantCapturesTheDoubleMovedPawn()
    {
        Game game = start(enPassantSetup(), 0);
        Square whitePawnFrom = at(game, 0, 3, 1);
        Square whitePawnTo = at(game, 0, 3, 3);
        Square blackPawnFrom = at(game, 0, 4, 3);
        Square enPassantTarget = at(game, 0, 3, 2);
        Piece capturedPawn = whitePawnFrom.piece;
        Piece capturingPawn = blackPawnFrom.piece;

        assertTrue(game.playMove(whitePawnFrom, whitePawnTo));
        assertTrue(capturingPawn.allMoves().contains(enPassantTarget));
        assertTrue(game.playMove(blackPawnFrom, enPassantTarget));

        assertSame(capturingPawn, enPassantTarget.piece);
        assertNull(whitePawnTo.piece);
        assertNull(capturedPawn.square);
        assertTrue(game.moves.getLastMoveFromHistory().wasEnPassant());
        assertSame(capturedPawn, game.moves.getLastMoveFromHistory().getTakenPiece());
    }

    @Test
    public void regionalEnPassantHistorySupportsUndoRedoAndSaveLoad() throws IOException
    {
        Game game = start(enPassantSetup(), 0);
        Square whitePawnFrom = at(game, 0, 3, 1);
        Square whitePawnTo = at(game, 0, 3, 3);
        Square blackPawnFrom = at(game, 0, 4, 3);
        Square enPassantTarget = at(game, 0, 3, 2);
        Piece capturedPawn = whitePawnFrom.piece;

        assertTrue(game.playMove(whitePawnFrom, whitePawnTo));
        assertTrue(game.playMove(blackPawnFrom, enPassantTarget));
        Move action = game.moves.getLastMoveFromHistory();
        assertTrue(action.wasEnPassant());
        assertSame(capturedPawn, action.getTakenPiece());

        assertTrue(game.undo());
        assertSame(capturedPawn, whitePawnTo.piece);
        assertTrue(game.redo());
        assertNull(whitePawnTo.piece);
        assertTrue(game.moves.getLastMoveFromHistory().wasEnPassant());

        File saved = files.newFile("regional-en-passant.jchess");
        save(game, saved);
        Game loaded = Game.readSavedGame(saved);
        assertTrue(loaded.moves.getLastMoveFromHistory().wasEnPassant());
        assertTrue(at(loaded, 0, 3, 2).piece instanceof Pawn);
        assertNull(at(loaded, 0, 3, 3).piece);
    }

    @Test
    public void regionalEnPassantIsLimitedToTheSameRegionAndNextMove()
    {
        Game game = start(enPassantSetup(), 0);
        Square whitePawnFrom = at(game, 0, 3, 1);
        Square whitePawnTo = at(game, 0, 3, 3);
        Square localCapturer = at(game, 0, 4, 3);
        Square localTarget = at(game, 0, 3, 2);
        Square crossRegionCapturer = at(game, 1, 4, 3);
        Square crossRegionTarget = at(game, 0, 4, 3);

        assertTrue(game.playMove(whitePawnFrom, whitePawnTo));
        assertTrue(localCapturer.piece.allMoves().contains(localTarget));
        assertFalse(crossRegionCapturer.piece.allMoves().contains(crossRegionTarget));
        assertNull(game.chessboard.enPassantCapture(crossRegionCapturer, crossRegionTarget));

        assertTrue(game.playMove(at(game, 0, 0, 2), at(game, 0, 0, 1)));
        assertFalse(localCapturer.piece.allMoves().contains(localTarget));
        assertNull(game.chessboard.enPassantCapture(localCapturer, localTarget));
    }

    private static BoardSetup enPassantSetup()
    {
        return BoardSetup.empty(BoardTopology.THREE_PLAYER)
                .place(KING, 0, 7, 0, TOP).place(KING, 1, 7, 0, BOTTOM).place(KING, 2, 7, 0, THIRD)
                .place(PAWN, 0, 3, 1, TOP).place(PAWN, 0, 4, 3, BOTTOM)
                .place(PAWN, 0, 0, 2, BOTTOM).place(PAWN, 1, 4, 3, BOTTOM);
    }

    private static Game start(BoardSetup setup, int starter)
    {
        Game game = new Game(BoardTopology.THREE_PLAYER, new FixedRandom(starter));
        game.chessboard.setBoardSetup(setup);
        game.newGame();
        return game;
    }

    private static Square at(Game game, int region, int file, int rank)
    {
        return game.chessboard.getSquareAt(region, file, rank);
    }

    private static void save(Game game, File file) throws IOException
    {
        List<Player> players = Arrays.asList(game.settings.getPlayerWhite(), game.settings.getPlayerBlack(),
                game.settings.getPlayerNeutral());
        GameFileService.saveRegional(file, players, game.getStartingPlayer(),
                game.chessboard.getInitialRegionalSetup(), game.moves.timeline(), game.moves.appliedActionCount());
    }

    private static class FixedRandom extends Random
    {
        private final int starter;

        FixedRandom(int starter)
        {
            this.starter = starter;
        }

        @Override
        public int nextInt(int bound)
        {
            assertEquals(3, bound);
            return starter;
        }
    }
}
