package jchess;

import com.google.inject.Inject;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Runs one three-player game without a window. A web layer can call this class and
 * only needs plain numbers and text, never the Swing classes.
 */
public class GameService
{
    /** One board cell as plain data. Piece and owner are null for an empty cell. */
    public static class Cell
    {
        /** Board region, counted from 0. */
        public final int region;
        /** File (column) inside the region, counted from 0. */
        public final int file;
        /** Rank (row) inside the region, counted from 0. */
        public final int rank;
        /** Piece name, or null for an empty cell. */
        public final String piece;
        /** Colour name of the piece's player, or null for an empty cell. */
        public final String owner;

        Cell(int region, int file, int rank, String piece, String owner)
        {
            this.region = region;
            this.file = file;
            this.rank = rank;
            this.piece = piece;
            this.owner = owner;
        }
    }

    /** The whole game state at one moment. Winner is null while the game is running. */
    public static class State
    {
        /** Colour name of the player whose turn it is. */
        public final String turn;
        /** Either "playing" or "finished". */
        public final String status;
        /** Colour name of the winner, or null while the game is running. */
        public final String winner;
        /** All cells of the board. */
        public final List<Cell> cells;

        State(String turn, String status, String winner, List<Cell> cells)
        {
            this.turn = turn;
            this.status = status;
            this.winner = winner;
            this.cells = cells;
        }
    }

    /** One legal move as plain data: the square the piece stands on and the square it may go to. */
    public static class LegalMove
    {
        /** Region of the start square. */
        public final int fromRegion;
        /** File of the start square. */
        public final int fromFile;
        /** Rank of the start square. */
        public final int fromRank;
        /** Region of the target square. */
        public final int toRegion;
        /** File of the target square. */
        public final int toFile;
        /** Rank of the target square. */
        public final int toRank;

        LegalMove(Square from, Square to)
        {
            this.fromRegion = from.getRegion();
            this.fromFile = from.pozX;
            this.fromRank = from.pozY;
            this.toRegion = to.getRegion();
            this.toFile = to.pozX;
            this.toRank = to.pozY;
        }
    }

    private final Game game;

    /**
     * Runs the game the container hands in. This class no longer makes its own Game:
     * jchess.AppModule says which board a game is, and Guice passes it here.
     * @param game the board this service plays on, started by this constructor
     */
    @Inject
    GameService(Game game)
    {
        this.game = game;
        game.newGame();
    }

    /** Test seam: builds its own three-player game with a fixed random starter. */
    GameService(Random random)
    {
        this(newGame(random));
    }

    private static Game newGame(Random random)
    {
        return new Game(BoardTopology.THREE_PLAYER, random);
    }

    /**
     * Plays one move for the player whose turn it is.
     * @param fromRegion region of the start square
     * @param fromFile file of the start square
     * @param fromRank rank of the start square
     * @param toRegion region of the target square
     * @param toFile file of the target square
     * @param toRank rank of the target square
     * @throws IllegalArgumentException with a reason when the move is not allowed
     */
    public synchronized void move(int fromRegion, int fromFile, int fromRank, int toRegion, int toFile, int toRank)
    {
        if (game.getWinner() != null)
        {
            throw new IllegalArgumentException("The game is finished");
        }
        Square from = game.chessboard.getSquareAt(fromRegion, fromFile, fromRank);
        Square to = game.chessboard.getSquareAt(toRegion, toFile, toRank);
        if (from == null || to == null)
        {
            throw new IllegalArgumentException("A square is outside the board");
        }
        if (from.piece == null)
        {
            throw new IllegalArgumentException("There is no piece on the start square");
        }
        if (from.piece.player != game.getActivePlayer())
        {
            throw new IllegalArgumentException("It is not the turn of that piece's player");
        }
        if (!game.playMove(from, to))
        {
            throw new IllegalArgumentException("This piece cannot move there");
        }
    }

    /**
     * Returns a copy of the current state: whose turn, running or finished, and all 96 cells.
     * @return the current state
     */
    public synchronized State state()
    {
        List<Cell> cells = new ArrayList<Cell>();
        BoardTopology topology = BoardTopology.THREE_PLAYER;
        for (int region = 0; region < topology.regionCount; region++)
        {
            for (int file = 0; file < topology.filesPerRegion; file++)
            {
                for (int rank = 0; rank < topology.ranksPerRegion; rank++)
                {
                    Piece piece = game.chessboard.getSquareAt(region, file, rank).piece;
                    cells.add(new Cell(region, file, rank, piece == null ? null : piece.name,
                            piece == null ? null : piece.player.color.name()));
                }
            }
        }
        Player winner = game.getWinner();
        return new State(game.getActivePlayer().color.name(), winner == null ? "playing" : "finished",
                winner == null ? null : winner.color.name(), cells);
    }

    /**
     * Lists every legal move for the player whose turn it is, and changes nothing.
     *
     * The list is read from the pieces themselves: a piece can reach the squares its own
     * movement rules allow that also leave its king safe, which is the same test the move
     * endpoint applies before it accepts a move. Nothing is played, so the turn, the status,
     * the winner and all 96 cells stay exactly as they were however often this is called.
     *
     * @return every legal move as plain numbers, empty when the game is over
     */
    public synchronized List<LegalMove> legalMoves()
    {
        List<LegalMove> moves = new ArrayList<LegalMove>();
        if (game.getWinner() != null || game.blockedChessboard)
        {
            return moves;
        }
        Player active = game.getActivePlayer();
        BoardTopology topology = BoardTopology.THREE_PLAYER;
        for (int region = 0; region < topology.regionCount; region++)
        {
            for (int file = 0; file < topology.filesPerRegion; file++)
            {
                for (int rank = 0; rank < topology.ranksPerRegion; rank++)
                {
                    Square from = game.chessboard.getSquareAt(region, file, rank);
                    if (from == null || from.piece == null || from.piece.player != active)
                    {
                        continue;
                    }
                    for (Square to : from.piece.allMoves())
                    {
                        moves.add(new LegalMove(from, to));
                    }
                }
            }
        }
        return moves;
    }
}
