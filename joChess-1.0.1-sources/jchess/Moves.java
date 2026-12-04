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

import java.util.ArrayList;
import java.util.Stack;
import java.awt.Point;
import java.util.List;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.*;
import java.awt.Dimension;
import java.awt.Rectangle;
import javax.swing.JOptionPane;

/** Class representing the players moves, it's also checking
 * that the moves taken by player are correct.
 * All moves which was taken by current player are saving as List of Strings
 * The history of moves is printing in a table
 */
public class Moves extends AbstractTableModel
{

    private static final String[] REGION_NAMES = {"White", "Black", "Neutral"};
    private ArrayList<String> move = new ArrayList<String>();
    private int columnsNum = 3;
    private int rowsNum = 0;
    private String[] names = new String[]
            {
                    Settings.lang("white"), Settings.lang("black")
            };
    private MyDefaultTableModel tableModel;
    private JScrollPane scrollPane;
    private JTable table;
    private boolean enterBlack = false;
    private final boolean regional;
    private Game game;
    protected Stack<Move> moveBackStack = new Stack<Move>();
    protected Stack<Move> moveForwardStack = new Stack<Move>();

    enum castling
    {
        none, shortCastling, longCastling
    }

    Moves(Game game, BoardTopology topology)
    {
        super();
        this.regional = topology == BoardTopology.THREE_PLAYER;
        this.tableModel = new MyDefaultTableModel();
        this.table = new JTable(this.tableModel);
        this.scrollPane = new JScrollPane(this.table);
        this.scrollPane.setMaximumSize(new Dimension(100, 100));
        this.table.setMinimumSize(new Dimension(100, 100));
        this.game = game;

        this.tableModel.addColumn(regional ? "Player" : names[0]);
        this.tableModel.addColumn(regional ? "Move" : names[1]);
        this.addTableModelListener(null);
        this.tableModel.addTableModelListener(null);
        this.scrollPane.setAutoscrolls(true);
    }

    public void draw()
    {
    }

    @Override
    public String getValueAt(int x, int y)
    {
        return regional ? (String) tableModel.getValueAt(x, y) : this.move.get((y * 2) - 1 + (x - 1));
    }

    @Override
    public int getRowCount()
    {
        return regional ? tableModel.getRowCount() : rowsNum;
    }

    @Override
    public int getColumnCount()
    {
        return regional ? tableModel.getColumnCount() : columnsNum;
    }

    protected void addRow()
    {
        this.tableModel.addRow(new String[2]);
    }

    @Override
    public boolean isCellEditable(int a, int b)
    {
        return false;
    }

    /** Method of adding new moves to the table
     * @param str String which in is saved player move
     */
    protected void addMove2Table(String str)
    {
        try
        {
            if (!this.enterBlack)
            {
                this.addRow();
                this.rowsNum = this.tableModel.getRowCount() - 1;
                this.tableModel.setValueAt(str, rowsNum, 0);
            }
            else
            {
                this.tableModel.setValueAt(str, rowsNum, 1);
                this.rowsNum = this.tableModel.getRowCount() - 1;
            }
            this.enterBlack = !this.enterBlack;
            this.table.scrollRectToVisible(table.getCellRect(table.getRowCount() - 1, 0, true));//scroll to down

        }
        catch (java.lang.ArrayIndexOutOfBoundsException exc)
        {
            if (this.rowsNum > 0)
            {
                this.rowsNum--;
                addMove2Table(str);
            }
        }
    }

    /** Method of adding new move
     * @param move String which in is capt player move
     */
    public void addMove(String move)
    {
        if (isMoveCorrect(move))
        {
            this.move.add(move);
            this.addMove2Table(move);
            this.moveForwardStack.clear();
        }

    }

