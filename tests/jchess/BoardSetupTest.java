package jchess;

import java.util.List;

/** Tests for BoardSetup. No Swing needed. Run with: java jchess.BoardSetupTest */
public class BoardSetupTest
{

    static int failed = 0;

    static void check(String name, boolean ok)
    {
        System.out.println((ok ? "PASS " : "FAIL ") + name);
        if (!ok) failed++;
    }

    /** Draws the setup as 8 lines of 8 letters (. = empty). Capital = TOP side, small = BOTTOM side. */
    static String[] draw(BoardSetup setup)
    {
        char[][] g = new char[8][8];
        for (int y = 0; y < 8; y++) for (int x = 0; x < 8; x++) g[y][x] = '.';
        for (BoardSetup.Placement p : setup.getPlacements())
        {
            char c;
            switch (p.type)
            {
                case ROOK: c = 'r'; break;
                case KNIGHT: c = 'n'; break;
                case BISHOP: c = 'b'; break;
                case QUEEN: c = 'q'; break;
                case KING: c = 'k'; break;
                default: c = 'p';
            }
            g[p.y][p.x] = p.side == BoardSetup.Side.TOP ? Character.toUpperCase(c) : c;
        }
        String[] rows = new String[8];
        for (int y = 0; y < 8; y++) rows[y] = new String(g[y]);
        return rows;
    }

    static boolean same(String[] a, String[] b)
    {
        return java.util.Arrays.equals(a, b);
    }

    public static void main(String[] args)
    {
        String[] normal = {"RNBQKBNR", "PPPPPPPP", "........", "........", "........", "........", "pppppppp", "rnbqkbnr"};
        String[] upside = {"RNBKQBNR", "PPPPPPPP", "........", "........", "........", "........", "pppppppp", "rnbkqbnr"};
        check("standard setup: same pieces and positions as the old code", same(draw(BoardSetup.standard(false)), normal));
        check("standard setup upside down: queen and king swapped", same(draw(BoardSetup.standard(true)), upside));
        check("standard setup has 32 pieces", BoardSetup.standard(false).getPlacements().size() == 32);

        int kings = 0, pawns = 0;
        for (BoardSetup.Placement p : BoardSetup.standard(false).getPlacements())
        {
            if (p.type == BoardSetup.Type.KING) kings++;
            if (p.type == BoardSetup.Type.PAWN) pawns++;
        }
        check("two kings and 16 pawns", kings == 2 && pawns == 16);

        BoardSetup small = BoardSetup.empty()
                .place(BoardSetup.Type.KING, 4, 0, BoardSetup.Side.TOP)
                .place(BoardSetup.Type.KING, 4, 7, BoardSetup.Side.BOTTOM)
                .place(BoardSetup.Type.PAWN, 0, 6, BoardSetup.Side.BOTTOM);
        String[] expectSmall = {"....K...", "........", "........", "........", "........", "........", "p.......", "....k..."};
        check("small test setup has only the pieces we placed", same(draw(small), expectSmall));
        check("small test setup did not change the normal setup", same(draw(BoardSetup.standard(false)), normal));

        // Coordinates are zero-indexed; this checks rejection of column 8, not board dimensions directly.
        try
        {
            BoardSetup.empty().place(BoardSetup.Type.PAWN, 8, 0, BoardSetup.Side.TOP);
            check("rejects column 8 (valid columns are 0-7)", false);
        }
        catch (IllegalArgumentException e)
        {
            check("rejects column 8 (valid columns are 0-7)", true);
        }
        try
        {
            BoardSetup.empty().place(BoardSetup.Type.PAWN, 0, -1, BoardSetup.Side.TOP);
            check("rejects row -1", false);
        }
        catch (IllegalArgumentException e)
        {
            check("rejects row -1", true);
        }
        try
        {
            BoardSetup.empty().place(BoardSetup.Type.PAWN, 1, 1, BoardSetup.Side.TOP).place(BoardSetup.Type.ROOK, 1, 1, BoardSetup.Side.BOTTOM);
            check("rejects a square that is already used", false);
        }
        catch (IllegalArgumentException e)
        {
            check("rejects a square that is already used", true);
        }
        try
        {
            BoardSetup.standard(false).getPlacements().clear();
            check("placement list cannot be changed from outside", false);
        }
        catch (UnsupportedOperationException e)
        {
            check("placement list cannot be changed from outside", true);
        }

        System.out.println(failed == 0 ? "ALL PASSED" : failed + " FAILED");
        if (failed != 0) System.exit(1);
    }
}
