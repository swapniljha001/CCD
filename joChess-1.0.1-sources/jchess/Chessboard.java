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

import java.awt.*;
import java.awt.Graphics;
import java.awt.event.ComponentEvent;
import java.awt.event.ComponentListener;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.swing.JPanel;
import jchess.Moves.castling;

/** Class to represent chessboard. Chessboard is made from squares.
 * It is setting the squers of chessboard and sets the pieces(pawns)
 * witch the owner is current player on it.
 */
public class Chessboard extends JPanel
{

    private static final Color SURROUND = new Color(232, 218, 183);
    private static final Color DARK_CELL = new Color(24, 73, 54);
    private static final Color LIGHT_CELL = new Color(249, 238, 210);
    private static final Color SELECTED_CELL = new Color(99, 174, 231, 160);
    private static final Color LEGAL_CELL = new Color(237, 199, 87, 155);
    private static final Color CHECKED_CELL = new Color(224, 110, 97, 185);
    private static final Color[] PIECE_BASES = {new Color(88, 141, 197), new Color(209, 137, 122), new Color(98, 167, 127)};
    private static final Shape OUTER_RIM = new Ellipse2D.Double(-1, -1, 2, 2);
    private static final Shape INNER_RIM = new Ellipse2D.Double(-0.976, -0.976, 1.952, 1.952);
    public static final int top = 0;
    public static final int bottom = 7;
    public final Square[][] squares; // region zero for existing board callers
    private final BoardTopology topology;
    private final Square[][][] regionalSquares;
    private final RegionalBoardGeometry regionalGeometry;
    private static final Image orgImage = GUI.loadImage("chessboard.png");//image of chessboard
    private static Image image = Chessboard.orgImage;//image of chessboard
    private static final Image org_sel_square = GUI.loadImage("sel_square.png");//image of highlited square
    private static Image sel_square = org_sel_square;//image of highlited square
    private static final Image org_able_square = GUI.loadImage("able_square.png");//image of square where piece can go
    private static Image able_square = org_able_square;//image of square where piece can go
    public Square activeSquare;
    private Image upDownLabel = null;
    private Image LeftRightLabel = null;
    private Point topLeft = new Point(0, 0);
    private int active_x_square;
    private int active_y_square;
    private float square_height;//height of square
    //public Graphics graph;
    public static final int img_x = 5;//image x position (used in JChessView class!)
    public static final int img_y = img_x;//image y position (used in JChessView class!)
    public static final int img_widht = 480;//image width
    public static final int img_height = img_widht;//image height
    private ArrayList moves;
    private Settings settings;
    private final Map<Player.colors, King> kings = new EnumMap<Player.colors, King>(Player.colors.class);
    private Pawn twoSquareMovedPawn;
    private boolean legacyRegionalReplay;
    private Moves moves_history;
    private BoardSetup boardSetup;
    private BoardSetup initialRegionalSetup;

    /** Chessboard class constructor
     * @param settings reference to Settings class object for this chessboard
     * @param moves_history reference to Moves class object for this chessboard
     */
    public Chessboard(Settings settings, Moves moves_history)
    {
        this(settings, moves_history, BoardTopology.CLASSIC);
    }

    Chessboard(Settings settings, Moves moves_history, BoardTopology topology)
    {
        this.settings = settings;
        this.topology = topology;
        this.activeSquare = null;
        this.square_height = img_height / 8;//we need to devide to know height of field
        this.regionalSquares = new Square[topology.regionCount][topology.filesPerRegion][topology.ranksPerRegion];
        this.squares = regionalSquares[0];
        this.active_x_square = 0;
        this.active_y_square = 0;
        for (int region = 0; region < topology.regionCount; region++)
        {
            for (int file = 0; file < topology.filesPerRegion; file++)
            {
                for (int rank = 0; rank < topology.ranksPerRegion; rank++)
                {
                    regionalSquares[region][file][rank] = new Square(region, file, rank, null);
                }
            }
        }
        regionalGeometry = isThreePlayer() ? new RegionalBoardGeometry(topology, regionalSquares) : null;
        this.moves_history = moves_history;
        this.setDoubleBuffered(true);
        this.drawLabels((int) this.square_height);
    }/*--endOf-Chessboard--*/


    /** Method setPieces on begin of new game or loaded game
     * @param places string with pieces to set on chessboard
     * @param plWhite reference to white player
     * @param plBlack reference to black player
     */
    public void setPieces(String places, Player plWhite, Player plBlack)
    {

        if (places.equals("")) //if newGame
        {
            if (this.settings.isUpsideDown())
            {
                this.setPieces4NewGame(true, plWhite, plBlack);
            }
            else
            {
                this.setPieces4NewGame(false, plWhite, plBlack);
            }

        }
        else //if loadedGame
        {
            return;
        }
    }/*--endOf-setPieces--*/