    void addMove(Move action, boolean registerInHistory)
    {
        String notation;
        if (action.isStalemate())
        {
            notation = "Stalemate · king removed";
        }
        else if (action.getCastlingMove() == castling.shortCastling)
        {
            notation = "0-0";
        }
        else if (action.getCastlingMove() == castling.longCastling)
        {
            notation = "0-0-0";
        }
        else
        {
            notation = formatMove(action);
        }
        move.add(notation);
        if (regional)
        {
            Player player = action.getMovedPiece().player;
            tableModel.addRow(new String[] {regionLabel(player.homeRegion) + "  " + player.name, notation});
        }
        else
        {
            addMove2Table(notation);
        }
        scrollPane.scrollRectToVisible(new Rectangle(0, scrollPane.getHeight() - 2, 1, 1));

        if (registerInHistory)
        {
            moveBackStack.add(action);
        }
    }

    private String formatMove(Move action)
    {
        Player mover = action.getMovedPiece().player;
        String notation = action.getMovedPiece().symbol + formatSquare(action.getFrom())
                + (action.getTakenPiece() == null ? "-" : "x") + formatSquare(action.getTo());
        if (action.wasEnPassant())
        {
            notation += "(e.p)";
        }
        if (game.chessboard.isThreePlayer())
        {
            if (game.chessboard.checksAnOpponent(mover))
            {
                notation += "+";
            }
        }
        else
        {
            Player.colors opponent = mover.color == Player.colors.white ? Player.colors.black : Player.colors.white;
            if (game.chessboard.isKingInCheck(opponent))
            {
                notation += game.chessboard.getKingStatus(opponent) == 1 ? "#" : "+";
            }
        }
        return notation;
    }

    static String regionLabel(int region)
    {
        return REGION_NAMES[region];
    }

    private String formatSquare(Square square)
    {
        if (regional)
        {
            return regionLabel(square.getRegion()).substring(0, 1) + ":"
                    + (char) ('a' + square.pozX) + (square.pozY + 1);
        }
        if (game.settings.isUpsideDown())
        {
            return Character.toString((char) ('a' + Chessboard.bottom - square.pozX)) + (square.pozY + 1);
        }
        return Character.toString((char) ('a' + square.pozX)) + (8 - square.pozY);
    }

    List<Move> timeline()
    {
        List<Move> all = new ArrayList<>(moveBackStack);
        for (int i = moveForwardStack.size() - 1; i >= 0; i--)
        {
            all.add(moveForwardStack.get(i));
        }
        return all;
    }

    int appliedActionCount()
    {
        return moveBackStack.size();
    }

    public void clearMoveForwardStack()
    {
        this.moveForwardStack.clear();
    }

    void reset()
    {
        move.clear();
        moveBackStack.clear();
        moveForwardStack.clear();
        enterBlack = false;
        rowsNum = 0;
        tableModel.setRowCount(0);
    }

    public JScrollPane getScrollPane()
    {
        return this.scrollPane;
    }

    public ArrayList<String> getMoves()
    {
        return this.move;
    }

    /** Gives the notation of the most recent move, for example "e2-e4".
     * @return the last notation string, or an empty string if no move has been written yet
     */
    public String getLastMoveNotation()
    {
        if (this.move.isEmpty())
        {
            return "";
        }
        return this.move.get(this.move.size() - 1);
    }

    public synchronized Move getLastMoveFromHistory()
    {
        try
        {
            Move last = this.moveBackStack.get(this.moveBackStack.size() - 1);
            return last;
        }
        catch (java.lang.ArrayIndexOutOfBoundsException exc)
        {
            return null;
        }
    }

    public synchronized Move getNextMoveFromHistory()
    {
        try
        {
            Move next = this.moveForwardStack.get(this.moveForwardStack.size() - 1);
            return next;
        }
        catch (java.lang.ArrayIndexOutOfBoundsException exc)
        {
            return null;
        }

    }

