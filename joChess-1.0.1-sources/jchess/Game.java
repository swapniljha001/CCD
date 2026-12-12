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

import java.awt.event.ComponentEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.BufferedReader;
import java.io.IOException;
import java.awt.event.ComponentListener;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/** Class responsible for the starts of new games, loading games,
 * saving it, and for ending it.
 * This class is also responsible for appoing player with have
 * a move at the moment
 */
public class Game extends JPanel implements MouseListener, ComponentListener
{

    public Settings settings;
    public boolean blockedChessboard;
    public Chessboard chessboard;
    private Player activePlayer;
    private Player startingPlayer;
    private Player winner;
    private List<Player> clockwisePlayers;
    private final Random random;
    private final JLabel regionalStatus = new JLabel();
    public GameClock gameClock;
    public Client client;
    public Moves moves;
    public Chat chat;

    Game()
    {
        this(BoardTopology.CLASSIC, new Random());
    }

    Game(BoardTopology topology, Random random)
    {
        this.random = random;
        this.setLayout(null);
        this.moves = new Moves(this, topology);
        settings = new Settings();
        chessboard = new Chessboard(this.settings, this.moves, topology);
        chessboard.setVisible(true);
        chessboard.setSize(Chessboard.img_height, Chessboard.img_widht);
        chessboard.addMouseListener(this);
        chessboard.setLocation(new Point(0, 0));
        this.add(chessboard);
        //this.chessboard.
        gameClock = new GameClock(this);
        gameClock.setSize(new Dimension(200, 100));
        gameClock.setLocation(new Point(500, 0));
        this.add(gameClock);

        JScrollPane movesHistory = this.moves.getScrollPane();
        movesHistory.setSize(new Dimension(180, 350));
        movesHistory.setLocation(new Point(500, 121));
        this.add(movesHistory);

        this.chat = new Chat();
        this.chat.setSize(new Dimension(380, 100));
        this.chat.setLocation(new Point(0, 500));
        this.chat.setMinimumSize(new Dimension(400, 100));

        this.blockedChessboard = false;
        this.setLayout(null);
        if (chessboard.isThreePlayer())
        {
            setLayout(new BorderLayout(8, 0));
            remove(gameClock);
            JPanel sidebar = new JPanel(new BorderLayout(0, 8));
            sidebar.setBorder(BorderFactory.createEmptyBorder(12, 0, 12, 12));
            regionalStatus.setName("regionalStatus");
            regionalStatus.setVerticalAlignment(SwingConstants.TOP);
            sidebar.add(regionalStatus, BorderLayout.NORTH);
            sidebar.add(movesHistory, BorderLayout.CENTER);
            sidebar.setPreferredSize(new Dimension(222, 380));
            chessboard.setPreferredSize(new Dimension(640, 430));
            add(chessboard, BorderLayout.CENTER);
            add(sidebar, BorderLayout.EAST);
        }
        else
        {
            addComponentListener(this);
        }
        this.setDoubleBuffered(true);
    }

    /** Method to save actual state of game
     * @param path address of place where game will be saved
     */
    public void saveGame(File path)
    {
        try
        {
            if (chessboard.isThreePlayer())
            {
                GameFileService.saveRegional(path, clockwisePlayers, startingPlayer, chessboard.getInitialRegionalSetup(),
                        moves.timeline(), moves.appliedActionCount());
            }
            else
            {
                GameFileService.save(path, settings.getPlayerWhite().name, settings.getPlayerBlack().name,
                        moves.getMovesInString());
            }
        }
        catch (java.io.IOException exc)
        {
            System.out.println("error writing to file: " + exc);
            JOptionPane.showMessageDialog(this, Settings.lang("error_writing_to_file")+": " + exc);
            return;
        }
        JOptionPane.showMessageDialog(this, Settings.lang("game_saved_properly"));
    }

    /** Loading game method(loading game state from the earlier saved file)
     *  @param file File where is saved game
     */

