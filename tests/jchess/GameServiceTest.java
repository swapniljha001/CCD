package jchess;

import java.util.Random;
import org.junit.Test;

import static org.junit.Assert.*;

public class GameServiceTest
{
    /** Always picks the player with the given index as starter. */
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
            return starter;
        }
    }

    @Test
    public void newGameHasNinetySixCellsAndOnlyTheStarterToMove()
    {
        GameService service = new GameService(new FixedRandom(0));
        GameService.State state = service.state();

        assertEquals(96, state.cells.size());
        assertEquals("white", state.turn);
        assertEquals("playing", state.status);
        assertNull(state.winner);
    }

    @Test
    public void legalMoveChangesBoardAndTurn()
    {
        GameService service = new GameService(new FixedRandom(0));

        service.move(0, 0, 1, 0, 0, 3);

        GameService.State state = service.state();
        assertEquals("black", state.turn);
        assertNull(cell(state, 0, 0, 1).piece);
        assertEquals("Pawn", cell(state, 0, 0, 3).piece);
    }

    @Test
    public void illegalMoveIsRejectedWithAReasonAndChangesNothing()
    {
        GameService service = new GameService(new FixedRandom(0));

        try
        {
            service.move(0, 0, 1, 0, 0, 6);
            fail("expected a rejection");
        }
        catch (IllegalArgumentException expected)
        {
            assertFalse(expected.getMessage().isEmpty());
        }
        assertEquals("white", service.state().turn);
    }

    @Test
    public void movingAnotherPlayersPieceIsRejected()
    {
        GameService service = new GameService(new FixedRandom(0));

        try
        {
            service.move(1, 0, 1, 1, 0, 3);
            fail("expected a rejection");
        }
        catch (IllegalArgumentException expected)
        {
            assertTrue(expected.getMessage().contains("turn"));
        }
    }

    private static GameService.Cell cell(GameService.State state, int region, int file, int rank)
    {
        for (GameService.Cell c : state.cells)
        {
            if (c.region == region && c.file == file && c.rank == rank)
            {
                return c;
            }
        }
        throw new AssertionError("no such cell");
    }
}
