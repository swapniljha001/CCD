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
 * Placements use the local coordinates of the selected board layout.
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
        TOP, BOTTOM, THIRD
    }

    /** One piece on one square, in local file and rank coordinates. */
    public static class Placement
    {

        public final Type type;
        public final int region;
        public final int x;
        public final int y;
        public final Side side;

        public Placement(Type type, int x, int y, Side side)
        {
            this(type, 0, x, y, side);
        }

        Placement(Type type, int region, int x, int y, Side side)
        {
            this.type = type;
            this.region = region;
            this.x = x;
            this.y = y;
            this.side = side;
        }
    }

    private final List<Placement> placements = new ArrayList<Placement>();
    private final BoardTopology topology;

    public BoardSetup()
    {
        this(BoardTopology.CLASSIC);
    }

    private BoardSetup(BoardTopology topology)
    {
        this.topology = topology;
    }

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
        setup.addBackRow(0, 0, Side.TOP, upsideDown);
        setup.addPawnRow(0, 1, Side.TOP);
        setup.addBackRow(0, 7, Side.BOTTOM, upsideDown);
        setup.addPawnRow(0, 6, Side.BOTTOM);
        return setup;
    }

    static BoardSetup threePlayer()
    {
        BoardSetup setup = empty(BoardTopology.THREE_PLAYER);
        Side[] sides = Side.values();
        for (int region = 0; region < sides.length; region++)
        {
            setup.addBackRow(region, 0, sides[region], false);
            setup.addPawnRow(region, 1, sides[region]);
        }
        return setup;
    }

    static BoardSetup empty(BoardTopology topology)
    {
        return new BoardSetup(topology);
    }

    /**
     * Adds one piece to region zero. Rejects out-of-bounds and occupied placements.
     * @return this setup, so calls can be chained
     */
    public BoardSetup place(Type type, int x, int y, Side side)
    {
        return place(type, 0, x, y, side);
    }

    BoardSetup place(Type type, int region, int x, int y, Side side)
    {
        if (!topology.contains(region, x, y))
        {
            throw new IllegalArgumentException("Square is outside the board: " + region + "," + x + "," + y);
        }
        for (Placement p : placements)
        {
            if (p.region == region && p.x == x && p.y == y)
            {
                throw new IllegalArgumentException("Square is already used: " + x + "," + y);
            }
        }
        placements.add(new Placement(type, region, x, y, side));
        return this;
    }

    /** All placements, in the order they were added. The list cannot be changed. */
    public List<Placement> getPlacements()
    {
        return Collections.unmodifiableList(placements);
    }

    private void addBackRow(int region, int y, Side side, boolean upsideDown)
    {
        place(Type.ROOK, region, 0, y, side);
        place(Type.KNIGHT, region, 1, y, side);
        place(Type.BISHOP, region, 2, y, side);
        place(Type.QUEEN, region, upsideDown ? 4 : 3, y, side);
        place(Type.KING, region, upsideDown ? 3 : 4, y, side);
        place(Type.BISHOP, region, 5, y, side);
        place(Type.KNIGHT, region, 6, y, side);
        place(Type.ROOK, region, 7, y, side);
    }

    private void addPawnRow(int region, int y, Side side)
    {
        for (int x = 0; x < 8; x++)
        {
            place(Type.PAWN, region, x, y, side);
        }
    }
}
