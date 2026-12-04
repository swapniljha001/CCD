/*
#    This program is free software: you can redistribute it and/or modify
#    it under the terms of the GNU General Public License as published by
#    the Free Software Foundation, either version 3 of the License, or
#    (at your option) any later version.
#
#    This program is distributed in the hope that it will be useful,
#    but WITHOUT ANY WARRANTY; without even the implied warranty of
#    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
#    GNU General Public License for more details.
#
#    You should have received a copy of the GNU General Public License
#    along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

/*
 * Authors:
 * Mateusz Sławomir Lach ( matlak, msl )
 * Damian Marciniak
 */
package jchess;

/**
 * Class to represent a chess pawn king. King is the most important
 * piece for the game. Loose of king is the and of game.
 * When king is in danger by the opponent then it's a Checked, and when have
 * no other escape then stay on a square "in danger" by the opponent
 * then it's a CheckedMate, and the game is over.
 *
 *       |_|_|_|_|_|_|_|_|7
        |_|_|_|_|_|_|_|_|6
        |_|_|_|_|_|_|_|_|5
        |_|_|X|X|X|_|_|_|4
        |_|_|X|K|X|_|_|_|3
        |_|_|X|X|X|_|_|_|2
        |_|_|_|_|_|_|_|_|1
        |_|_|_|_|_|_|_|_|0
        0 1 2 3 4 5 6 7
 */
import java.util.ArrayList;
import java.awt.Image;

public class King extends Piece
{

    public boolean wasMotion = false;//maybe change to: 'wasMotioned'
    //public boolean checked     = false;
    public static short value = 99;
    private static final Image imageWhite = GUI.loadImage("King-W.png");
    private static final Image imageBlack = GUI.loadImage("King-B.png");

    King(Chessboard chessboard, Player player)
    {
        super(chessboard, player);
        //this.setImages("King-W.png", "King-B.png");
        this.symbol = "K";
        this.setImage();
        //this.image = imageWhite;
    }

    @Override
    void setImage()
    {
        if (this.player.color == this.player.color.black)
        {
            image = imageBlack;
        }
        else
        {
            image = imageWhite;
        }
        orgImage = image;
    }

    @Override
    ArrayList<Square> attackSquares()
    {
        ArrayList<Square> squares = new ArrayList<Square>();
        for (int file = -1; file <= 1; file++)
        {
            for (int rank = -1; rank <= 1; rank++)
            {
                if (file != 0 || rank != 0)
                {
                    addStep(squares, file, rank);
                }
            }
        }
        return squares;
    }

    @Override
    public ArrayList<Square> allMoves()
    {
        ArrayList<Square> moves = super.allMoves();
        if (square != null && !chessboard.isThreePlayer() && !wasMotion && !isChecked())
        {
            addClassicCastling(moves, 0, -1);
            addClassicCastling(moves, 7, 1);
        }
        return moves;
    }

    private void addClassicCastling(ArrayList<Square> moves, int rookFile, int direction)
    {
        Piece rook = chessboard.getSquareAt(rookFile, square.pozY).piece;
        if (!(rook instanceof Rook) || rook.player != player || ((Rook) rook).wasMotion
                || Math.abs(rookFile - square.pozX) < 3)
        {
            return;
        }

        for (int file = square.pozX + direction; file != rookFile; file += direction)
        {
            if (!chessboard.isEmpty(file, square.pozY))
            {
                return;
            }
        }
        Square through = chessboard.offset(square, direction, 0);
        if (chessboard.isKingSafeAfterMove(square, through))
        {
            addIfKingSafe(moves, chessboard.offset(square, direction * 2, 0));
        }
    }

    public boolean isChecked()
    {
        return chessboard.isAttacked(square, player);
    }

    /** Returns 0 with a legal move, 1 for checkmate, or 2 for stalemate. */
    public int isCheckmatedOrStalemated()
    {
        if (chessboard.hasLegalMove(player))
        {
            return 0;
        }
        return isChecked() ? 1 : 2;
    }

    public boolean willBeSafeWhenMoveOtherPiece(Square from, Square to)
    {
        return chessboard.isKingSafeAfterMove(from, to);
    }
}