    /**
     *
     */
    private void setPieces4NewGame(boolean upsideDown, Player plWhite, Player plBlack)
    {
        Player top = plBlack; //the player whose pieces start on rows 0 and 1
        Player bottom = plWhite;
        if (upsideDown) //if white on Top
        {
            top = plWhite;
            bottom = plBlack;
        }
        top.goDown = true;
        bottom.goDown = false;

        BoardSetup setup = boardSetup == null ? BoardSetup.standard(upsideDown) : boardSetup;
        placePieces(setup, Arrays.asList(top, bottom));
    }

    void setPiecesForThreePlayers(List<Player> players)
    {
        for (int region = 0; region < players.size(); region++)
        {
            Player player = players.get(region);
            player.goDown = true;
            player.homeRegion = region;
        }
        BoardSetup setup = boardSetup == null ? BoardSetup.threePlayer() : boardSetup;
        initialRegionalSetup = BoardSetup.empty(BoardTopology.THREE_PLAYER);
        for (BoardSetup.Placement p : setup.getPlacements())
        {
            initialRegionalSetup.place(p.type, p.region, p.x, p.y, p.side);
        }
        placePieces(initialRegionalSetup, players);
    }

    BoardSetup getInitialRegionalSetup()
    {
        return initialRegionalSetup;
    }

    private void placePieces(BoardSetup setup, List<Player> players)
    {
        kings.clear();
        for (Square[][] region : regionalSquares)
        {
            for (Square[] file : region)
            {
                for (Square square : file)
                {
                    if (square.piece != null)
                    {
                        square.piece.square = null;
                        square.piece = null;
                    }
                }
            }
        }
        twoSquareMovedPawn = null;
        unselect();

        for (BoardSetup.Placement p : setup.getPlacements())
        {
            Player owner = players.get(p.side.ordinal());
            Piece piece = this.createPiece(p.type, owner);
            getSquareAt(p.region, p.x, p.y).setPiece(piece);
            if (piece instanceof King)
            {
                kings.put(owner.color, (King) piece);
            }
        }
    }

    /** Lets a test use a small setup instead of the normal one (null = normal setup)
     * @param setup the setup to use for the next new game
     */
    public void setBoardSetup(BoardSetup setup)
    {
        this.boardSetup = setup;
    }

    /** Builds one piece of the given type for a player
     * @param type the kind of piece
     * @param owner the player who owns it
     * @return the new piece
     */
    private Piece createPiece(BoardSetup.Type type, Player owner)
    {
        switch (type)
        {
            case ROOK:
                return new Rook(this, owner);
            case KNIGHT:
                return new Knight(this, owner);
            case BISHOP:
                return new Bishop(this, owner);
            case QUEEN:
                return new Queen(this, owner);
            case KING:
                return new King(this, owner);
            default:
                return new Pawn(this, owner);
        }
    }

    /** method to get reference to square from given x and y integeres
     * @param x x position on chessboard
     * @param y y position on chessboard
     * @return reference to searched square
     */
    public Square getSquare(int x, int y)
    {
        if (isThreePlayer())
        {
            double radius = regionalRadius();
            return radius <= 0 ? null : regionalGeometry.squareAt(
                    (x - getWidth() / 2.0) / radius, (y - getHeight() / 2.0) / radius);
        }
        Point origin = getTopLeftPoint();
        if (x < origin.x || y < origin.y || square_height <= 0)
        {
            return null;
        }
        return getSquareAt((int) ((x - origin.x) / square_height), (int) ((y - origin.y) / square_height));
    }

    private double regionalRadius()
    {
        return Math.min(getWidth(), getHeight()) / 2.0 - 10;
    }

    /** Returns the square in region zero, or null outside that region. */
    public Square getSquareAt(int x, int y)
    {
        return getSquareAt(0, x, y);
    }

    /** Returns the live square at the region's local file and rank, or null for invalid coordinates. */
    public Square getSquareAt(int region, int file, int rank)
    {
        if (!topology.contains(region, file, rank))
        {
            return null;
        }
        return regionalSquares[region][file][rank];
    }

    Square offset(Square origin, int fileDelta, int rankDelta)
    {
        return getSquareAt(origin.getRegion(), origin.pozX + fileDelta, origin.pozY + rankDelta);
    }

    List<BoardTopology.Step> steps(Square from, int fileDelta, int rankDelta)
    {
        return topology.step(from.getRegion(), from.pozX, from.pozY, fileDelta, rankDelta, usesRegionalMovement());
    }

