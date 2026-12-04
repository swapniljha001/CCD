package jchess;

import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Fixed, top-down board geometry in units of the decorative surround's radius. */
final class RegionalBoardGeometry
{
    private static final double SIN_120 = Math.sqrt(3) / 2;
    private static final double SEAM_LENGTH = 0.54;
    private static final double BACK_EDGE = 0.74;
    private static final double BACK_HALF_WIDTH = 0.59;

    final List<Cell> cells;
    final Shape outline;

    RegionalBoardGeometry(BoardTopology topology, Square[][][] squares)
    {
        int files = topology.filesPerRegion;
        int ranks = topology.ranksPerRegion;
        int half = files / 2;
        Point2D.Double[][] seams = createSeams(topology.regionCount, half);
        List<Cell> polygons = new ArrayList<>();
        Area silhouette = new Area();
        for (int region = 0; region < topology.regionCount; region++)
        {
            Point2D.Double[] left = seams[(region + 1) % topology.regionCount];
            Point2D.Double[] right = seams[region];
            Point2D.Double[][] grid = new Point2D.Double[ranks + 1][files + 1];
            for (int file = 0; file <= files; file++)
            {
                double backX = BACK_HALF_WIDTH * (2.0 * file / files - 1);
                Point2D.Double back = rotate(region, backX, BACK_EDGE);
                Point2D.Double front = file < half ? left[half - file] : right[file - half];
                grid[ranks][file] = front;
                for (int rank = 0; rank < ranks; rank++)
                {
                    grid[rank][file] = interpolate(back, front, (double) rank / ranks);
                }
            }
            for (int rank = 0; rank < ranks; rank++)
            {
                for (int file = 0; file < files; file++)
                {
                    polygons.add(new Cell(squares[region][file][rank], grid[rank][file], grid[rank][file + 1],
                            grid[rank + 1][file + 1], grid[rank + 1][file]));
                }
            }
            silhouette.add(new Area(polygon(grid[0][0], grid[0][files], right[half], right[0], left[half])));
        }
        cells = Collections.unmodifiableList(polygons);
        outline = silhouette;
    }

    private static Point2D.Double[][] createSeams(int regions, int half)
    {
        Point2D.Double[][] seams = new Point2D.Double[regions][half + 1];
        Point2D.Double center = new Point2D.Double();
        for (int region = 0; region < regions; region++)
        {
            Point2D.Double tip = rotate(region, SIN_120 * SEAM_LENGTH, SEAM_LENGTH / 2);
            seams[region][0] = center;
            for (int step = 1; step <= half; step++)
            {
                seams[region][step] = interpolate(center, tip, (double) step / half);
            }
        }
        return seams;
    }

    private static Point2D.Double interpolate(Point2D.Double a, Point2D.Double b, double fraction)
    {
        return new Point2D.Double(a.x + (b.x - a.x) * fraction, a.y + (b.y - a.y) * fraction);
    }

    private static Point2D.Double rotate(int region, double x, double y)
    {
        // Region zero faces down. Increasing IDs rotate clockwise in screen coordinates.
        double sine = region == 1 ? SIN_120 : -SIN_120;
        return region == 0 ? new Point2D.Double(x, y)
                : new Point2D.Double(-0.5 * x - sine * y, sine * x - 0.5 * y);
    }

    private static Path2D.Double polygon(Point2D.Double... points)
    {
        Path2D.Double path = new Path2D.Double();
        path.moveTo(points[0].x, points[0].y);
        for (int i = 1; i < points.length; i++)
        {
            path.lineTo(points[i].x, points[i].y);
        }
        path.closePath();
        return path;
    }

    Point2D.Double labelPosition(int region)
    {
        return rotate(region, 0, 0.865);
    }

    Square squareAt(double x, double y)
    {
        for (Cell cell : cells)
        {
            if (cell.polygon.contains(x, y))
            {
                return cell.square;
            }
        }
        return null;
    }

    static final class Cell
    {
        final Square square;
        final Shape polygon;
        final Point2D.Double center;
        final double clearance;

        Cell(Square square, Point2D.Double... corners)
        {
            this.square = square;
            polygon = polygon(corners);
            center = new Point2D.Double();
            for (Point2D.Double point : corners)
            {
                center.x += point.x / corners.length;
                center.y += point.y / corners.length;
            }
            double nearest = Double.POSITIVE_INFINITY;
            for (int i = 0; i < corners.length; i++)
            {
                Point2D.Double a = corners[i];
                Point2D.Double b = corners[(i + 1) % corners.length];
                double dx = b.x - a.x;
                double dy = b.y - a.y;
                double distance = Math.abs(dx * (center.y - a.y) - dy * (center.x - a.x)) / Math.hypot(dx, dy);
                nearest = Math.min(nearest, distance);
            }
            clearance = nearest;
        }

        boolean isLight()
        {
            return (square.pozX + square.pozY) % 2 == 0;
        }
    }
}