    public synchronized Move undo()
    {
        try
        {
            Move last = this.moveBackStack.pop();
            if (last != null)
            {
                if( this.game.settings.getGameType() == Settings.gameTypes.local ) //moveForward / redo available only for local game
                {
                    this.moveForwardStack.push(last);
                }
                if (regional)
                {
                    tableModel.removeRow(tableModel.getRowCount() - 1);
                    move.remove(move.size() - 1);
                    return last;
                }
                if (this.enterBlack)
                {
                    this.tableModel.setValueAt("", this.tableModel.getRowCount() - 1, 0);
                    this.tableModel.removeRow(this.tableModel.getRowCount() - 1);

                    if (this.rowsNum > 0)
                    {
                        this.rowsNum--;
                    }
                }
                else
                {
                    if (this.tableModel.getRowCount() > 0)
                    {
                        this.tableModel.setValueAt("", this.tableModel.getRowCount() - 1, 1);
                    }
                }
                this.move.remove(this.move.size() - 1);
                this.enterBlack = !this.enterBlack;
            }
            return last;
        }
        catch (java.util.EmptyStackException exc)
        {
            this.enterBlack = false;
            return null;
        }
        catch (java.lang.ArrayIndexOutOfBoundsException exc)
        {
            return null;
        }
    }

    public synchronized Move redo()
    {
        try
        {
            if( this.game.settings.getGameType() == Settings.gameTypes.local)
            {
                Move first = this.moveForwardStack.pop();
                this.moveBackStack.push(first);

                return first;
            }
            return null;
        }
        catch (java.util.EmptyStackException exc)
        {
            return null;
        }

    }

    /** Method with is checking is the move is correct
     * @param move String which in is capt player move
     * @return boolean 1 if the move is correct, else 0
     */
    static public boolean isMoveCorrect(String move)
    {
        if (move.equals("O-O") || move.equals("O-O-O"))
        {
            return true;
        }
        try
        {
            int from = 0;
            int sign = move.charAt(from);//get First
            switch (sign)  //if sign of piece, get next
            {
                case 66: // B like Bishop
                case 75: // K like King
                case 78: // N like Knight
                case 81: // Q like Queen
                case 82:
                    from = 1;
                    break; // R like Rook
            }
            sign = move.charAt(from);
            System.out.println(sign);
            if (sign < 97 || sign > 104) //if lower than 'a' or higher than 'h'
            {
                return false;
            }
            sign = move.charAt(from + 1);
            if (sign < 49 || sign > 56) //if lower than '1' or higher than '8'
            {
                return false;
            }
            if(move.length() > 3) //if is equal to 3 or lower, than it's in short notation, no more checking needed
            {
                sign = move.charAt(from + 2);
                if (sign != 45 && sign != 120) //if isn't '-' and 'x'
                {
                    return false;
                }
                sign = move.charAt(from + 3);
                if (sign < 97 || sign > 104) //if lower than 'a' or higher than 'h'
                {
                    return false;
                }
                sign = move.charAt(from + 4);
                if (sign < 49 || sign > 56) //if lower than '1' or higher than '8'
                {
                    return false;
                }
            }
        }
        catch (java.lang.StringIndexOutOfBoundsException exc)
        {
            return false;
        }

        return true;
    }

    public void addMoves(ArrayList<String> list)
    {
        for (String singleMove : list)
        {
            if (isMoveCorrect(singleMove))
            {
                this.addMove(singleMove);
            }
        }
    }

    /** Method of getting the moves in string
     *  @return str String which in is capt player move
     */
    public String getMovesInString()
    {
        int n = 1;
        int i = 0;
        String str = new String();
        for (String locMove : this.getMoves())
        {
            if (i % 2 == 0)
            {
                str += n + ". ";
                n += 1;
            }
            str += locMove + " ";
            i += 1;
        }
        return str;
    }