    Square squareAt(BoardTopology.Step step)
    {
        return getSquareAt(step.region, step.file, step.rank);
    }

    boolean usesRegionalMovement()
    {
        return isThreePlayer() && !legacyRegionalReplay;
    }

    void setLegacyRegionalReplay(boolean legacyRegionalReplay)
    {
        this.legacyRegionalReplay = legacyRegionalReplay;
    }

    boolean isThreePlayer()
    {
        return topology == BoardTopology.THREE_PLAYER;
    }

    /** Returns whether an in-bounds square is unoccupied. */
    public boolean isEmpty(int x, int y)
    {
        Square square = getSquareAt(x, y);
        return square != null && square.piece == null;
    }

    /** Returns whether the square is empty or holds an opposing piece other than a king. */
    public boolean canOccupy(int x, int y, Player player)
    {
        if (player == null)
        {
            throw new IllegalArgumentException("Player is required");
        }
        return canOccupy(getSquareAt(x, y), player);
    }

    private boolean canOccupy(Square square, Player player)
    {
        if (square == null)
        {
            return false;
        }
        Piece piece = square.piece;
        return piece == null || (piece.player != player && !(piece instanceof King));
    }

    /** Returns whether an in-bounds square holds a piece owned by a different player. */
    public boolean hasOpposingPiece(int x, int y, Player player)
    {
        if (player == null)
        {
            throw new IllegalArgumentException("Player is required");
        }
        Square square = getSquareAt(x, y);
        return square != null && square.piece != null && square.piece.player != player;
    }

    Square enPassantCapture(Square from, Square to)
    {
        if (twoSquareMovedPawn == null || twoSquareMovedPawn.square == null || from.piece == null
                || !(from.piece instanceof Pawn) || to.piece != null
                || twoSquareMovedPawn.player == from.piece.player)
        {
            return null;
        }
        if (isThreePlayer() && (from.getRegion() != to.getRegion()
                || from.getRegion() != twoSquareMovedPawn.square.getRegion()))
        {
            return null;
        }
        int fileDelta = to.pozX - from.pozX;
        int direction = isThreePlayer()
                ? ((Pawn) from.piece).forwardDirection() : from.piece.player.pawnDirection();
        if (Math.abs(fileDelta) != 1 || offset(from, fileDelta, direction) != to)
        {
            return null;
        }
        Square beside = offset(from, fileDelta, 0);
        return beside == twoSquareMovedPawn.square && beside.piece == twoSquareMovedPawn
                && (!isThreePlayer() || beside.getRegion() == from.getRegion()) ? beside : null;
    }

    private boolean isCastlingMove(Square from, Square to)
    {
        return from.piece instanceof King && from.getRegion() == to.getRegion()
                && from.pozY == to.pozY && Math.abs(from.pozX - to.pozX) == 2;
    }

    private Square castlingRookSquare(Square kingFrom, int direction)
    {
        int file = direction > 0 ? topology.filesPerRegion - 1 : 0;
        return getSquareAt(kingFrom.getRegion(), file, kingFrom.pozY);
    }

    boolean canCastle(Square from, Square to)
    {
        if (!isBoardSquare(from) || !isBoardSquare(to) || !isCastlingMove(from, to))
        {
            return false;
        }
        King king = (King) from.piece;
        int homeFile = !isThreePlayer() && settings.isUpsideDown() ? 3 : 4;
        int homeRank = king.player.goDown ? 0 : topology.ranksPerRegion - 1;
        if (king.wasMotion || from.getRegion() != king.player.homeRegion
                || from.pozX != homeFile || from.pozY != homeRank || king.isChecked())
        {
            return false;
        }

        int direction = Integer.signum(to.pozX - from.pozX);
        Square rookFrom = castlingRookSquare(from, direction);
        if (!(rookFrom.piece instanceof Rook) || rookFrom.piece.player != king.player
                || ((Rook) rookFrom.piece).wasMotion)
        {
            return false;
        }
        for (Square path = offset(from, direction, 0); path != rookFrom; path = offset(path, direction, 0))
        {
            if (path.piece != null)
            {
                return false;
            }
        }
        Square through = offset(from, direction, 0);
        return isKingSafeAfterMove(from, through)
                && isKingSafeAfterMove(from, to, rookFrom, through);
    }

    /**
     * Tests the moving piece's king after a temporary move.
     * The caller supplies the move geometry. Invalid squares, sources and destinations return false.
     */
    public boolean isKingSafeAfterMove(Square from, Square to)
    {
        if (!isBoardSquare(from) || !isBoardSquare(to) || from == to
                || from.piece == null || !canOccupy(to, from.piece.player)
                || (isThreePlayer() && !hasKing(from.piece.player)))
        {
            return false;
        }
        return isKingSafeAfterMove(from, to, enPassantCapture(from, to), null);
    }

