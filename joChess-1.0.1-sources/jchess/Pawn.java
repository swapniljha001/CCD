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

import java.util.ArrayList;
import java.awt.Graphics;
import java.awt.Image;

/**
 * Class to represent a pawn piece
 * Pawn can move only forvard and can beat only across
 * In first move pawn can move 2 sqares
 * pawn can be upgreade to rook, knight, bishop, Queen if it's in the
 * squers nearest the side where opponent is lockated
 * Firat move of pawn:
 *       |_|_|_|_|_|_|_|_|7
|_|_|_|_|_|_|_|_|6
|_|_|_|X|_|_|_|_|5
|_|_|_|X|_|_|_|_|4
|_|_|_|P|_|_|_|_|3
|_|_|_|_|_|_|_|_|2
|_|_|_|_|_|_|_|_|1
|_|_|_|_|_|_|_|_|0
0 1 2 3 4 5 6 7
 *
 * Move of a pawn:
 *       |_|_|_|_|_|_|_|_|7
|_|_|_|_|_|_|_|_|6
|_|_|_|_|_|_|_|_|5
|_|_|_|X|_|_|_|_|4
|_|_|_|P|_|_|_|_|3
|_|_|_|_|_|_|_|_|2
|_|_|_|_|_|_|_|_|1
|_|_|_|_|_|_|_|_|0
0 1 2 3 4 5 6 7
 * Beats with can take pawn:
 *       |_|_|_|_|_|_|_|_|7
|_|_|_|_|_|_|_|_|6
|_|_|_|_|_|_|_|_|5
|_|_|X|_|X|_|_|_|4
|_|_|_|P|_|_|_|_|3
|_|_|_|_|_|_|_|_|2
|_|_|_|_|_|_|_|_|1
|_|_|_|_|_|_|_|_|0
0 1 2 3 4 5 6 7
 */
public class Pawn extends Piece
{

    boolean down;
    protected static final Image imageWhite = GUI.loadImage("Pawn-W.png");
    protected static final Image imageBlack = GUI.loadImage("Pawn-B.png");
    public static short value = 1;

    Pawn(Chessboard chessboard, Player player)
    {
        super(chessboard, player);
        //this.setImages("Pawn-W.png", "Pawn-B.png");
        this.symbol = "";
        this.setImage();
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
        if (square != null)
        {
            int direction = forwardDirection();
            addStep(squares, square, -1, direction);
            addStep(squares, square, 1, direction);
        }
        return squares;
    }

    @Override
    public ArrayList<Square> allMoves()
    {
        ArrayList<Square> moves = new ArrayList<Square>();
        if (square == null)
        {
            return moves;
        }

        int direction = forwardDirection();
        for (BoardTopology.Step step : chessboard.steps(square, 0, direction))
        {
            Square forward = chessboard.squareAt(step);
            if (forward.piece == null)
            {
                addIfKingSafe(moves, forward);
                int homeRank = player.goDown ? 1 : 6;
                if (square.pozY == homeRank && (!chessboard.isThreePlayer() || square.getRegion() == player.homeRegion))
                {
                    Square doubleStep = chessboard.offset(forward, 0, direction);
                    if (doubleStep != null && doubleStep.piece == null)
                    {
                        addIfKingSafe(moves, doubleStep);
                    }
                }
            }
        }

        for (Square target : attackSquares())
        {
            if (target.piece != null || chessboard.enPassantCapture(square, target) != null)
            {
                addIfKingSafe(moves, target);
            }
        }
        return moves;
    }

    // Removed private so Chessboard can reuse this regional direction for en passant.
    int forwardDirection()
    {
        // After crossing from its home region a pawn faces the opposing outer edge.
        return chessboard.usesRegionalMovement() && square.getRegion() != player.homeRegion
                ? -player.pawnDirection() : player.pawnDirection();
    }

    void promote(Piece newPiece)
    {
        throw new UnsupportedOperationException("Not supported yet.");
    }
}