    /** Method to set all moves from String with validation test (usefoul for network game)
     *  @param  moves String to set in String like PGN with full-notation format
     */
    public void setMoves(String moves)
    {
        int from = 0;
        int to = 0;
        int n = 1;
        ArrayList<String> tempArray = new ArrayList();
        int tempStrSize = moves.length() - 1;
        while (true)
        {
            from = moves.indexOf(" ", from);
            to = moves.indexOf(" ", from + 1);
            //System.out.println(from+">"+to);
            try
            {
                tempArray.add(moves.substring(from + 1, to).trim());
            }
            catch (java.lang.StringIndexOutOfBoundsException exc)
            {
                System.out.println("error parsing file to load: " + exc);
                break;
            }
            if (n % 2 == 0)
            {
                from = moves.indexOf(".", to);
                if (from < to)
                {
                    break;
                }
            }
            else
            {
                from = to;
            }
            n += 1;
            if (from > tempStrSize || to > tempStrSize)
            {
                break;
            }
        }
        for (String locMove : tempArray) //test if moves are written correctly
        {
            if (!Moves.isMoveCorrect(locMove.trim())) //if not
            {
                JOptionPane.showMessageDialog(this.game, Settings.lang("invalid_file_to_load") + move);
                return;//show message and finish reading game
            }
        }
        boolean canMove = false;
        for (String locMove : tempArray)
        {
            if (locMove.equals("O-O-O") || locMove.equals("O-O")) //if castling
            {
                int[] values = new int[4];
                if (locMove.equals("O-O-O"))
                {
                    if (this.game.getActivePlayer().color == Player.colors.black) //if black turn
                    {
                        values = new int[]
                                {
                                        4, 0, 2, 0
                                };//move value for castling (King move)
                    }
                    else
                    {
                        values = new int[]
                                {
                                        4, 7, 2, 7
                                };//move value for castling (King move)
                    }
                }
                else if (locMove.equals("O-O")) //if short castling
                {
                    if (this.game.getActivePlayer().color == Player.colors.black) //if black turn
                    {
                        values = new int[]
                                {
                                        4, 0, 6, 0
                                };//move value for castling (King move)
                    }
                    else
                    {
                        values = new int[]
                                {
                                        4, 7, 6, 7
                                };//move value for castling (King move)
                    }
                }
                canMove = this.game.simulateMove(values[0], values[1], values[2], values[3]);

                if (!canMove) //if move is illegal
                {
                    JOptionPane.showMessageDialog(this.game, Settings.lang("illegal_move_on") + locMove);
                    return;//finish reading game and show message
                }
                continue;
            }
            from = 0;
            int num = locMove.charAt(from);
            if (num <= 90 && num >= 65)
            {
                from = 1;
            }
            int xFrom = 9; //set to higher value than chessboard has fields, to cause error if piece won't be found
            int yFrom = 9;
            int xTo = 9;
            int yTo = 9;
            boolean pieceFound = false;
            if(locMove.length() <= 3)
            {
                Square[][] squares = this.game.chessboard.squares;
                xTo = locMove.charAt(from) - 97;//from ASCII
                yTo = Chessboard.bottom - (locMove.charAt(from + 1) - 49);//from ASCII
                for(int i=0; i<squares.length && !pieceFound; i++)
                {
                    for(int j=0; j<squares[i].length && !pieceFound; j++)
                    {
                        if(squares[i][j].piece == null || this.game.getActivePlayer().color != squares[i][j].piece.player.color)
                        {
                            continue;
                        }
                        ArrayList pieceMoves = squares[i][j].piece.allMoves();
                        for(Object square : pieceMoves)
                        {
                            Square currSquare = (Square)square;
                            if(currSquare.pozX == xTo && currSquare.pozY == yTo)
                            {
                                xFrom = squares[i][j].piece.square.pozX;
                                yFrom = squares[i][j].piece.square.pozY;
                                pieceFound = true;
                            }
                        }
                    }
                }
            }
            else
            {
                xFrom = locMove.charAt(from) - 97;//from ASCII
                yFrom = Chessboard.bottom - (locMove.charAt(from + 1) - 49);//from ASCII
                xTo = locMove.charAt(from + 3) - 97;//from ASCII
                yTo = Chessboard.bottom - (locMove.charAt(from + 4) - 49);//from ASCII
            }
            canMove = this.game.simulateMove(xFrom, yFrom, xTo, yTo);
            if (!canMove) //if move is illegal
            {
                JOptionPane.showMessageDialog(this.game, Settings.lang("illegal_move_on") + locMove);
                this.game.chessboard.activeSquare = null;
                return;//finish reading game and show message
            }
        }
    }
}
/*
 * Overriding DefaultTableModel and  isCellEditable method
 * (history cannot be edited by player)
 */

class MyDefaultTableModel extends DefaultTableModel
{

    MyDefaultTableModel()
    {
        super();
    }

    @Override
    public boolean isCellEditable(int a, int b)
    {
        return false;
    }
}
