package jchess;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Random;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

public class GameApiTest
{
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
    public void createReadAndPlayOneLegalMove() throws IOException
    {
        String created = call("POST", "/games", null)[1];
        assertTrue(created.contains("\"id\":1"));

        String state = call("GET", "/games/1", null)[1];
        assertTrue(state.contains("\"status\":\"playing\""));

        String moved = call("POST", "/games/1/moves", move(0, 0, 1, 0, 0, 3))[1];
        assertTrue(moved.contains("\"cells\""));
    }

    @Test
    public void illegalMoveGivesHttp400WithAReason() throws IOException
    {
        call("POST", "/games", null);

        String[] answer = call("POST", "/games/1/moves", move(0, 0, 1, 0, 0, 6));

        assertEquals("400", answer[0]);
        assertTrue(answer[1].contains("\"error\""));
    }

    @Test
    public void unknownGameGivesHttp404() throws IOException
    {
        assertEquals("404", call("GET", "/games/99", null)[0]);
    }

    private static String move(int fr, int ff, int fk, int tr, int tf, int tk)
    {
        return "{\"fromRegion\":" + fr + ",\"fromFile\":" + ff + ",\"fromRank\":" + fk
                + ",\"toRegion\":" + tr + ",\"toFile\":" + tf + ",\"toRank\":" + tk + "}";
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
