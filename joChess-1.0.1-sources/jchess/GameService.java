package jchess;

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
        public final int region;
        public final int file;
        public final int rank;
        public final String piece;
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
        public final String turn;
        public final String status;
        public final String winner;
        public final List<Cell> cells;

        State(String turn, String status, String winner, List<Cell> cells)
        {
            this.turn = turn;
            this.status = status;
            this.winner = winner;
            this.cells = cells;
        }
    }

    private final Game game;

    public GameService()
    {
        this(new Random());
    }

    GameService(Random random)
    {
        game = new Game(BoardTopology.THREE_PLAYER, random);
        game.newGame();
    }

    /**
     * Plays one move for the player whose turn it is.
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

    /** Returns a copy of the current state: whose turn, running or finished, and all 96 cells. */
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
}
