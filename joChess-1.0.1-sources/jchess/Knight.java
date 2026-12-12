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
 * Class to represent a chess pawn knight
 */
public class Knight extends Piece
{

    public static short value = 3;
    protected static final Image imageWhite = GUI.loadImage("Knight-W.png");
    protected static final Image imageBlack = GUI.loadImage("Knight-B.png");

    Knight(Chessboard chessboard, Player player)
    {
        super(chessboard, player);//call initializer of super type: Piece
        //this.setImages("Knight-W.png", "Knight-B.png");
        this.symbol = "N";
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

    private static final int[][] JUMPS = {
        {-2, 1}, {-1, 2}, {1, 2}, {2, 1},
        {2, -1}, {1, -2}, {-1, -2}, {-2, -1}
    };

    @Override
    ArrayList<Square> attackSquares()
    {
        ArrayList<Square> squares = new ArrayList<Square>();
        if (square != null)
        {
            for (int[] jump : JUMPS)
            {
                int file = Integer.signum(jump[0]);
                int rank = Integer.signum(jump[1]);
                int straightFile = Math.abs(jump[0]) == 2 ? file : 0;
                int straightRank = Math.abs(jump[1]) == 2 ? rank : 0;
                addJump(squares, straightFile, straightRank, file, rank);
                addJump(squares, file, rank, straightFile, straightRank);
            }
        }
        return squares;
    }

    private void addJump(ArrayList<Square> squares, int firstFile, int firstRank, int lastFile, int lastRank)
    {
        // Both orders of the axial and diagonal legs can reach a seam. A jump ignores the intermediate piece.
        for (BoardTopology.Step first : chessboard.steps(square, firstFile, firstRank))
        {
            int direction = first.region == square.getRegion() ? 1 : -1;
            addStep(squares, chessboard.squareAt(first), direction * lastFile, direction * lastRank);
        }
    }
}
