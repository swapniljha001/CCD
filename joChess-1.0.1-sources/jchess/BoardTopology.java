package jchess;

/** Defines the regions and their local coordinates independently of pieces and drawing. */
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
}
