package jchess;

import java.util.HashSet;
import java.util.Set;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class BoardTopologyTest
{
    @Test
    public void threeRegionsContain96DistinctSquares()
    {
        Chessboard board = threePlayerBoard();
        Set<Square> squares = new HashSet<Square>();
        for (int region = 0; region < 3; region++)
        {
            for (int file = 0; file < 8; file++)
            {
                for (int rank = 0; rank < 4; rank++)
                {
                    Square square = board.getSquareAt(region, file, rank);
                    assertNotNull(square);
                    assertEquals(region, square.getRegion());
                    assertEquals(file, square.pozX);
                    assertEquals(rank, square.pozY);
                    assertTrue(squares.add(square));
                    assertSame(square, board.getSquareAt(region, file, rank));
                }
            }
        }
        assertEquals(96, squares.size());
    }

    @Test
    public void lookupRejectsCoordinatesPastEveryRegionEdge()
    {
        Chessboard board = threePlayerBoard();
        assertNull(board.getSquareAt(-1, 0, 0));
        assertNull(board.getSquareAt(3, 0, 0));
        for (int region = 0; region < 3; region++)
        {
            for (int file = 0; file < 8; file++)
            {
                assertNull(board.getSquareAt(region, file, -1));
                assertNull(board.getSquareAt(region, file, 4));
            }
            for (int rank = 0; rank < 4; rank++)
            {
                assertNull(board.getSquareAt(region, -1, rank));
                assertNull(board.getSquareAt(region, 8, rank));
            }
        }
    }

    @Test
    public void squareCopyKeepsItsRegionForLookup()
    {
        Chessboard board = threePlayerBoard();
        Square original = board.getSquareAt(2, 4, 3);
        Square copy = new Square(original);

        assertNotSame(original, copy);
        assertSame(original, board.getSquareAt(copy.getRegion(), copy.pozX, copy.pozY));
    }

    @Test
    public void existingBoardConstructorKeepsItsEightByEightLookup()
    {
        Chessboard board = new Chessboard(new Settings(), null);
        for (int file = 0; file < 8; file++)
        {
            for (int rank = 0; rank < 8; rank++)
            {
                Square square = board.getSquareAt(file, rank);
                assertNotNull(square);
                assertSame(square, board.getSquareAt(0, file, rank));
                assertSame(square, board.squares[file][rank]);
            }
        }
        assertNull(board.getSquareAt(1, 0, 0));
        assertNull(board.getSquareAt(-1, 0));
        assertNull(board.getSquareAt(0, -1));
        assertNull(board.getSquareAt(8, 7));
        assertNull(board.getSquareAt(7, 8));
    }

    private static Chessboard threePlayerBoard()
    {
        return new Chessboard(new Settings(), null, BoardTopology.THREE_PLAYER);
    }
}
