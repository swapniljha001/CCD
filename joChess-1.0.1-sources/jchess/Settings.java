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

import java.io.Serializable;
import java.util.Locale;
import java.util.Locale;
import java.util.PropertyResourceBundle;
import java.util.ResourceBundle;

/** Class representings game settings available for the current player
 */
public class Settings implements Serializable
{

    private static ResourceBundle loc = null;
    private int timeForGame;
    private boolean runningChat;
    private boolean runningGameClock;
    private boolean timeLimitSet;
    private boolean upsideDown;

    public enum gameModes
    {

        newGame, loadGame
    }
    private gameModes gameMode;
    private Player playerWhite;
    private Player playerBlack;
    private final Player playerNeutral = new Player("", "neutral");

    public enum gameTypes
    {

        local, network
    }
    private gameTypes gameType;
    private boolean renderLabels = true;

    public Settings()
    {
        //temporally
        this.playerWhite = new Player("", "white");
        this.playerBlack = new Player("", "black");
        this.timeLimitSet = false;

        gameMode = gameModes.newGame;
    }

    /** Method to get game time set by player
     *  @return timeFofGame int with how long the game will leasts
     */
    public int getTimeForGame()
    {
        return this.timeForGame;
    }

    public void setTimeLimit(int timeForGame)
    {
        this.timeForGame = timeForGame;
        this.timeLimitSet = true;
    }

    public void clearTimeLimit()
    {
        this.timeForGame = 0;
        this.timeLimitSet = false;
    }

    public boolean isTimeLimitSet()
    {
        return this.timeLimitSet;
    }

    public boolean isRunningChat()
    {
        return this.runningChat;
    }

    public void setRunningChat(boolean runningChat)
    {
        this.runningChat = runningChat;
    }

    public boolean isRunningGameClock()
    {
        return this.runningGameClock;
    }

    public void setRunningGameClock(boolean runningGameClock)
    {
        this.runningGameClock = runningGameClock;
    }

    public boolean isUpsideDown()
    {
        return this.upsideDown;
    }

    public void setUpsideDown(boolean upsideDown)
    {
        this.upsideDown = upsideDown;
    }

    public gameModes getGameMode()
    {
        return this.gameMode;
    }

    public void setGameMode(gameModes gameMode)
    {
        this.gameMode = gameMode;
    }

    public Player getPlayerWhite()
    {
        return this.playerWhite;
    }

    public Player getPlayerBlack()
    {
        return this.playerBlack;
    }

    Player getPlayerNeutral()
    {
        return playerNeutral;
    }

    public gameTypes getGameType()
    {
        return this.gameType;
    }

    public void setGameType(gameTypes gameType)
    {
        this.gameType = gameType;
    }

    public boolean isRenderLabels()
    {
        return this.renderLabels;
    }

    public void setRenderLabels(boolean renderLabels)
    {
        this.renderLabels = renderLabels;
    }

    public static String lang(String key)
    {
        if (Settings.loc == null)
        {
            Settings.loc = PropertyResourceBundle.getBundle("jchess.resources.i18n.main");
            Locale.setDefault(Locale.ENGLISH);
        }
        String result = "";
        try
        {
            result = Settings.loc.getString(key);
        }
        catch (java.util.MissingResourceException exc)
        {
            result = key;
        }
        System.out.println(Settings.loc.getLocale().toString());
        return result;
    }
}