    /*@Override
    public void setSize(int width, int height) {
    Dimension min = this.getMinimumSize();
    if(min.getHeight() < height && min.getWidth() < width) {
    super.setSize(width, height);
    } else if(min.getHeight() < height) {
    super.setSize(width, (int)min.getHeight());
    } else if(min.getWidth() < width) {
    super.setSize((int)min.getWidth(), height);
    } else {
    super.setSize(width, height);
    }
    }*/
    static public void loadGame(File file)
    {
        try
        {
            Game loaded = readSavedGame(file);
            JChessApp.jcv.showLocalGame(loaded);
        }
        catch (IOException exc)
        {
            JOptionPane.showMessageDialog(JChessApp.jcv.getFrame(), exc.getMessage(), "Load game",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    static Game readSavedGame(File file) throws IOException
    {
        GameFileService.RegionalGameRecord record = GameFileService.loadRegional(file);
        Game loaded = new Game(BoardTopology.THREE_PLAYER, new Random());
        loaded.setLocalNames(record.names);
        loaded.settings.setGameMode(Settings.gameModes.loadGame);
        loaded.chessboard.setBoardSetup(record.setup);
        loaded.startGame(record.starter);
        try
        {
            for (int index = 0; index < record.actions.size(); index++)
            {
                loaded.chessboard.setLegacyRegionalReplay(index < record.legacyActions);
                GameFileService.SavedAction action = record.actions.get(index);
                Square from = loaded.resolve(action.from);
                if (action.to == null)
                {
                    if (!(from.piece instanceof King))
                    {
                        throw new IllegalStateException("Invalid elimination action");
                    }
                    Player eliminated = from.piece.player;
                    boolean wasActive = eliminated == loaded.getActivePlayer();
                    loaded.recordElimination(eliminated);
                    if (wasActive)
                    {
                        loaded.advanceTurn(false);
                    }
                    else
                    {
                        loaded.resolveIncomingTurn(false);
                    }
                }
                else if (!loaded.playMove(from, loaded.resolve(action.to), false, false))
                {
                    throw new IllegalStateException("Illegal saved move");
                }
            }
            for (int i = record.actions.size(); i > record.cursor; i--)
            {
                if (!loaded.undo())
                {
                    throw new IllegalStateException("Invalid history cursor");
                }
            }
        }
        catch (IllegalStateException | IllegalArgumentException exc)
        {
            throw new IOException("Invalid three-player move history.", exc);
        }
        finally
        {
            loaded.chessboard.setLegacyRegionalReplay(false);
        }
        loaded.updateRegionalStatus();
        return loaded;
    }

    private Square resolve(Square coordinates)
    {
        return chessboard.getSquareAt(coordinates.getRegion(), coordinates.pozX, coordinates.pozY);
    }

    void setLocalNames(String[] names)
    {
        settings.getPlayerWhite().setName(names[0]);
        settings.getPlayerBlack().setName(names[1]);
        settings.getPlayerNeutral().setName(names[2]);
    }

    String localTitle()
    {
        return settings.getPlayerWhite().name + " / " + settings.getPlayerBlack().name
                + " / " + settings.getPlayerNeutral().name;
    }

    /** Method checking in with of line there is an error
     *  @param  br BufferedReader class object to operate on
     *  @param  srcStr String class object with text which variable you want to get in file
     *  @return String with searched variable in file (whole line)
     *  @throws ReadGameError class object when something goes wrong when reading file
     */
    static public String getLineWithVar(BufferedReader br, String srcStr) throws ReadGameError
    {
        return GameFileService.getLineWithVar(br, srcStr);
    }

    /** Method to get value from loaded txt line
     *  @param line Line which is readed
     *  @return result String with loaded value
     *  @throws ReadGameError object class when something goes wrong
     */
    static public String getValue(String line) throws ReadGameError
    {
        return GameFileService.getValue(line);
    }

    /** Method to Start new game
     *
     */
    public void newGame()
    {
        startGame(null);
    }

    private void startGame(Player.colors savedStarter)
    {
        moves.reset();
        winner = null;
        if (chessboard.isThreePlayer())
        {
            clockwisePlayers = Arrays.asList(settings.getPlayerWhite(), settings.getPlayerBlack(),
                    settings.getPlayerNeutral());
            settings.setGameType(Settings.gameTypes.local);
            for (Player player : clockwisePlayers)
            {
                player.setType(Player.playerTypes.localUser);
            }
            chessboard.setPiecesForThreePlayers(clockwisePlayers);
            startingPlayer = savedStarter == null ? clockwisePlayers.get(random.nextInt(clockwisePlayers.size()))
                    : clockwisePlayers.get(savedStarter.ordinal());
        }
        else
        {
            chessboard.setPieces("", settings.getPlayerWhite(), settings.getPlayerBlack());
            startingPlayer = settings.getPlayerWhite();
            chessboard.resizeChessboard(chessboard.get_height(false));
        }
        activePlayer = startingPlayer;
        blockedChessboard = activePlayer.playerType != Player.playerTypes.localUser;
        if (chessboard.isThreePlayer() && savedStarter == null)
        {
            resolveIncomingTurn(true);
        }
        updateRegionalStatus();
        chessboard.repaint();
        repaint();
    }

    private void updateRegionalStatus()
    {
        if (!chessboard.isThreePlayer() || activePlayer == null)
        {
            return;
        }
        StringBuilder text = new StringBuilder("<html>");
        if (winner != null)
        {
            text.append("<b>Winner</b> ").append(escapeName(winner.name));
        }
        else if (blockedChessboard)
        {
            text.append("<b>Play paused</b>");
        }
        else
        {
            text.append("<b>To move</b> ").append(escapeName(activePlayer.name));
            if (chessboard.hasKing(activePlayer) && chessboard.isKingInCheck(activePlayer.color))
            {
                text.append(" (in check)");
            }
        }
        text.append("<br>Starter ").append(escapeName(startingPlayer.name));
        for (Player player : clockwisePlayers)
        {
            if (!chessboard.hasKing(player))
            {
                text.append("<br>Eliminated ").append(escapeName(player.name));
            }
            else if (player != activePlayer && winner == null && chessboard.isKingInCheck(player.color))
            {
                text.append("<br>In check ").append(escapeName(player.name));
            }
        }
        regionalStatus.setText(text.append("</html>").toString());
    }

    private String escapeName(String name)
    {
        return name.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    public Player getStartingPlayer()
    {
        return startingPlayer;
    }

    Player getWinner()
    {
        return winner;
    }

    /** Method to end game
     *  @param massage what to show player(s) at end of the game (for example "draw", "black wins" etc.)
     */
    public void endGame(String massage)
    {
        this.blockedChessboard = true;
        System.out.println(massage);
        JOptionPane.showMessageDialog(null, massage);
    }

    /** Method to swich active players after move
     */
    public void switchActive()
    {
        if (chessboard.isThreePlayer())
        {
            int current = clockwisePlayers.indexOf(activePlayer);
            for (int step = 1; step <= clockwisePlayers.size(); step++)
            {
                Player candidate = clockwisePlayers.get((current + step) % clockwisePlayers.size());
                if (chessboard.hasKing(candidate))
                {
                    activePlayer = candidate;
                    return;
                }
            }
            throw new IllegalStateException("The game has no active players");
        }

        activePlayer = activePlayer == settings.getPlayerWhite()
                ? settings.getPlayerBlack() : settings.getPlayerWhite();
        gameClock.switch_clocks();
    }

    /** Method of getting accualy active player
     *  @return  player The player which have a move
     */
    public Player getActivePlayer()
    {
        return this.activePlayer;
    }

    /** Eliminates the active player in a three-player game. */
    public boolean resign(Player player)
    {
        if (!chessboard.isThreePlayer() || blockedChessboard || winner != null
                || player == null || player != activePlayer || !chessboard.hasKing(player))
        {
            return false;
        }
        recordElimination(player);
        advanceTurn(true);
        return true;
    }

    /** Method to go to next move (checks if game is local/network etc.)
     */
    public void nextMove()
    {
        advanceTurn(true);
    }

    private void advanceTurn(boolean detectStalemate)
    {
        if (winner == null)
        {
            switchActive();
            if (chessboard.isThreePlayer())
            {
                resolveIncomingTurn(detectStalemate);
            }
            else
            {
                blockedChessboard = activePlayer.playerType != Player.playerTypes.localUser;
            }
        }
        updateRegionalStatus();
    }

    private void resolveIncomingTurn(boolean detectStalemate)
    {
        while (detectStalemate && chessboard.activePlayerCount() > 1 && isPlayerImmobile(activePlayer))
        {
            Player eliminated = activePlayer;
            recordElimination(eliminated);
            switchActive();
        }
        resolveWinner();
    }

    private void resolveNewEliminations(Player mover, List<Player> immobileBefore)
    {
        int first = clockwisePlayers.indexOf(activePlayer);
        for (int step = 0; step < clockwisePlayers.size(); step++)
        {
            Player candidate = clockwisePlayers.get((first + step) % clockwisePlayers.size());
            boolean isIncomingPlayer = candidate == activePlayer;
            if (candidate != mover && (isIncomingPlayer || !immobileBefore.contains(candidate))
                    && isPlayerImmobile(candidate))
            {
                recordElimination(candidate);
                if (candidate == activePlayer && chessboard.activePlayerCount() > 1)
                {
                    switchActive();
                }
            }
        }
        resolveWinner();
        updateRegionalStatus();
    }

    private List<Player> findImmobilePlayers()
    {
        List<Player> immobile = new ArrayList<Player>();
        for (Player player : clockwisePlayers)
        {
            if (isPlayerImmobile(player))
            {
                immobile.add(player);
            }
        }
        return immobile;
    }

    private void resolveWinner()
    {
        if (chessboard.activePlayerCount() == 1)
        {
            for (Player player : clockwisePlayers)
            {
                if (chessboard.hasKing(player))
                {
                    winner = player;
                    activePlayer = player;
                    break;
                }
            }
            blockedChessboard = true;
        }
        else if (!chessboard.hasKing(activePlayer))
        {
            switchActive();
        }
    }

    private boolean isPlayerImmobile(Player player)
    {
        return chessboard.hasKing(player) && !chessboard.hasLegalMove(player);
    }

    private void recordElimination(Player player)
    {
        if (player == null || !chessboard.hasKing(player) || chessboard.activePlayerCount() < 2)
        {
            throw new IllegalStateException("The player cannot be eliminated");
        }
        chessboard.recordStalemate(player);
    }

    /** Validates and applies a move received with classic board coordinates. */
    public boolean simulateMove(int beginX, int beginY, int endX, int endY)
    {
        return playMove(chessboard.getSquareAt(beginX, beginY), chessboard.getSquareAt(endX, endY));
    }

    boolean playMove(Square from, Square to)
    {
        return playMove(from, to, false, true);
    }

    private boolean playMove(Square from, Square to, boolean sendToNetwork, boolean detectStalemate)
    {
        if ((chessboard.isThreePlayer() && blockedChessboard)
                || !chessboard.isBoardSquare(from) || !chessboard.isBoardSquare(to)
                || from.piece == null || from.piece.player != activePlayer
                || !from.piece.allMoves().contains(to))
        {
            return false;
        }
        Player mover = from.piece.player;
        List<Player> immobileBefore = chessboard.isThreePlayer() && detectStalemate
                ? findImmobilePlayers() : null;
        if (sendToNetwork)
        {
            client.sendMove(from.pozX, from.pozY, to.pozX, to.pozY);
        }
        chessboard.move(from, to);
        if (chessboard.isThreePlayer() && detectStalemate)
        {
            advanceTurn(false);
            resolveNewEliminations(mover, immobileBefore);
        }
        else
        {
            advanceTurn(detectStalemate);
        }
        return true;
    }

    // MouseListener:
    public void mouseClicked(MouseEvent arg0)
    {
    }

    public boolean undo()
    {
        if (chessboard.isThreePlayer())
        {
            Move previous = moves.getLastMoveFromHistory();
            if (previous == null || !chessboard.undo())
            {
                return false;
            }
            activePlayer = previous.getMovedPiece().player;
            winner = null;
            blockedChessboard = false;
            updateRegionalStatus();
            return true;
        }
        boolean status = false;        
        if( this.settings.getGameType() == Settings.gameTypes.local )
        {
            status = chessboard.undo();
            if( status )
            {
                this.switchActive();
            }
            else
            {
                chessboard.repaint();//repaint for sure
            }
        }
        else if( this.settings.getGameType() == Settings.gameTypes.network )
        {
            this.client.sendUndoAsk();
            status = true;
        }
        return status;
    }

    public boolean rewindToBegin()
    {
        boolean result = false;        
        if( this.settings.getGameType() == Settings.gameTypes.local )
        {
            while (chessboard.isThreePlayer() ? undo() : chessboard.undo())
            {
                result = true;
            }
        }
        else
        {
            throw new UnsupportedOperationException( Settings.lang("operation_supported_only_in_local_game") );
        }

        return result;
    }

    public boolean rewindToEnd() throws UnsupportedOperationException
    {
        boolean result = false;
        if( this.settings.getGameType() == Settings.gameTypes.local )
        {
            while (chessboard.isThreePlayer() ? redo() : chessboard.redo())
            {
                result = true;
            }
        }
        else
        {
            throw new UnsupportedOperationException( Settings.lang("operation_supported_only_in_local_game") );
        }

        return result;
    }

    public boolean redo()
    {
        if (chessboard.isThreePlayer())
        {
            Move next = moves.getNextMoveFromHistory();
            if (next == null || !chessboard.redo())
            {
                return false;
            }
            // Redo replays the recorded action. Any resulting elimination has its own history entry.
            advanceTurn(false);
            return true;
        }
        boolean status = chessboard.redo();
        if( this.settings.getGameType() == Settings.gameTypes.local )
        {
            if ( status )
            {
                this.nextMove();
            }
            else
            {
                chessboard.repaint();//repaint for sure
            }
        }
        else
        {
            throw new UnsupportedOperationException( Settings.lang("operation_supported_only_in_local_game") );
        }
        return status;
    }



    public void mousePressed(MouseEvent event)
    {
        Square square = chessboard.getSquare(event.getX(), event.getY());
        if (chessboard.isThreePlayer() && square == null)
        {
            return;
        }
        if (event.getButton() == MouseEvent.BUTTON3) //right button
        {
            this.undo();
        }
        else if (event.getButton() == MouseEvent.BUTTON2 && settings.getGameType() == Settings.gameTypes.local)
        {
            this.redo();
        }
        else if (event.getButton() == MouseEvent.BUTTON1 && !blockedChessboard)
        {
            if (square == null)
            {
                return;
            }

            if (chessboard.activeSquare == square)
            {
                chessboard.unselect();
            }
            else if (square.piece != null && square.piece.player == activePlayer)
            {
                chessboard.select(square);
            }
            else if (playMove(chessboard.activeSquare, square, settings.getGameType() == Settings.gameTypes.network, true)
                    && !chessboard.isThreePlayer())
            {
                switch (chessboard.getKingStatus(activePlayer.color))
                {
                    case 1:
                        endGame("Checkmate! " + activePlayer.color + " player lose!");
                        break;
                    case 2:
                        endGame("Stalemate! Draw!");
                        break;
                }
            }
        }
    }

    public void mouseReleased(MouseEvent arg0)
    {
    }

    public void mouseEntered(MouseEvent arg0)
    {
    }

    public void mouseExited(MouseEvent arg0)
    {
    }

    public void componentResized(ComponentEvent e)
    {
        int height = this.getHeight() >= this.getWidth() ? this.getWidth() : this.getHeight();
        int chess_height = (int)Math.round( (height * 0.8)/8 )*8;
        this.chessboard.resizeChessboard((int)chess_height);
        chess_height = this.chessboard.getHeight();
        this.moves.getScrollPane().setLocation(new Point(chess_height + 5, 100));
        this.moves.getScrollPane().setSize(this.moves.getScrollPane().getWidth(), chess_height - 100);
        this.gameClock.setLocation(new Point(chess_height + 5, 0));
        if (this.chat != null)
        {
            this.chat.setLocation(new Point(0, chess_height + 5));
            this.chat.setSize(new Dimension(chess_height, this.getHeight() - (chess_height + 5)));
        }
    }

    public void componentMoved(ComponentEvent e)
    {
    }

    public void componentShown(ComponentEvent e)
    {
    }

    public void componentHidden(ComponentEvent e)
    {
    }
}

class ReadGameError extends Exception
{
}