    /** The extra piece is removed for en passant or relocated for castling. */
    private boolean isKingSafeAfterMove(Square from, Square to, Square extraFrom, Square extraTo)
    {
        Piece movingPiece = from.piece;
        King king = getPlacedKing(movingPiece.player.color);
        Piece destinationPiece = to.piece;
        Piece extraPiece = extraFrom == null ? null : extraFrom.piece;
        try
        {
            to.setPiece(movingPiece);
            from.piece = null;
            if (extraFrom != null)
            {
                extraFrom.piece = null;
                extraPiece.square = null;
                if (extraTo != null)
                {
                    extraTo.setPiece(extraPiece);
                }
            }
            return !king.isChecked();
        }
        finally
        {
            if (extraTo != null)
            {
                extraTo.piece = null;
            }
            if (extraFrom != null)
            {
                extraFrom.setPiece(extraPiece);
            }
            from.setPiece(movingPiece);
            to.piece = destinationPiece;
        }
    }

    /** Returns whether the placed king of the requested colour is in check. */
    public boolean isKingInCheck(Player.colors color)
    {
        return getPlacedKing(color).isChecked();
    }

    /** Returns 0 for a side with a legal move, 1 for checkmate, or 2 for stalemate. */
    public int getKingStatus(Player.colors color)
    {
        return getPlacedKing(color).isCheckmatedOrStalemated();
    }

    boolean isBoardSquare(Square square)
    {
        return square != null && getSquareAt(square.getRegion(), square.pozX, square.pozY) == square;
    }

    private boolean isKingPlaced(King king)
    {
        return king != null && isBoardSquare(king.square) && king.square.piece == king;
    }

    private King getPlacedKing(Player.colors color)
    {
        if (color == null)
        {
            throw new IllegalArgumentException("King colour is required");
        }
        King king = kings.get(color);
        if (!isKingPlaced(king))
        {
            throw new IllegalStateException("The " + color + " king must be on the board");
        }
        return king;
    }

    boolean hasKing(Player player)
    {
        King king = kings.get(player.color);
        return isKingPlaced(king) && king.player == player;
    }

    int activePlayerCount()
    {
        return kings.size();
    }

    void recordStalemate(Player player)
    {
        Move action = Move.stalemate(getPlacedKing(player.color).square, legacyRegionalReplay);
        applyMove(action, liveSquare(action.getFrom()), null);
        moves_history.clearMoveForwardStack();
        moves_history.addMove(action, true);
        unselect();
    }

    void removeKing(Player player)
    {
        King king = getPlacedKing(player.color);
        king.square.piece = null;
        king.square = null;
        kings.remove(player.color);
    }

