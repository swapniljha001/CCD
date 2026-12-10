package jchess;

import java.util.Random;
import org.junit.Test;

import static jchess.BoardSetup.Side.BOTTOM;
import static jchess.BoardSetup.Side.THIRD;
import static jchess.BoardSetup.Side.TOP;
import static jchess.BoardSetup.Type.*;
import static org.junit.Assert.*;

public class ThreePlayerGameTest
{
    @Test
    public void standardSetupHasSixteenPiecesPerPlayerInTheirHomeRanks()
    {
        Game game = start(null, 2);
        Player[] players = {game.settings.getPlayerWhite(), game.settings.getPlayerBlack(),
            game.settings.getPlayerNeutral()};
        String[] backRank = {"Rook", "Knight", "Bishop", "Queen", "King", "Bishop", "Knight", "Rook"};

        for (int region = 0; region < players.length; region++)
        {
            for (int file = 0; file < backRank.length; file++)
            {
                Piece main = cell(game, region, file, 0).piece;
                Piece pawn = cell(game, region, file, 1).piece;
                assertEquals(backRank[file], main.name);
                assertTrue(pawn instanceof Pawn);
                assertSame(players[region], main.player);
                assertSame(players[region], pawn.player);
                assertEquals(1, pawn.player.pawnDirection());
                assertNull(cell(game, region, file, 2).piece);
                assertNull(cell(game, region, file, 3).piece);
            }
        }
    }

    @Test
    public void choosesStarterOnceAndRecordsOnlyLegalMovesInClockwiseOrder()
    {
        FixedRandom random = new FixedRandom(2);
        Game game = new Game(BoardTopology.THREE_PLAYER, random);
        game.newGame();
        assertSame(game.settings.getPlayerNeutral(), game.getStartingPlayer());
        assertSame(game.getStartingPlayer(), game.getActivePlayer());

        assertFalse(game.playMove(cell(game, 0, 0, 1), cell(game, 0, 0, 2)));
        assertFalse(game.playMove(cell(game, 2, 0, 1), cell(game, 0, 0, 2)));
        assertFalse(game.playMove(cell(game, 2, 0, 1), new Square(cell(game, 2, 0, 2))));
        assertNull(game.moves.getLastMoveFromHistory());

        assertTrue(game.playMove(cell(game, 2, 0, 1), cell(game, 2, 0, 3)));
        Move first = game.moves.getLastMoveFromHistory();
        assertEquals(2, first.getFrom().getRegion());
        assertEquals(2, first.getTo().getRegion());
        assertSame(game.getStartingPlayer(), first.getMovedPiece().player);
        assertSame(game.settings.getPlayerWhite(), game.getActivePlayer());
        assertTrue(game.playMove(cell(game, 0, 1, 0), cell(game, 0, 2, 2)));
        assertSame(game.settings.getPlayerBlack(), game.getActivePlayer());
        assertTrue(game.playMove(cell(game, 1, 0, 1), cell(game, 1, 0, 2)));
        assertSame(game.getStartingPlayer(), game.getActivePlayer());
        assertEquals(1, random.calls);

        game.newGame();
        assertEquals(2, random.calls);
        assertNull(game.moves.getLastMoveFromHistory());
        assertNull(cell(game, 2, 0, 3).piece);
    }

    @Test
    public void eitherActiveOpponentCanGiveCheck()
    {
        for (BoardSetup.Side opponent : new BoardSetup.Side[] {BOTTOM, THIRD})
        {
            Game game = start(threeKings().place(ROOK, 0, 4, 3, opponent)
                    .place(ROOK, 0, 0, 0, TOP), 0);

            assertTrue(game.chessboard.isKingInCheck(Player.colors.white));
            assertFalse(game.playMove(cell(game, 0, 0, 0), cell(game, 0, 0, 1)));
            assertSame(game.settings.getPlayerWhite(), game.getActivePlayer());
            assertTrue(game.playMove(cell(game, 0, 4, 0), cell(game, 0, 5, 0)));
            assertFalse(game.chessboard.isKingInCheck(Player.colors.white));
        }
    }

    @Test
    public void blockingOneOpponentDoesNotExcuseCheckFromTheOther()
    {
        Game game = start(threeKings().place(ROOK, 0, 4, 3, BOTTOM)
                .place(ROOK, 0, 7, 0, THIRD).place(ROOK, 0, 3, 1, TOP), 0);
        Square source = cell(game, 0, 3, 1);
        Square block = cell(game, 0, 4, 1);
        Piece rook = source.piece;

        assertFalse(game.playMove(source, block));
        assertSame(rook, source.piece);
        assertSame(source, rook.square);
        assertNull(block.piece);
    }

    @Test
    public void kingCannotCaptureADefendedPieceOrWalkIntoARookRay()
    {
        Game game = start(threeKings().place(KNIGHT, 0, 5, 0, BOTTOM)
                .place(ROOK, 0, 0, 0, THIRD), 0);
        Square king = cell(game, 0, 4, 0);
        Square knight = cell(game, 0, 5, 0);
        Piece originalKing = king.piece;
        Piece originalKnight = knight.piece;

        assertFalse(game.playMove(king, knight));
        assertSame(originalKing, king.piece);
        assertSame(originalKnight, knight.piece);
        assertSame(king, originalKing.square);
        assertSame(knight, originalKnight.square);
    }

