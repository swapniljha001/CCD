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
package jchess.server;

import java.io.IOException;
import java.util.ArrayList;
import jchess.Player;
import jchess.Settings;

public class Table
{//Table: {two player, one chessboard and x observers}

    public SClient clientPlayer1;
    public SClient clientPlayer2;
    public ArrayList<SClient> clientObservers;
    public Settings player1Set;
    public Settings player2Set;
    public Settings observerSettings;
    public String password;
    private boolean canObserversJoin;
    private boolean enableChat;
    private ArrayList<Move> movesList;

    Table(String password, boolean canObserversJoin, boolean enableChat)
    {
        this.password = password;
        this.enableChat = enableChat;
        this.canObserversJoin = canObserversJoin;

        if (canObserversJoin)
        {
            clientObservers = new ArrayList<SClient>();
        }

        movesList = new ArrayList<Move>();
    }

    public void generateSettings() //generate settings for both players and observers
    {

        player1Set = new Settings();
        player2Set = new Settings();

        player1Set.setGameMode(Settings.gameModes.newGame);
        player1Set.getPlayerWhite().setName(clientPlayer1.nick);
        player1Set.getPlayerBlack().setName(clientPlayer2.nick);
        player1Set.getPlayerWhite().setType(Player.playerTypes.localUser);
        player1Set.getPlayerBlack().setType(Player.playerTypes.networkUser);
        player1Set.setGameType(Settings.gameTypes.network);
        player1Set.setUpsideDown(true);

        player2Set.setGameMode(Settings.gameModes.newGame);
        player2Set.getPlayerWhite().setName(clientPlayer1.nick);
        player2Set.getPlayerBlack().setName(clientPlayer2.nick);
        player2Set.getPlayerWhite().setType(Player.playerTypes.networkUser);
        player2Set.getPlayerBlack().setType(Player.playerTypes.localUser);
        player2Set.setGameType(Settings.gameTypes.network);
        player2Set.setUpsideDown(false);

        if (canObserversJoin())
        {
            observerSettings = new Settings();

            observerSettings.setGameMode(Settings.gameModes.newGame);
            observerSettings.getPlayerWhite().setName(clientPlayer1.nick);
            observerSettings.getPlayerBlack().setName(clientPlayer2.nick);
            observerSettings.getPlayerWhite().setType(Player.playerTypes.networkUser);
            observerSettings.getPlayerBlack().setType(Player.playerTypes.networkUser);
            observerSettings.setGameType(Settings.gameTypes.network);
            observerSettings.setUpsideDown(true);
        }
    }

    public void sendSettingsToAll() throws IOException //send generated settings to all clients on this table
    {

        Server.print("running function: sendSettingsToAll()");

        clientPlayer1.sendSettings(player1Set);

        clientPlayer2.sendSettings(player2Set);

        if (canObserversJoin())
        {
            for (SClient observer : clientObservers)
            {
                observer.sendSettings(observerSettings);
            }
        }
    }

    //send all settings and moves to new observer
    //warning: used only if game started
    public void sendSettingsAndMovesToNewObserver() throws IOException
    {
        SClient observer = clientObservers.get(clientObservers.size() - 1);

        observer.sendSettings(observerSettings);

        for (Move m : movesList)
        {
            observer.queueReplayMove(m.bX, m.bY, m.eX, m.eY);

        }
        observer.flushReplayMoves();
    }

    //send new move to other clients without himself
    public void sendMoveToOther(SClient sender, int beginX, int beginY, int endX, int endY) throws IOException
    {
        Server.print("running function: sendMoveToOther(" + sender.nick + ", " + beginX + ", " + beginY + ", " + endX + ", " + endY + ")");

        if (sender == clientPlayer1 || sender == clientPlayer2) //only player1 and player2 can move
        {
            SClient receiver = (clientPlayer1 == sender) ? clientPlayer2 : clientPlayer1;
            receiver.sendMove(beginX, beginY, endX, endY);
            
            if (canObserversJoin())
            {
                for (SClient observer : clientObservers)
                {
                    observer.sendMove(beginX, beginY, endX, endY);
                }
            }

            this.movesList.add(new Move(beginX, beginY, endX, endY));
        }
    }
    
    public void sendUndoToAll( SClient sender, String msg ) throws IOException
    {
        if( sender == clientPlayer1 || sender == clientPlayer2 )
        {
            this.sendToAll(sender, msg);
            try
            {
                this.movesList.remove( this.movesList.size()-1 );
            }
            catch(ArrayIndexOutOfBoundsException exc)
            {
                return;
            }
        }
    }

    
    public void sendToAll( SClient sender, String msg ) throws IOException
    {
        if( sender == clientPlayer1 || sender == clientPlayer2 )
        {
            SClient receiver = (clientPlayer1 == sender) ? clientPlayer2 : clientPlayer1;
            receiver.sendControl(msg);
            
            if (canObserversJoin())
            {
                for (SClient observer : clientObservers)
                {
                    observer.sendControl(msg);
                }
            }            
        }
    }
    
    
    public void sendToOtherPlayer( SClient sender, String msg ) throws IOException
    {
        if( sender == clientPlayer1 || sender == clientPlayer2 )
        {
            SClient receiver = (clientPlayer1 == sender) ? clientPlayer2 : clientPlayer1;
            receiver.sendControl(msg);     
        }
    }

    //send message about error with connection to other client
    //send only if sender is player (not observer)
    public void sendErrorConnectionToOther(SClient sender) throws IOException
    {
        Server.print("running function: sendErrorConnectionToOther(" + sender.nick + ")");

        if (sender == clientPlayer1 || sender == clientPlayer2) //only player1 and player2 can move
        {
            if (clientPlayer1 != sender)
            {
                clientPlayer1.sendControl("#errorConnection");
            }
            if (clientPlayer2 != sender)
            {
                clientPlayer2.sendControl("#errorConnection");
            }

            if (canObserversJoin())
            {
                for (SClient observer : clientObservers)
                {
                    observer.sendControl("#errorConnection");
                }
            }
        }
    }

    public void sendMessageToAll(String str) throws IOException
    {
        Server.print("running function: sendMessageToAll(" + str + ")");

        if (clientPlayer1 != null)
        {
            clientPlayer1.sendMessage(str);
        }

        if (clientPlayer2 != null)
        {
            clientPlayer2.sendMessage(str);
        }

        if (canObserversJoin())
        {
            for (SClient observer : clientObservers)
            {
                observer.sendMessage(str);
            }
        }
    }

    public boolean isAllPlayers()
    {//is it all playing players?

        if (clientPlayer1 == null || clientPlayer2 == null)
        {
            return false;
        }
        return true;
    }

    public boolean isObservers()
    {//is it any observer?

        return !clientObservers.isEmpty();
    }

    public boolean canObserversJoin()
    {//can wathing game?

        return this.canObserversJoin;
    }

    public void addPlayer(SClient client)
    {//join player to game

        if (clientPlayer1 == null)
        {
            clientPlayer1 = client;
            Server.print("Player1 connected");
        }
        else if (clientPlayer2 == null)
        {
            clientPlayer2 = client;
            Server.print("Player2 connected");
        }
    }

    public void addObserver(SClient client)
    {//join observer to game

        clientObservers.add(client);
    }

    private class Move
    {

        int bX;
        int bY;
        int eX;
        int eY;

        Move(int bX, int bY, int eX, int eY) //beginX, beginY, endX, endY
        {
            this.bX = bX;
            this.bY = bY;
            this.eX = eX;
            this.eY = eY;
        }
    }
}