    boolean isAttacked(Square target, Player defender)
    {
        for (Square[][] region : regionalSquares)
        {
            for (Square[] file : region)
            {
                for (Square square : file)
                {
                    Piece piece = square.piece;
                    if (piece != null && piece.player != defender && hasKing(piece.player)
                            && piece.attackSquares().contains(target))
                    {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    boolean hasLegalMove(Player player)
    {
        for (Square[][] region : regionalSquares)
        {
            for (Square[] file : region)
            {
                for (Square square : file)
                {
                    Piece piece = square.piece;
                    if (piece != null && piece.player == player && !piece.allMoves().isEmpty())
                    {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    boolean checksAnOpponent(Player mover)
    {
        for (King king : kings.values())
        {
            if (king.player != mover && king.isChecked())
            {
                return true;
            }
        }
        return false;
    }

    /** Method selecting piece in chessboard
     * @param  sq square to select (when clicked))
     */
    public void select(Square sq)
    {
        this.activeSquare = sq;
        this.active_x_square = sq.pozX + 1;
        this.active_y_square = sq.pozY + 1;

        //this.draw();//redraw
        System.out.println("active_x: " + this.active_x_square + " active_y: " + this.active_y_square);//4tests
        repaint();

    }/*--endOf-select--*/


    /** Method set variables active_x_square & active_y_square
     * to 0 values.
     */
    public void unselect()
    {
        this.active_x_square = 0;
        this.active_y_square = 0;
        this.activeSquare = null;
        //this.draw();//redraw
        repaint();
    }/*--endOf-unselect--*/

    public int get_widht()
    {
        return this.get_widht(false);
    }

    public int get_height()
    {
        return this.get_height(false);
    }


    public int get_widht(boolean includeLables)
    {
        return this.getHeight();
    }/*--endOf-get_widht--*/


    int get_height(boolean includeLabels)
    {
        if (this.settings.isRenderLabels())
        {
            return Chessboard.image.getHeight(null) + upDownLabel.getHeight(null);
        }
        return Chessboard.image.getHeight(null);
    }/*--endOf-get_height--*/


    int get_square_height()
    {
        int result = (int) this.square_height;
        return result;
    }

    public void move(Square begin, Square end)
    {
        move(begin, end, true);
    }

    /** Method to move piece over chessboard
     * @param xFrom from which x move piece
     * @param yFrom from which y move piece
     * @param xTo to which x move piece
     * @param yTo to which y move piece
     */
    public void move(int xFrom, int yFrom, int xTo, int yTo)
    {
        Square fromSQ = null;
        Square toSQ = null;
        try
        {
            fromSQ = this.squares[xFrom][yFrom];
            toSQ = this.squares[xTo][yTo];
        }
        catch (java.lang.IndexOutOfBoundsException exc)
        {
            System.out.println("error moving piece: " + exc);
            return;
        }
        this.move(this.squares[xFrom][yFrom], this.squares[xTo][yTo], true);
    }

    public void move(Square begin, Square end, boolean refresh)
    {
        this.move(begin, end, refresh, true);
    }

    /** Method move piece from square to square
     * @param begin square from which move piece
     * @param end square where we want to move piece         *
     * @param refresh chessboard, default: true
     * */
    public void move(Square begin, Square end, boolean refresh, boolean clearForwardHistory)
    {
        move(begin, end, refresh, clearForwardHistory, choices -> JChessApp.jcv.showPawnPromotionBox(
                begin.piece.player.color == Player.colors.black ? "B" : "W"));
    }

    void move(Square begin, Square end, boolean refresh, boolean clearForwardHistory, PromotionChooser chooser)
    {
        if (!isBoardSquare(begin) || !isBoardSquare(end) || begin.piece == null
                || !canOccupy(end, begin.piece.player)
                || (isThreePlayer() && !hasKing(begin.piece.player)))
        {
            throw new IllegalArgumentException("Invalid move squares");
        }
        castling castle = castling.none;
        if (isCastlingMove(begin, end))
        {
            if (!canCastle(begin, end))
            {
                throw new IllegalArgumentException("Invalid castling move");
            }
            castle = end.pozX > begin.pozX ? castling.shortCastling : castling.longCastling;
        }

        Piece promoted = null;
        if (clearForwardHistory && begin.piece instanceof Pawn && isPromotionDestination(end, begin.piece.player))
        {
            String choice = PromotionPolicy.requireValidChoice(chooser.choose(PromotionPolicy.allowedChoices()));
            promoted = createPiece(BoardSetup.Type.valueOf(choice.toUpperCase(Locale.ROOT)), begin.piece.player);
            if (promoted instanceof Rook)
            {
                ((Rook) promoted).wasMotion = true;
            }
        }

        Move move = new Move(begin, end, castle, enPassantCapture(begin, end), promoted, legacyRegionalReplay);
        applyMove(move, begin, end);
        if (clearForwardHistory)
        {
            moves_history.clearMoveForwardStack();
        }
        moves_history.addMove(move, clearForwardHistory);
        if (refresh)
        {
            unselect();
        }
    }

    private boolean isPromotionDestination(Square destination, Player player)
    {
        // A regional boundary is not a promotion edge until the seam and heading rules specify it.
        return !isThreePlayer() && destination.pozY == (player.goDown ? topology.ranksPerRegion - 1 : 0);
    }

    private void applyMove(Move move, Square from, Square to)
    {
        Piece moved = move.getMovedPiece();
        if (move.isStalemate())
        {
            removeKing(moved.player);
            twoSquareMovedPawn = null;
            return;
        }
        Piece taken = move.getTakenPiece();
        if (taken != null)
        {
            taken.square = null;
        }
        if (move.wasEnPassant())
        {
            move.getEnPassantCapture().piece = null;
        }
        from.piece = null;
        Piece promoted = move.getPromotedPiece();
        if (promoted != null)
        {
            moved.square = null;
        }
        to.setPiece(promoted == null ? moved : promoted);
        setMovedFlag(moved, true);

        if (move.getCastlingMove() != castling.none)
        {
            int direction = Integer.signum(to.pozX - from.pozX);
            Square rookFrom = castlingRookSquare(from, direction);
            Square rookTo = offset(from, direction, 0);
            rookTo.setPiece(rookFrom.piece);
            rookFrom.piece = null;
            setMovedFlag(rookTo.piece, true);
        }
        twoSquareMovedPawn = move.wasPawnTwoFieldsMove() ? (Pawn) moved : null;
    }

    private void setMovedFlag(Piece piece, boolean hasMoved)
    {
        if (piece instanceof King)
        {
            ((King) piece).wasMotion = hasMoved;
        }
        else if (piece instanceof Rook)
        {
            ((Rook) piece).wasMotion = hasMoved;
        }
    }

    private Square liveSquare(Square coordinates)
    {
        return getSquareAt(coordinates.getRegion(), coordinates.pozX, coordinates.pozY);
    }

    public boolean redo()
    {
        return redo(true);
    }

    public boolean redo(boolean refresh)
    {
        Move next = moves_history.redo();
        if (next == null)
        {
            return false;
        }
        applyMove(next, liveSquare(next.getFrom()), next.isStalemate() ? null : liveSquare(next.getTo()));
        moves_history.addMove(next, false);
        if (refresh)
        {
            unselect();
        }
        return true;
    }

    public boolean undo()
    {
        return undo(true);
    }

    public synchronized boolean undo(boolean refresh)
    {
        Move last = moves_history.undo();
        if (last == null)
        {
            return false;
        }
        Square from = liveSquare(last.getFrom());
        Piece moved = last.getMovedPiece();
        if (last.isStalemate())
        {
            from.setPiece(moved);
            kings.put(moved.player.color, (King) moved);
        }
        else
        {
            undoMove(last, from, liveSquare(last.getTo()));
        }
        Move previous = moves_history.getLastMoveFromHistory();
        twoSquareMovedPawn = previous != null && previous.wasPawnTwoFieldsMove()
                ? (Pawn) previous.getMovedPiece() : null;
        if (refresh)
        {
            unselect();
        }
        return true;
    }

    private void undoMove(Move last, Square from, Square to)
    {
        Piece moved = last.getMovedPiece();
        from.setPiece(moved);
        setMovedFlag(moved, last.pieceHadMoved);
        to.piece = null;

        if (last.getCastlingMove() != castling.none)
        {
            int direction = Integer.signum(to.pozX - from.pozX);
            Square rookFrom = castlingRookSquare(from, direction);
            Square rookTo = offset(from, direction, 0);
            rookFrom.setPiece(rookTo.piece);
            rookTo.piece = null;
            setMovedFlag(rookFrom.piece, false);
        }
        if (last.getPromotedPiece() != null)
        {
            last.getPromotedPiece().square = null;
        }
        if (last.getTakenPiece() != null)
        {
            Square captureSquare = last.wasEnPassant() ? last.getEnPassantCapture() : to;
            captureSquare.setPiece(last.getTakenPiece());
        }
    }

    /**
     * Method to draw Chessboard and their elements (pieces etc.)
     * @deprecated
     */
    void draw()
    {
        this.getGraphics().drawImage(image, this.getTopLeftPoint().x, this.getTopLeftPoint().y, null);//draw an Image of chessboard
        this.drawLabels();
        this.repaint();
    }/*--endOf-draw--*/


    /**
     * Annotations to superclass Game updateing and painting the crossboard
     */
    @Override
    public void update(Graphics g)
    {
        repaint();
    }

    public Point getTopLeftPoint()
    {
        if (this.settings.isRenderLabels())
        {
            int margin = upDownLabel == null ? 0 : upDownLabel.getHeight(null);
            return new Point(topLeft.x + margin, topLeft.y + margin);
        }
        return this.topLeft;
    }

    @Override
    public void paintComponent(Graphics g)
    {
        super.paintComponent(g);
        if (isThreePlayer())
        {
            Graphics2D regionalGraphics = (Graphics2D) g.create();
            paintRegions(regionalGraphics);
            regionalGraphics.dispose();
            return;
        }
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Point topLeftPoint = this.getTopLeftPoint();
        if (this.settings.isRenderLabels())
        {
            if(topLeftPoint.x <= 0 && topLeftPoint.y <= 0) //if renderLabels and (0,0), than draw it! (for first run)
            {
                this.drawLabels();
            }
            g2d.drawImage(this.upDownLabel, 0, 0, null);
            g2d.drawImage(this.upDownLabel, 0, Chessboard.image.getHeight(null) + topLeftPoint.y, null);
            g2d.drawImage(this.LeftRightLabel, 0, 0, null);
            g2d.drawImage(this.LeftRightLabel, Chessboard.image.getHeight(null) + topLeftPoint.x, 0, null);
        }
        g2d.drawImage(image, topLeftPoint.x, topLeftPoint.y, null);//draw an Image of chessboard
        for (int i = 0; i < 8; i++) //drawPiecesOnSquares
        {
            for (int y = 0; y < 8; y++)
            {
                if (this.squares[i][y].piece != null)
                {
                    this.squares[i][y].piece.draw(g);//draw image of Piece
                }
            }
        }//--endOf--drawPiecesOnSquares
        if ((this.active_x_square != 0) && (this.active_y_square != 0)) //if some square is active
        {
            g2d.drawImage(sel_square,
                    ((this.active_x_square - 1) * (int) square_height) + topLeftPoint.x,
                    ((this.active_y_square - 1) * (int) square_height) + topLeftPoint.y, null);//draw image of selected square
            Square tmpSquare = this.squares[(int) (this.active_x_square - 1)][(int) (this.active_y_square - 1)];
            if (tmpSquare.piece != null)
            {
                this.moves = this.squares[(int) (this.active_x_square - 1)][(int) (this.active_y_square - 1)].piece.allMoves();
            }

            for (Iterator it = moves.iterator(); moves != null && it.hasNext();)
            {
                Square sq = (Square) it.next();
                g2d.drawImage(able_square,
                        (sq.pozX * (int) square_height) + topLeftPoint.x,
                        (sq.pozY * (int) square_height) + topLeftPoint.y, null);
            }
        }
    }/*--endOf-paint--*/


    private void paintRegions(Graphics2D g)
    {
        double radius = regionalRadius();
        if (radius <= 0)
        {
            return;
        }
        double centerX = getWidth() / 2.0;
        double centerY = getHeight() / 2.0;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        Graphics2D board = (Graphics2D) g.create();
        try
        {
            board.translate(centerX, centerY);
            board.scale(radius, radius);
            paintRegionalPolygons(board);
        }
        finally
        {
            board.dispose();
        }

        for (RegionalBoardGeometry.Cell cell : regionalGeometry.cells)
        {
            if (cell.square.piece != null)
            {
                int size = Math.max(1, (int) Math.round(cell.clearance * 1.8 * radius));
                int x = (int) Math.round(centerX + cell.center.x * radius - size / 2.0);
                int y = (int) Math.round(centerY + cell.center.y * radius - size / 2.0);
                g.drawImage(cell.square.piece.orgImage, x, y, size, size, this);
            }
        }
        paintRegionalNames(g, centerX, centerY, radius);
    }

    private void paintRegionalPolygons(Graphics2D g)
    {
        g.setColor(SURROUND);
        g.fill(OUTER_RIM);
        g.setColor(DARK_CELL);
        g.setStroke(new BasicStroke(0.007f));
        g.draw(INNER_RIM);
        // A continuous dark base keeps the surround from showing through antialiased tile edges.
        g.fill(regionalGeometry.outline);
        for (RegionalBoardGeometry.Cell cell : regionalGeometry.cells)
        {
            g.setColor(cell.isLight() ? LIGHT_CELL : DARK_CELL);
            g.fill(cell.polygon);
        }
        List<Square> legal = activeSquare == null || activeSquare.piece == null
                ? Collections.emptyList() : activeSquare.piece.allMoves();
        for (RegionalBoardGeometry.Cell cell : regionalGeometry.cells)
        {
            Piece piece = cell.square.piece;
            if (piece instanceof King && ((King) piece).isChecked())
            {
                g.setColor(CHECKED_CELL);
                g.fill(cell.polygon);
            }
            if (cell.square == activeSquare || legal.contains(cell.square))
            {
                g.setColor(cell.square == activeSquare ? SELECTED_CELL : LEGAL_CELL);
                g.fill(cell.polygon);
            }
            if (piece != null)
            {
                double baseRadius = cell.clearance * 0.85;
                g.setColor(PIECE_BASES[piece.player.color.ordinal()]);
                g.fill(new Ellipse2D.Double(cell.center.x - baseRadius, cell.center.y - baseRadius,
                        2 * baseRadius, 2 * baseRadius));
            }
        }
    }

    private void paintRegionalNames(Graphics2D g, double centerX, double centerY, double radius)
    {
        if (radius < 105)
        {
            return;
        }
        Player[] players = {settings.getPlayerWhite(), settings.getPlayerBlack(), settings.getPlayerNeutral()};
        g.setFont(getFont().deriveFont(Font.BOLD, (float) Math.min(15, Math.max(10, radius * 0.058))));
        FontMetrics metrics = g.getFontMetrics();
        for (int region = 0; region < players.length; region++)
        {
            Player player = players[region];
            String name = player.name.isEmpty() ? Moves.regionLabel(region) : player.name;
            Point2D.Double anchor = regionalGeometry.labelPosition(region);
            int x = (int) Math.round(centerX + anchor.x * radius);
            int y = (int) Math.round(centerY + anchor.y * radius);
            int width = (int) (radius * 0.23);
            Graphics2D label = (Graphics2D) g.create(x - width / 2, y - metrics.getHeight() / 2,
                    width, metrics.getHeight());
            label.setColor(DARK_CELL);
            label.drawString(name, Math.max(0, (width - metrics.stringWidth(name)) / 2), metrics.getAscent());
            label.dispose();
        }
    }

    public void resizeChessboard(int height)
    {
        BufferedImage resized = new BufferedImage(height, height, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics g = resized.createGraphics();
        g.drawImage(Chessboard.orgImage, 0, 0, height, height, null);
        g.dispose();
        Chessboard.image = resized.getScaledInstance(height, height, 0);
        this.square_height = (float) (height / 8);
        if (this.settings.isRenderLabels())
        {
            height += 2 * (this.upDownLabel.getHeight(null));
        }
        this.setSize(height, height);

        resized = new BufferedImage((int) square_height, (int) square_height, BufferedImage.TYPE_INT_ARGB_PRE);
        g = resized.createGraphics();
        g.drawImage(Chessboard.org_able_square, 0, 0, (int) square_height, (int) square_height, null);
        g.dispose();
        Chessboard.able_square = resized.getScaledInstance((int) square_height, (int) square_height, 0);

        resized = new BufferedImage((int) square_height, (int) square_height, BufferedImage.TYPE_INT_ARGB_PRE);
        g = resized.createGraphics();
        g.drawImage(Chessboard.org_sel_square, 0, 0, (int) square_height, (int) square_height, null);
        g.dispose();
        Chessboard.sel_square = resized.getScaledInstance((int) square_height, (int) square_height, 0);
        this.drawLabels();
    }

    protected void drawLabels()
    {
        this.drawLabels((int) this.square_height);
    }

    protected final void drawLabels(int square_height)
    {
        //BufferedImage uDL = new BufferedImage(800, 800, BufferedImage.TYPE_3BYTE_BGR);
        int min_label_height = 20;
        int labelHeight = (int) Math.ceil(square_height / 4);
        labelHeight = (labelHeight < min_label_height) ? min_label_height : labelHeight;
        int labelWidth =  (int) Math.ceil(square_height * 8 + (2 * labelHeight));
        BufferedImage uDL = new BufferedImage(labelWidth + min_label_height, labelHeight, BufferedImage.TYPE_3BYTE_BGR);
        Graphics2D uDL2D = (Graphics2D) uDL.createGraphics();
        uDL2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        uDL2D.setColor(Color.white);

        uDL2D.fillRect(0, 0, labelWidth + min_label_height, labelHeight);
        uDL2D.setColor(Color.black);
        uDL2D.setFont(new Font("Arial", Font.BOLD, 12));
        int addX = (square_height / 2);
        if (this.settings.isRenderLabels())
        {
            addX += labelHeight;
        }

        String[] letters =
        {
            "a", "b", "c", "d", "e", "f", "g", "h"
        };
        if (!this.settings.isUpsideDown())
        {
            for (int i = 1; i <= letters.length; i++)
            {
                uDL2D.drawString(letters[i - 1], (square_height * (i - 1)) + addX, 10 + (labelHeight / 3));
            }
        }
        else
        {
            int j = 1;
            for (int i = letters.length; i > 0; i--, j++)
            {
                uDL2D.drawString(letters[i - 1], (square_height * (j - 1)) + addX, 10 + (labelHeight / 3));
            }
        }
        uDL2D.dispose();
        this.upDownLabel = uDL;

        uDL = new BufferedImage(labelHeight, labelWidth + min_label_height, BufferedImage.TYPE_3BYTE_BGR);
        uDL2D = (Graphics2D) uDL.createGraphics();
        uDL2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        uDL2D.setColor(Color.white);
        //uDL2D.fillRect(0, 0, 800, 800);
        uDL2D.fillRect(0, 0, labelHeight, labelWidth + min_label_height);
        uDL2D.setColor(Color.black);
        uDL2D.setFont(new Font("Arial", Font.BOLD, 12));

        if (this.settings.isUpsideDown())
        {
            for (int i = 1; i <= 8; i++)
            {
                uDL2D.drawString(new Integer(i).toString(), 3 + (labelHeight / 3), (square_height * (i - 1)) + addX);
            }
        }
        else
        {
            int j = 1;
            for (int i = 8; i > 0; i--, j++)
            {
                uDL2D.drawString(new Integer(i).toString(), 3 + (labelHeight / 3), (square_height * (j - 1)) + addX);
            }
        }
        uDL2D.dispose();
        this.LeftRightLabel = uDL;
    }

    public void componentMoved(ComponentEvent e)
    {
        //throw new UnsupportedOperationException("Not supported yet.");
    }

    public void componentShown(ComponentEvent e)
    {
        //throw new UnsupportedOperationException("Not supported yet.");
    }

    public void componentHidden(ComponentEvent e)
    {
        //throw new UnsupportedOperationException("Not supported yet.");
    }
}
