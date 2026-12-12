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
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.net.SocketException;
import java.util.logging.Level;
import java.util.logging.Logger;
import jchess.server.Server;
import jchess.Settings;

class SClient implements Runnable //connecting client
{

    private Socket s;
    public ObjectInputStream input;
    private ObjectOutputStream output;
    public String nick;
    private Table table;
    protected boolean wait4undoAnswer = false;

    SClient(Socket s, ObjectInputStream input, ObjectOutputStream output, String nick, Table table)
    {
        this.s = s;
        this.input = input;
        this.output = output;
        this.nick = nick;
        this.table = table;

        Thread thread = new Thread(this);
        thread.start();
    }

    // Keep the wire format and flush boundaries inside this connection.
    void sendSettings(Settings settings) throws IOException
    {
        output.writeUTF("#settings");
        output.writeObject(settings);
        output.flush();
    }

    void sendMove(int beginX, int beginY, int endX, int endY) throws IOException
    {
        queueReplayMove(beginX, beginY, endX, endY);
        flushReplayMoves();
    }

    // Replay writes all historical moves before one final flush.
    void queueReplayMove(int beginX, int beginY, int endX, int endY) throws IOException
    {
        output.writeUTF("#move");
        output.writeInt(beginX);
        output.writeInt(beginY);
        output.writeInt(endX);
        output.writeInt(endY);
    }

    void flushReplayMoves() throws IOException
    {
        output.flush();
    }

    // A control message is one UTF marker, unlike a chat message.
    void sendControl(String marker) throws IOException
    {
        output.writeUTF(marker);
        output.flush();
    }

    void sendMessage(String message) throws IOException
    {
        output.writeUTF("#message");
        output.writeUTF(message);
        output.flush();
    }

    public void run() //listening
    {

        Server.print("running function: run()");
        boolean isOK = true;
        while (isOK)
        {
            try
            {
                String in = input.readUTF();

                if (in.equals("#move"))//new move
                {
                    int bX = input.readInt();
                    int bY = input.readInt();
                    int eX = input.readInt();
                    int eY = input.readInt();

                    table.sendMoveToOther(this, bX, bY, eX, eY);
                }
                else if (in.equals("#message"))//new message
                {
                    String str = input.readUTF();

                    table.sendMessageToAll(nick + ": " + str);
                }
                else if(in.equals("#undoAsk") || in.equals("#undoAnswerNegative") )
                {
                    table.sendToAll(this, in);
                }
                else if(in.equals("#undoAnswerPositive") )
                {
                    table.sendUndoToAll(this, in);
                }
            }
            catch (IOException ex)
            {
                Logger.getLogger(Server.class.getName()).log(Level.SEVERE, null, ex);
                isOK = false;
                try
                {
                    table.sendErrorConnectionToOther(this);
                }
                catch (IOException ex1)
                {
                    Logger.getLogger(SClient.class.getName()).log(Level.SEVERE, null, ex1);
                }
            }

        }
    }
    
}