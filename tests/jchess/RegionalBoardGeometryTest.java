package jchess;

import java.awt.Shape;
import java.awt.geom.PathIterator;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

import static org.junit.Assert.*;

public class RegionalBoardGeometryTest
{
    private static final double EPSILON = 1e-12;
    private static final double SIN_120 = Math.sqrt(3) / 2;

    @Test
    public void allNinetySixCellPolygonsRotateWithTheirStableIds()
    {
        Square[][][] squares = createSquares();
        RegionalBoardGeometry geometry = new RegionalBoardGeometry(BoardTopology.THREE_PLAYER, squares);
        assertEquals(96, geometry.cells.size());
        for (RegionalBoardGeometry.Cell cell : geometry.cells)
        {
            Square square = cell.square;
            assertSame(squares[square.getRegion()][square.pozX][square.pozY], square);
            assertSame(square, geometry.squareAt(cell.center.x, cell.center.y));
            assertTrue(geometry.outline.contains(cell.center));
            assertTrue(cell.clearance > 0);
            List<Point2D.Double> points = vertices(cell.polygon);
            List<Point2D.Double> rotated = vertices(cell(geometry, (square.getRegion() + 1) % 3,
                    square.pozX, square.pozY).polygon);
            for (int corner = 0; corner < 4; corner++)
            {
                Point2D.Double point = points.get(corner);
                assertEquals(-0.5 * point.x - SIN_120 * point.y, rotated.get(corner).x, EPSILON);
                assertEquals(SIN_120 * point.x - 0.5 * point.y, rotated.get(corner).y, EPSILON);
            }
        }
        assertTrue(geometry.outline.contains(0, 0));
        assertNotNull(geometry.squareAt(0, 0));
        assertNull(geometry.squareAt(0, -0.82));
    }

    @Test
    public void everyNeighboringPairSharesFourEdgesWithIdenticalVertices()
    {
        RegionalBoardGeometry geometry = new RegionalBoardGeometry(BoardTopology.THREE_PLAYER, createSquares());
        for (int region = 0; region < 3; region++)
        {
            int neighbor = (region + 2) % 3;
            for (int segment = 0; segment < 4; segment++)
            {
                RegionalBoardGeometry.Cell a = cell(geometry, region, 4 + segment, 3);
                RegionalBoardGeometry.Cell b = cell(geometry, neighbor, 3 - segment, 3);
                List<Point2D.Double> av = vertices(a.polygon);
                List<Point2D.Double> bv = vertices(b.polygon);
                assertEquals(av.get(2), bv.get(3));
                assertEquals(av.get(3), bv.get(2));
                assertNotEquals(a.isLight(), b.isLight());
                assertTrue(geometry.outline.contains((av.get(2).x + av.get(3).x) / 2,
                        (av.get(2).y + av.get(3).y) / 2));
            }
        }
    }

    private static Square[][][] createSquares()
    {
        Square[][][] squares = new Square[3][8][4];
        for (int region = 0; region < 3; region++)
        {
            for (int file = 0; file < 8; file++)
            {
                for (int rank = 0; rank < 4; rank++)
                {
                    squares[region][file][rank] = new Square(region, file, rank, null);
                }
            }
        }
        return squares;
    }

    private static List<Point2D.Double> vertices(Shape polygon)
    {
        List<Point2D.Double> result = new ArrayList<>();
        double[] xy = new double[6];
        for (PathIterator path = polygon.getPathIterator(null); !path.isDone(); path.next())
        {
            int kind = path.currentSegment(xy);
            if (kind == PathIterator.SEG_MOVETO || kind == PathIterator.SEG_LINETO)
            {
                result.add(new Point2D.Double(xy[0], xy[1]));
            }
            else
            {
                assertEquals(PathIterator.SEG_CLOSE, kind);
            }
        }
        assertEquals(4, result.size());
        return result;
    }

    private static RegionalBoardGeometry.Cell cell(RegionalBoardGeometry geometry, int region, int file, int rank)
    {
        return geometry.cells.stream().filter(cell -> cell.square.getRegion() == region
                && cell.square.pozX == file && cell.square.pozY == rank).findFirst().get();
    }
}
