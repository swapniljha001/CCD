package jchess;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Defines region coordinates and movement across seams independently of pieces and drawing. */
final class BoardTopology
{
    static final BoardTopology CLASSIC = new BoardTopology(1, 8, 8);
    static final BoardTopology THREE_PLAYER = new BoardTopology(3, 8, 4);

    final int regionCount;
    final int filesPerRegion;
    final int ranksPerRegion;

    private BoardTopology(int regionCount, int filesPerRegion, int ranksPerRegion)
    {
        this.regionCount = regionCount;
        this.filesPerRegion = filesPerRegion;
        this.ranksPerRegion = ranksPerRegion;
    }

    boolean contains(int region, int file, int rank)
    {
        return region >= 0 && region < regionCount
                && file >= 0 && file < filesPerRegion
                && rank >= 0 && rank < ranksPerRegion;
    }

    List<Step> step(int region, int file, int rank, int fileDelta, int rankDelta, boolean crossSeams)
    {
        int nextFile = file + fileDelta;
        int nextRank = rank + rankDelta;
        if (contains(region, nextFile, nextRank))
        {
            return Collections.singletonList(new Step(region, nextFile, nextRank, fileDelta, rankDelta));
        }
        if (!crossSeams || this != THREE_PLAYER || nextRank != ranksPerRegion || nextFile < 0 || nextFile >= filesPerRegion)
        {
            return Collections.emptyList();
        }

        int half = filesPerRegion / 2;
        int direction = file < half ? 1 : -1;
        int pairedFile = filesPerRegion - 1 - nextFile;
        Step across = new Step((region + direction + regionCount) % regionCount,
                pairedFile, ranksPerRegion - 1, -fileDelta, -rankDelta);
        if ((file < half) == (nextFile < half))
        {
            return Collections.singletonList(across);
        }
        // A diagonal through the center continues into the like-colored cell in either neighboring region.
        Step branch = new Step((region - direction + regionCount) % regionCount,
                pairedFile, ranksPerRegion - 1, -fileDelta, -rankDelta);
        return Arrays.asList(across, branch);
    }

    static final class Step
    {
        final int region;
        final int file;
        final int rank;
        final int fileDelta;
        final int rankDelta;

        Step(int region, int file, int rank, int fileDelta, int rankDelta)
        {
            this.region = region;
            this.file = file;
            this.rank = rank;
            this.fileDelta = fileDelta;
            this.rankDelta = rankDelta;
        }
    }
}
