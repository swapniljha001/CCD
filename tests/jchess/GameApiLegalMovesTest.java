package jchess;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Story S17 (#31): the page asks the service which moves the player to move may play.
 * Every test here also guards the game itself, because reading the list must never change it.
 */
public class GameApiLegalMovesTest
{
    private static final Pattern MOVE = Pattern.compile(
            "\\{\"from\":\\{\"region\":(\\d+),\"file\":(\\d+),\"rank\":(\\d+)\\},"
            + "\"to\":\\{\"region\":(\\d+),\"file\":(\\d+),\"rank\":(\\d+)\\}\\}");
    private static final Pattern CELL = Pattern.compile(
            "\\{\"region\":(\\d+),\"file\":(\\d+),\"rank\":(\\d+),\"piece\":(null|\"[^\"]*\"),"
            + "\"owner\":(null|\"[^\"]*\")\\}");

    private GameApi api;
    private String base;

    @Before
    public void start() throws IOException
    {
        api = new GameApi(() -> new GameService(new Random()
        {
            @Override
            public int nextInt(int bound)
            {
                return 0;
            }
        }));
        api.start(0);
        base = "http://127.0.0.1:" + api.port();
    }

    @After
    public void stop()
    {
        api.stop();
    }

    @Test
    public void unknownGameGivesHttp404() throws IOException
    {
        assertEquals("404", call("GET", "/games/99/moves", null)[0]);
    }

    @Test
    public void everyListedMoveStartsOnAPieceOfThePlayerToMove() throws IOException
    {
        int id = newGame();
        List<int[]> moves = movesOf(id);
        assertFalse("the player to move has at least one legal move", moves.isEmpty());
        String state = call("GET", "/games/" + id, null)[1];
        for (int[] m : moves)
        {
            assertEquals("a listed move must start on a piece of the player to move",
                    "white", ownerAt(state, m[0], m[1], m[2]));
        }
    }

    @Test
    public void everyListedMoveIsAcceptedByTheMoveEndpoint() throws IOException
    {
        int id = newGame();
        List<int[]> moves = movesOf(id);
        assertFalse(moves.isEmpty());
        for (int[] m : moves)
        {
            int fresh = newGame();
            String[] answer = call("POST", "/games/" + fresh + "/moves", move(m));
            assertEquals("a listed move was rejected: " + move(m) + " " + answer[1], "200", answer[0]);
        }
    }

    @Test
    public void movesTheServiceWouldRejectAreNotListed() throws IOException
    {
        int id = newGame();
        List<int[]> moves = movesOf(id);
        String state = call("GET", "/games/" + id, null)[1];
        assertFalse("an empty square has no moves", containsFrom(moves, 0, 4, 2));
        assertFalse("a piece of another player has no moves in this turn",
                containsFrom(moves, 2, 0, 0));
        for (int[] m : moves)
        {
            assertNotEquals("a piece never captures its own side: " + move(m),
                    "white", ownerAt(state, m[3], m[4], m[5]));
        }
    }

    @Test
    public void readingTheMovesChangesNothing() throws IOException
    {
        int id = newGame();
        String stateBefore = call("GET", "/games/" + id, null)[1];
        String movesBefore = call("GET", "/games/" + id + "/moves", null)[1];
        for (int i = 0; i < 5; i++)
        {
            assertEquals("the same position must always give the same list",
                    movesBefore, call("GET", "/games/" + id + "/moves", null)[1]);
        }
        assertEquals("turn, status, winner and all 96 cells must be untouched",
                stateBefore, call("GET", "/games/" + id, null)[1]);
    }

    @Test
    public void theExistingEndpointsKeepTheirShape() throws IOException
    {
        int id = newGame();
        String state = call("GET", "/games/" + id, null)[1];
        assertTrue(state.contains("\"turn\""));
        assertTrue(state.contains("\"status\""));
        assertTrue(state.contains("\"winner\""));
        assertTrue(state.contains("\"cells\""));

        String list = call("GET", "/games/" + id + "/moves", null)[1];
        assertTrue("the list answers with one moves field", list.startsWith("{\"moves\":["));
        assertTrue(list.endsWith("]}"));

        String moved = call("POST", "/games/" + id + "/moves", move(movesOf(id).get(0)))[1];
        assertTrue("playing a move still answers with the whole state", moved.contains("\"cells\""));
    }

    private int newGame() throws IOException
    {
        String[] answer = call("POST", "/games", null);
        assertEquals("201", answer[0]);
        Matcher m = Pattern.compile("\"id\":(\\d+)").matcher(answer[1]);
        assertTrue("creating a game must answer with its id", m.find());
        return Integer.parseInt(m.group(1));
    }

    private List<int[]> movesOf(int id) throws IOException
    {
        return parseMoves(call("GET", "/games/" + id + "/moves", null)[1]);
    }

    private static List<int[]> parseMoves(String json)
    {
        List<int[]> moves = new ArrayList<int[]>();
        Matcher m = MOVE.matcher(json);
        while (m.find())
        {
            moves.add(new int[] {Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)),
                    Integer.parseInt(m.group(3)), Integer.parseInt(m.group(4)),
                    Integer.parseInt(m.group(5)), Integer.parseInt(m.group(6))});
        }
        return moves;
    }

    private static boolean containsFrom(List<int[]> moves, int region, int file, int rank)
    {
        for (int[] m : moves)
        {
            if (m[0] == region && m[1] == file && m[2] == rank)
            {
                return true;
            }
        }
        return false;
    }

    private static String ownerAt(String state, int region, int file, int rank)
    {
        Matcher m = CELL.matcher(state);
        while (m.find())
        {
            if (Integer.parseInt(m.group(1)) == region && Integer.parseInt(m.group(2)) == file
                    && Integer.parseInt(m.group(3)) == rank)
            {
                String owner = m.group(5);
                return owner.equals("null") ? null : owner.substring(1, owner.length() - 1);
            }
        }
        throw new AssertionError("no such cell: " + region + "," + file + "," + rank);
    }

    private static String move(int[] m)
    {
        return "{\"fromRegion\":" + m[0] + ",\"fromFile\":" + m[1] + ",\"fromRank\":" + m[2]
                + ",\"toRegion\":" + m[3] + ",\"toFile\":" + m[4] + ",\"toRank\":" + m[5] + "}";
    }

    private String[] call(String method, String path, String body) throws IOException
    {
        HttpURLConnection c = (HttpURLConnection) new URL(base + path).openConnection();
        c.setRequestMethod(method);
        if (body != null)
        {
            c.setDoOutput(true);
            try (OutputStream os = c.getOutputStream())
            {
                os.write(body.getBytes(StandardCharsets.UTF_8));
            }
        }
        int status = c.getResponseCode();
        InputStream in = status >= 400 ? c.getErrorStream() : c.getInputStream();
        StringBuilder sb = new StringBuilder();
        byte[] buf = new byte[1024];
        int n;
        while ((n = in.read(buf)) > 0)
        {
            sb.append(new String(buf, 0, n, StandardCharsets.UTF_8));
        }
        return new String[] {String.valueOf(status), sb.toString()};
    }
}
