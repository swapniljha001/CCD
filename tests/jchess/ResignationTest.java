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

public class ResignationTest
{
    @Rule
    public TemporaryFolder files = new TemporaryFolder();

    @Test
    public void resignationEliminatesOnlyTheActivePlayerAndContinues()
    {
        Game game = start(threeKings().place(ROOK, 2, 0, 0, THIRD), 2);
        Player neutral = game.settings.getPlayerNeutral();
        Piece retainedRook = cell(game, 2, 0, 0).piece;

        assertTrue(game.resign(neutral));

        assertFalse(game.chessboard.hasKing(neutral));
        assertSame(retainedRook, cell(game, 2, 0, 0).piece);
        assertSame(game.settings.getPlayerWhite(), game.getActivePlayer());
        assertNull(game.getWinner());
    }

    @Test
    public void resignationOfTheSecondToLastPlayerAwardsTheRemainingKing()
    {
        Game game = start(threeKings(), 2);
        Player black = game.settings.getPlayerBlack();
        Player neutral = game.settings.getPlayerNeutral();
        game.chessboard.removeKing(black);

        assertTrue(game.resign(neutral));

        assertFalse(game.chessboard.hasKing(neutral));
        assertSame(game.settings.getPlayerWhite(), game.getWinner());
        assertTrue(game.blockedChessboard);
    }

    @Test
    public void outOfTurnResignationIsRefusedWithoutChangingTheGame()
    {
        Game game = start(threeKings(), 2);

        assertFalse(game.resign(game.settings.getPlayerWhite()));

        assertTrue(game.chessboard.hasKing(game.settings.getPlayerWhite()));
        assertTrue(game.chessboard.hasKing(game.settings.getPlayerNeutral()));
        assertSame(game.settings.getPlayerNeutral(), game.getActivePlayer());
        assertEquals(0, game.moves.getRowCount());
    }

    @Test
    public void activePlayerMayResignWhileInCheck()
    {
        Game game = start(threeKings().place(ROOK, 0, 4, 3, BOTTOM), 0);
        Player white = game.settings.getPlayerWhite();

        assertTrue(game.chessboard.isKingInCheck(white.color));
        assertTrue(game.resign(white));

        assertFalse(game.chessboard.hasKing(white));
        assertSame(game.settings.getPlayerBlack(), game.getActivePlayer());
    }

    @Test
    public void resignationIsRestoredFromRegionalMoveHistory() throws IOException
    {
        Game game = start(threeKings().place(ROOK, 2, 0, 0, THIRD), 2);
        assertTrue(game.resign(game.settings.getPlayerNeutral()));
        File saved = files.newFile("resignation.jchess");

        save(game, saved);
        Game loaded = Game.readSavedGame(saved);

        assertFalse(loaded.chessboard.hasKing(loaded.settings.getPlayerNeutral()));
        assertSame(loaded.settings.getPlayerWhite(), loaded.getActivePlayer());
        assertNull(loaded.getWinner());
    }

    private static BoardSetup threeKings()
    {
        return BoardSetup.empty(BoardTopology.THREE_PLAYER)
                .place(KING, 0, 4, 0, TOP).place(KING, 1, 4, 0, BOTTOM).place(KING, 2, 4, 0, THIRD);
    }

    private static Game start(BoardSetup setup, int starter)
    {
        Game game = new Game(BoardTopology.THREE_PLAYER, new FixedRandom(starter));
        game.chessboard.setBoardSetup(setup);
        game.newGame();
        return game;
    }

    private static Square cell(Game game, int region, int file, int rank)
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