    @Test
    public void aThreatenedKingIsNeverACaptureDestination()
    {
        BoardSetup setup = BoardSetup.empty(BoardTopology.THREE_PLAYER)
                .place(KING, 0, 7, 0, TOP).place(ROOK, 0, 0, 0, TOP)
                .place(KING, 0, 0, 3, BOTTOM).place(KING, 2, 4, 0, THIRD);
        Game game = start(setup, 0);
        Square rook = cell(game, 0, 0, 0);
        Square otherKing = cell(game, 0, 0, 3);

        assertTrue(game.chessboard.isKingInCheck(Player.colors.black));
        assertFalse(game.playMove(rook, otherKing));
        assertThrows(IllegalArgumentException.class, () -> game.chessboard.move(rook, otherKing));
        assertTrue(otherKing.piece instanceof King);
    }

    @Test
    public void slidersStopAtOccupantsAndPawnsUseDifferentCaptureSquares()
    {
        Game game = start(BoardSetup.empty(BoardTopology.THREE_PLAYER)
                .place(KING, 0, 7, 3, TOP).place(KING, 1, 4, 0, BOTTOM).place(KING, 2, 4, 0, THIRD)
                .place(BISHOP, 0, 1, 0, TOP).place(QUEEN, 0, 7, 0, TOP)
                .place(PAWN, 0, 4, 1, TOP).place(KNIGHT, 0, 3, 2, THIRD)
                .place(PAWN, 0, 5, 2, BOTTOM).place(PAWN, 0, 7, 1, BOTTOM), 0);
        Piece bishop = cell(game, 0, 1, 0).piece;
        Piece queen = cell(game, 0, 7, 0).piece;
        Piece pawn = cell(game, 0, 4, 1).piece;

        assertTrue(bishop.allMoves().contains(cell(game, 0, 3, 2)));
        assertFalse(bishop.allMoves().contains(cell(game, 0, 4, 3)));
        assertTrue(queen.allMoves().contains(cell(game, 0, 6, 1)));
        assertTrue(queen.allMoves().contains(cell(game, 0, 7, 1)));
        assertFalse(queen.allMoves().contains(cell(game, 0, 7, 2)));
        assertTrue(pawn.allMoves().contains(cell(game, 0, 4, 2)));
        assertTrue(pawn.allMoves().contains(cell(game, 0, 3, 2)));
        assertTrue(pawn.allMoves().contains(cell(game, 0, 5, 2)));
        Piece captured = cell(game, 0, 5, 2).piece;
        assertTrue(game.playMove(cell(game, 0, 4, 1), cell(game, 0, 5, 2)));
        assertSame(pawn, cell(game, 0, 5, 2).piece);
        assertNull(captured.square);
        assertSame(captured, game.moves.getLastMoveFromHistory().getTakenPiece());
    }

    @Test
    public void clockwiseTurnSkipsAPlayerWithoutAKing()
    {
        Game game = start(threeKings().place(PAWN, 0, 5, 1, TOP), 0);
        game.chessboard.removeKing(game.settings.getPlayerBlack());

        assertTrue(game.playMove(cell(game, 0, 5, 1), cell(game, 0, 5, 2)));
        assertSame(game.settings.getPlayerNeutral(), game.getActivePlayer());
        assertNull(game.getWinner());
    }

    @Test
    public void initialStalemateKeepsTheOtherPiecesAndContinues()
    {
        Game game = start(trappedWhiteKing().place(PAWN, 1, 7, 0, TOP), 0);
        assertNull(cell(game, 0, 0, 0).piece);
        assertTrue(cell(game, 1, 7, 0).piece instanceof Pawn);
        assertSame(game.settings.getPlayerBlack(), game.getActivePlayer());
        assertNull(game.getWinner());
        assertFalse(game.blockedChessboard);
    }

    @Test
    public void regionalMateIsEliminatedWhenThePlayerTurnArrives()
    {
        Game game = start(trappedWhiteKing().place(ROOK, 0, 0, 3, BOTTOM)
                .place(PAWN, 2, 0, 1, THIRD), 2);

        assertTrue(game.playMove(cell(game, 2, 0, 1), cell(game, 2, 0, 2)));
        assertFalse(game.chessboard.hasKing(game.settings.getPlayerWhite()));
        assertSame(game.settings.getPlayerBlack(), game.getActivePlayer());
    }

