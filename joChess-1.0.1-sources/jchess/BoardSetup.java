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
package jchess;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Says which piece starts on which square.
 * It only holds a list of placements (piece type, square, side). It does not
 * create pieces and does not know about windows, so it can be tested without Swing.
 *
 * BoardSetup.standard(...) is the normal two-player chess setup and is the default.
 * For a small test setup, build your own with BoardSetup.empty().place(...).
 * The board stays 8 x 8 and has two sides only.
 */
public class BoardSetup
{

    /** The kinds of pieces. */
    public enum Type
    {
        ROOK, KNIGHT, BISHOP, QUEEN, KING, PAWN
    }

    /** TOP = the player whose pieces start on rows 0 and 1, BOTTOM = rows 6 and 7. */
    public enum Side
    {
        TOP, BOTTOM
    }

    /** One piece on one square. x is the column 0-7, y is the row 0-7. */
    public static class Placement
    {

        public final Type type;
        public final int x;
        public final int y;
        public final Side side;

        public Placement(Type type, int x, int y, Side side)
        {
            this.type = type;
            this.x = x;
            this.y = y;
            this.side = side;
        }
    }

    private final List<Placement> placements = new ArrayList<Placement>();

    /** A setup with no pieces. Use place(...) to fill it. */
    public static BoardSetup empty()
    {
        return new BoardSetup();
    }

    /**
     * The normal two-player start position.
     * @param upsideDown true if white is on top: then queen and king swap columns,
     *                   the same as the old code did
     */
    public static BoardSetup standard(boolean upsideDown)
    {
        BoardSetup setup = new BoardSetup();
        setup.addBackRow(0, Side.TOP, upsideDown);
        setup.addPawnRow(1, Side.TOP);
        setup.addBackRow(7, Side.BOTTOM, upsideDown);
        setup.addPawnRow(6, Side.BOTTOM);
        return setup;
    }

    /**
     * Adds one piece. Rejects squares outside the 8 x 8 board and squares that are already used.
     * @return this setup, so calls can be chained
     */
    public BoardSetup place(Type type, int x, int y, Side side)
    {
        if (x < 0 || x > 7 || y < 0 || y > 7)
        {
            throw new IllegalArgumentException("Square is outside the 8 x 8 board: " + x + "," + y);
        }
        for (Placement p : placements)
        {
            if (p.x == x && p.y == y)
            {
                throw new IllegalArgumentException("Square is already used: " + x + "," + y);
            }
        }
        placements.add(new Placement(type, x, y, side));
        return this;
    }

    /** All placements, in the order they were added. The list cannot be changed. */
    public List<Placement> getPlacements()
    {
        return Collections.unmodifiableList(placements);
    }

    private void addBackRow(int y, Side side, boolean upsideDown)
    {
        place(Type.ROOK, 0, y, side);
        place(Type.KNIGHT, 1, y, side);
        place(Type.BISHOP, 2, y, side);
        place(Type.QUEEN, upsideDown ? 4 : 3, y, side);
        place(Type.KING, upsideDown ? 3 : 4, y, side);
        place(Type.BISHOP, 5, y, side);
        place(Type.KNIGHT, 6, y, side);
        place(Type.ROOK, 7, y, side);
    }

    private void addPawnRow(int y, Side side)
    {
        for (int x = 0; x < 8; x++)
        {
            place(Type.PAWN, x, y, side);
        }
    }
}
