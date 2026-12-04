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


import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.util.ArrayList;
import java.util.Iterator;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 Class to represent a piece (any kind) - this class should be extended to represent pawn, bishop etc.
 */
public abstract class Piece
{

    Chessboard chessboard; // <-- this relations isn't in class diagram, but it's necessary :/
    public Square square;
    public Player player;
    String name;
    protected String symbol;
    protected static Image imageBlack;// = null;
    protected static Image imageWhite;// = null;
    public Image orgImage;
    public Image image;
    public static short value = 0;

    Piece(Chessboard chessboard, Player player)
    {
        this.chessboard = chessboard;
        this.player = player;
        if (player.color == player.color.black)
        {
            image = imageBlack;
        }
        else
        {
            image = imageWhite;
        }
        this.name = this.getClass().getSimpleName();

    }
    /* Method to draw piece on chessboard
     * @graph : where to draw
     */

    final void draw(Graphics g)
    {
        try
        {
            Graphics2D g2d = (Graphics2D) g;
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Point topLeft = this.chessboard.getTopLeftPoint();
            int height = this.chessboard.get_square_height();
            int x = (this.square.pozX * height) + topLeft.x;
            int y = (this.square.pozY * height) + topLeft.y;
            float addX = (height - image.getWidth(null)) / 2;
            float addY = (height - image.getHeight(null)) / 2;
            if (image != null && g != null)
            {
                Image tempImage = orgImage;
                BufferedImage resized = new BufferedImage(height, height, BufferedImage.TYPE_INT_ARGB_PRE);
                Graphics2D imageGr = (Graphics2D) resized.createGraphics();
                imageGr.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                imageGr.drawImage(tempImage, 0, 0, height, height, null);
                imageGr.dispose();
                image = resized.getScaledInstance(height, height, 0);
                g2d.drawImage(image, x, y, null);
            }
            else
            {
                System.out.println("image is null!");
            }

        }
        catch (java.lang.NullPointerException exc)
        {
            System.out.println("Something wrong when painting piece: " + exc.getMessage());
        }
    }

    void clean()
    {
    }

    /** method check if Piece can move to given square
     * @param square square where piece want to move (Square object)
     * @param allmoves  all moves which can piece do
     * */
    boolean canMove(Square square, ArrayList allmoves)
    {
        //throw new UnsupportedOperationException("Not supported yet.");
        ArrayList moves = allmoves;
        for (Iterator it = moves.iterator(); it.hasNext();)
        {
            Square sq = (Square) it.next();//get next from iterator
            if (sq == square)
            {//if adress is the same
                return true; //piece canMove
            }
        }
        return false;//if not, piece cannot move
    }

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
    }
    //void setImages(String white, String black) {
    /* method set image to black or white (depends on player color)
     * @white: String with name of image with white piece
     * @black: String with name of image with black piece
     * */
    //    this.imageBlack = black;
    //     this.imageWhite = white;
    //     if(player.color == player.color.black) {
    //         this.image = GUI.loadImage(imageBlack);
    //     } else {
    //          this.image = GUI.loadImage(imageWhite);
    //     }
    //  }/*--endOf-setImages(String white, String black)--*/

    public ArrayList<Square> allMoves()
    {
        ArrayList<Square> moves = new ArrayList<Square>();
        if (square != null)
        {
            for (Square target : attackSquares())
            {
                addIfKingSafe(moves, target);
            }
        }
        return moves;
    }

    /** Squares attacked by this piece, including the first occupied square along each ray. */
    abstract ArrayList<Square> attackSquares();

    protected void addIfKingSafe(ArrayList<Square> moves, Square target)
    {
        if (chessboard.isKingSafeAfterMove(square, target))
        {
            moves.add(target);
        }
    }

    protected void addStep(ArrayList<Square> squares, Square from, int fileDelta, int rankDelta)
    {
        for (BoardTopology.Step step : chessboard.steps(from, fileDelta, rankDelta))
        {
            addDestination(squares, chessboard.squareAt(step));
        }
    }

    protected void addDestination(ArrayList<Square> squares, Square target)
    {
        if (!squares.contains(target))
        {
            squares.add(target);
        }
    }

    protected void addStraightRays(ArrayList<Square> squares)
    {
        addRay(squares, 0, 1);
        addRay(squares, 0, -1);
        addRay(squares, -1, 0);
        addRay(squares, 1, 0);
    }

    protected void addDiagonalRays(ArrayList<Square> squares)
    {
        addRay(squares, -1, 1);
        addRay(squares, -1, -1);
        addRay(squares, 1, 1);
        addRay(squares, 1, -1);
    }

    private void addRay(ArrayList<Square> squares, int fileDelta, int rankDelta)
    {
        if (square != null)
        {
            extendRay(squares, square, fileDelta, rankDelta);
        }
    }

    private void extendRay(ArrayList<Square> squares, Square from, int fileDelta, int rankDelta)
    {
        for (BoardTopology.Step step : chessboard.steps(from, fileDelta, rankDelta))
        {
            Square target = chessboard.squareAt(step);
            addDestination(squares, target);
            if (target.piece == null)
            {
                extendRay(squares, target, step.fileDelta, step.rankDelta);
            }
        }
    }

    public String getSymbol()
    {
        return this.symbol;
    }
}