    @Test
    public void checkmatedPlayerIsEliminatedWhenTheirTurnArrives()
    {
        Game game = start(checkmatedWhiteWithNeutralMove(), 2);
        Player white = game.settings.getPlayerWhite();
        Piece retainedPawn = cell(game, 2, 7, 1).piece;

        assertTrue(game.chessboard.isKingInCheck(white.color));
        assertFalse(game.chessboard.hasLegalMove(white));
        assertTrue(game.playMove(cell(game, 2, 0, 1), cell(game, 2, 0, 2)));

        assertFalse(game.chessboard.hasKing(white));
        assertSame(retainedPawn, cell(game, 2, 7, 1).piece);
        assertTrue(retainedPawn.allMoves().isEmpty());
        assertSame(game.settings.getPlayerBlack(), game.getActivePlayer());
        assertNull(game.getWinner());
    }

    @Test
    public void checkmateWithTwoPlayersLeftAwardsTheLastSurvivingKing()
    {
        Game game = start(checkmatedWhiteWithNeutralMove(), 2);
        Player black = game.settings.getPlayerBlack();
        game.chessboard.removeKing(black);

        assertTrue(game.playMove(cell(game, 2, 0, 1), cell(game, 2, 0, 2)));

        assertFalse(game.chessboard.hasKing(game.settings.getPlayerWhite()));
        assertSame(game.settings.getPlayerNeutral(), game.getWinner());
        assertTrue(game.blockedChessboard);
    }

    @Test
    public void allImmobileOpponentsAreEliminatedBeforeChoosingTheWinner()
    {
        BoardSetup setup = BoardSetup.empty(BoardTopology.THREE_PLAYER)
                .place(KING, 0, 0, 0, TOP).place(KING, 1, 0, 0, BOTTOM)
                .place(KING, 1, 2, 2, THIRD).place(QUEEN, 0, 1, 2, THIRD)
                .place(ROOK, 0, 0, 3, THIRD).place(QUEEN, 1, 1, 2, THIRD)
                .place(PAWN, 2, 0, 1, THIRD);
        Game game = start(setup, 2);
        Player white = game.settings.getPlayerWhite();
        Player black = game.settings.getPlayerBlack();

        assertTrue(game.chessboard.isKingInCheck(white.color));
        assertFalse("White king escapes: " + coordinates(cell(game, 0, 0, 0).piece.allMoves()),
                game.chessboard.hasLegalMove(white));
        assertFalse(game.chessboard.isKingInCheck(black.color));
        assertFalse(game.chessboard.hasLegalMove(black));

        assertTrue(game.playMove(cell(game, 2, 0, 1), cell(game, 2, 0, 2)));

        assertFalse(game.chessboard.hasKing(white));
        assertFalse(game.chessboard.hasKing(black));
        assertSame(game.settings.getPlayerNeutral(), game.getWinner());
    }

    @Test
    public void classicMoveEntryStillReachesCheckmateThroughTheSharedValidation()
    {
        Game game = new Game();
        game.settings.setGameType(Settings.gameTypes.local);
        game.settings.getPlayerWhite().setType(Player.playerTypes.localUser);
        game.settings.getPlayerBlack().setType(Player.playerTypes.localUser);
        game.newGame();

        assertTrue(game.simulateMove(5, 6, 5, 5));
        assertTrue(game.simulateMove(4, 1, 4, 3));
        assertTrue(game.simulateMove(6, 6, 6, 4));
        assertTrue(game.simulateMove(3, 0, 7, 4));
        assertSame(game.settings.getPlayerWhite(), game.getActivePlayer());
        assertEquals(1, game.chessboard.getKingStatus(Player.colors.white));
    }

    private static BoardSetup threeKings()
    {
        return BoardSetup.empty(BoardTopology.THREE_PLAYER)
                .place(KING, 0, 4, 0, TOP).place(KING, 1, 4, 0, BOTTOM).place(KING, 2, 4, 0, THIRD);
    }

    private static BoardSetup trappedWhiteKing()
    {
        return BoardSetup.empty(BoardTopology.THREE_PLAYER).place(KING, 0, 0, 0, TOP)
                .place(KING, 0, 2, 2, BOTTOM).place(QUEEN, 0, 1, 2, BOTTOM).place(KING, 2, 4, 0, THIRD);
    }

    private static BoardSetup checkmatedWhiteWithNeutralMove()
    {
        return BoardSetup.empty(BoardTopology.THREE_PLAYER).place(KING, 0, 0, 0, TOP)
                .place(KING, 1, 4, 0, BOTTOM).place(KING, 2, 4, 0, THIRD)
                .place(QUEEN, 0, 1, 2, THIRD).place(ROOK, 0, 0, 3, THIRD)
                .place(PAWN, 2, 0, 1, THIRD).place(PAWN, 2, 7, 1, TOP);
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

    private static String coordinates(Iterable<Square> squares)
    {
        String result = "";
        for (Square square : squares)
        {
            result += square.getRegion() + ":" + square.pozX + ":" + square.pozY + " ";
        }
        return result;
    }

    private static class FixedRandom extends Random
    {
        private final int starter;
        private int calls;

        FixedRandom(int starter)
        {
            this.starter = starter;
        }

        @Override
        public int nextInt(int bound)
        {
            assertEquals(3, bound);
            calls++;
            return starter;
        }
    }
}
