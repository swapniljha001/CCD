package jchess;

import java.util.List;
import org.junit.Test;

import static jchess.BoardSetup.Side.BOTTOM;
import static jchess.BoardSetup.Side.TOP;
import static jchess.BoardSetup.Type.KING;
import static jchess.BoardSetup.Type.PAWN;
import static org.junit.Assert.*;

/**
 * Shows that promotion rules run with a test chooser, without any dialog or window.
 */
public class PromotionChooserTest
{
    @Test
    public void pawnPromotesToTheChoiceOfAnInjectedChooser()
    {
        Game game = new Game();
        game.chessboard.setBoardSetup(BoardSetup.empty()
                .place(KING, 4, 0, TOP).place(KING, 4, 7, BOTTOM).place(PAWN, 0, 1, BOTTOM));
        game.newGame();
        final List<?>[] offered = new List<?>[1];

        game.chessboard.move(game.chessboard.getSquareAt(0, 1), game.chessboard.getSquareAt(0, 0),
                false, true, choices -> {
                    offered[0] = choices;
                    return "Queen";
                });

        assertEquals(PromotionPolicy.allowedChoices(), offered[0]);
        assertTrue(game.chessboard.getSquareAt(0, 0).piece instanceof Queen);
        assertNull(game.chessboard.getSquareAt(0, 1).piece);
    }

    @Test(expected = IllegalArgumentException.class)
    public void invalidChoiceFromTheChooserIsRejected()
    {
        Game game = new Game();
        game.chessboard.setBoardSetup(BoardSetup.empty()
                .place(KING, 4, 0, TOP).place(KING, 4, 7, BOTTOM).place(PAWN, 0, 1, BOTTOM));
        game.newGame();

        game.chessboard.move(game.chessboard.getSquareAt(0, 1), game.chessboard.getSquareAt(0, 0),
                false, true, choices -> "King");
    }
}
