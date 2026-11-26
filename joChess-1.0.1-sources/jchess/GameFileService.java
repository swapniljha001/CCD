/*
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package jchess;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Calendar;

/**
 * Reads and writes the game's text file format without creating or changing a game.
 */
final class GameFileService
{
    private GameFileService()
    {
    }

    static void save(File file, String whiteName, String blackName, String moves)
            throws IOException
    {
        Calendar date = Calendar.getInstance();
        String content = "[Event \"Game\"]\n[Date \"" + date.get(date.YEAR) + "."
                + (date.get(date.MONTH) + 1) + "." + date.get(date.DAY_OF_MONTH) + "\"]\n"
                + "[White \"" + whiteName + "\"]\n[Black \"" + blackName + "\"]\n\n"
                + moves;

        try (FileWriter writer = new FileWriter(file))
        {
            writer.write(content);
        }
    }

    static GameRecord load(File file) throws IOException, ReadGameError
    {
        try (BufferedReader reader = new BufferedReader(new FileReader(file)))
        {
            String whiteName = getValue(getLineWithVar(reader, "[White"));
            String blackName = getValue(getLineWithVar(reader, "[Black"));
            String moves = getLineWithVar(reader, "1.");
            return new GameRecord(whiteName, blackName, moves);
        }
    }

    static String getLineWithVar(BufferedReader reader, String prefix) throws ReadGameError
    {
        String line = new String();
        while (true)
        {
            try
            {
                line = reader.readLine();
            }
            catch (IOException exc)
            {
                System.out.println("Something wrong reading file: " + exc);
            }
            if (line == null)
            {
                throw new ReadGameError();
            }
            if (line.startsWith(prefix))
            {
                return line;
            }
        }
    }

    static String getValue(String line) throws ReadGameError
    {
        int from = line.indexOf("\"");
        int to = line.lastIndexOf("\"");
        int size = line.length() - 1;
        if (to < from || from > size || to > size || to < 0 || from < 0)
        {
            throw new ReadGameError();
        }
        try
        {
            return line.substring(from + 1, to);
        }
        catch (StringIndexOutOfBoundsException exc)
        {
            System.out.println("error getting value: " + exc);
            return "none";
        }
    }

    static final class GameRecord
    {
        final String whiteName;
        final String blackName;
        final String moves;

        GameRecord(String whiteName, String blackName, String moves)
        {
            this.whiteName = whiteName;
            this.blackName = blackName;
            this.moves = moves;
        }
    }
}
