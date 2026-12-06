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
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.EnumSet;
import java.util.List;
import java.util.Properties;

/**
 * Reads and writes the game's text file format without creating or changing a game.
 */
final class GameFileService
{
    private static final String REGIONAL_FORMAT = "JChess three-player save v2";
    private static final String PRE_SEAM_FORMAT = "JChess three-player save v1";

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

    static void saveRegional(File file, List<Player> players, Player starter, BoardSetup setup,
            List<Move> timeline, int cursor) throws IOException
    {
        Properties data = new Properties();
        for (Player player : players)
        {
            data.setProperty("name." + player.homeRegion, player.name);
        }
        data.setProperty("starter", starter.color.name());
        data.setProperty("cursor", Integer.toString(cursor));
        List<BoardSetup.Placement> placements = setup.getPlacements();
        data.setProperty("pieces", Integer.toString(placements.size()));
        for (int i = 0; i < placements.size(); i++)
        {
            BoardSetup.Placement piece = placements.get(i);
            data.setProperty("piece." + i, piece.type.name() + "," + piece.side.name() + ","
                    + piece.region + "," + piece.x + "," + piece.y);
        }
        data.setProperty("actions", Integer.toString(timeline.size()));
        long legacyActions = timeline.stream().filter(action -> action.legacyRegionalRules).count();
        data.setProperty("legacyActions", Long.toString(legacyActions));
        for (int i = 0; i < timeline.size(); i++)
        {
            Move action = timeline.get(i);
            data.setProperty("action." + i, coordinates(action.getFrom()) + ";"
                    + (action.isStalemate() ? "stalemate" : coordinates(action.getTo())));
        }

        Path destination = file.toPath().toAbsolutePath();
        Path temporary = Files.createTempFile(destination.getParent(), ".jchess-", ".tmp");
        try
        {
            try (BufferedWriter writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8))
            {
                data.store(writer, REGIONAL_FORMAT);
            }
            try
            {
                Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            }
            catch (AtomicMoveNotSupportedException exc)
            {
                Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
            }
        }
        finally
        {
            Files.deleteIfExists(temporary);
        }
    }

    static RegionalGameRecord loadRegional(File file) throws IOException
    {
        Properties data = new Properties();
        try (BufferedReader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8))
        {
            String header = reader.readLine();
            boolean preSeamFormat = ("#" + PRE_SEAM_FORMAT).equals(header);
            if (!preSeamFormat && !("#" + REGIONAL_FORMAT).equals(header))
            {
                throw new IOException("Expected a three-player JChess save. Legacy two-player saves are unsupported here.");
            }
            data.load(reader);
            return readRegional(data, preSeamFormat);
        }
        catch (IllegalArgumentException exc)
        {
            throw new IOException("Invalid three-player save.", exc);
        }
    }

    private static RegionalGameRecord readRegional(Properties data, boolean preSeamFormat)
    {
        String[] names = {required(data, "name.0"), required(data, "name.1"), required(data, "name.2")};
        Player.colors starter = Player.colors.valueOf(required(data, "starter"));
        BoardSetup setup = BoardSetup.empty(BoardTopology.THREE_PLAYER);
        int pieces = count(data, "pieces");
        EnumSet<BoardSetup.Side> kings = EnumSet.noneOf(BoardSetup.Side.class);
        for (int i = 0; i < pieces; i++)
        {
            String[] fields = required(data, "piece." + i).split(",", -1);
            if (fields.length != 5)
            {
                throw new IllegalArgumentException("Invalid placement");
            }
            BoardSetup.Type type = BoardSetup.Type.valueOf(fields[0]);
            BoardSetup.Side side = BoardSetup.Side.valueOf(fields[1]);
            if (type == BoardSetup.Type.KING && !kings.add(side))
            {
                throw new IllegalArgumentException("Duplicate king");
            }
            setup.place(type, Integer.parseInt(fields[2]), Integer.parseInt(fields[3]), Integer.parseInt(fields[4]), side);
        }
        if (kings.size() < 2 || !kings.contains(BoardSetup.Side.values()[starter.ordinal()]))
        {
            throw new IllegalArgumentException("Invalid starting players");
        }
        List<SavedAction> actions = new ArrayList<>();
        int actionCount = count(data, "actions");
        for (int i = 0; i < actionCount; i++)
        {
            String[] fields = required(data, "action." + i).split(";", -1);
            if (fields.length != 2)
            {
                throw new IllegalArgumentException("Invalid action");
            }
            actions.add(new SavedAction(parseSquare(fields[0]), "stalemate".equals(fields[1]) ? null : parseSquare(fields[1])));
        }
        int cursor = count(data, "cursor");
        if (cursor > actionCount)
        {
            throw new IllegalArgumentException("Invalid action cursor");
        }
        int legacyActions = preSeamFormat ? actionCount : count(data, "legacyActions");
        if (legacyActions > actionCount)
        {
            throw new IllegalArgumentException("Invalid legacy action count");
        }
        return new RegionalGameRecord(names, starter, setup, actions, cursor, legacyActions);
    }

    private static String coordinates(Square square)
    {
        return square.getRegion() + "," + square.pozX + "," + square.pozY;
    }

    private static Square parseSquare(String value)
    {
        String[] parts = value.split(",", -1);
        if (parts.length != 3)
        {
            throw new IllegalArgumentException("Invalid coordinates");
        }
        int region = Integer.parseInt(parts[0]);
        int file = Integer.parseInt(parts[1]);
        int rank = Integer.parseInt(parts[2]);
        if (!BoardTopology.THREE_PLAYER.contains(region, file, rank))
        {
            throw new IllegalArgumentException("Coordinates outside the board");
        }
        return new Square(region, file, rank, null);
    }

    private static String required(Properties data, String key)
    {
        String value = data.getProperty(key);
        if (value == null)
        {
            throw new IllegalArgumentException("Missing " + key);
        }
        return value;
    }

    private static int count(Properties data, String key)
    {
        int value = Integer.parseInt(required(data, key));
        if (value < 0 || value > data.size())
        {
            throw new IllegalArgumentException("Invalid " + key);
        }
        return value;
    }

    static final class RegionalGameRecord
    {
        final String[] names;
        final Player.colors starter;
        final BoardSetup setup;
        final List<SavedAction> actions;
        final int cursor;
        final int legacyActions;

        RegionalGameRecord(String[] names, Player.colors starter, BoardSetup setup, List<SavedAction> actions,
                int cursor, int legacyActions)
        {
            this.names = names;
            this.starter = starter;
            this.setup = setup;
            this.actions = actions;
            this.cursor = cursor;
            this.legacyActions = legacyActions;
        }
    }

    static final class SavedAction
    {
        final Square from;
        final Square to;

        SavedAction(Square from, Square to)
        {
            this.from = from;
            this.to = to;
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
