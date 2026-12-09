package jchess;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests GameApi with a mocked GameService. GameApi gets its games from a supplier, so the test
 * hands it a fake game and checks only what the web layer does: the HTTP answers and the calls
 * it passes on. No chess rules run here.
 */
public class GameApiMockTest
{
    private GameService service;
    private GameApi api;
    private String base;

    @Before
    public void start() throws IOException
    {
        service = mock(GameService.class);
        api = new GameApi(() -> service);
        api.start(0);
        base = "http://127.0.0.1:" + api.port();
    }

    @After
    public void stop()
    {
        api.stop();
    }

    @Test
    public void moveRequestIsPassedToTheServiceWithTheSameNumbers() throws IOException
    {
        when(service.state()).thenReturn(new GameService.State("BLACK", "playing", null, new ArrayList<GameService.Cell>()));
        call("POST", "/games", null);

        String[] answer = call("POST", "/games/1/moves",
                "{\"fromRegion\":0,\"fromFile\":1,\"fromRank\":1,\"toRegion\":0,\"toFile\":1,\"toRank\":2}");

        assertEquals("200", answer[0]);
        verify(service).move(0, 1, 1, 0, 1, 2);
    }

    @Test
    public void reasonFromTheServiceIsShownWithStatus400() throws IOException
    {
        doThrow(new IllegalArgumentException("This piece cannot move there"))
                .when(service).move(anyInt(), anyInt(), anyInt(), anyInt(), anyInt(), anyInt());
        call("POST", "/games", null);

        String[] answer = call("POST", "/games/1/moves",
                "{\"fromRegion\":0,\"fromFile\":0,\"fromRank\":0,\"toRegion\":0,\"toFile\":0,\"toRank\":5}");

        assertEquals("400", answer[0]);
        assertTrue(answer[1].contains("This piece cannot move there"));
    }

    @Test
    public void unexpectedFailureGivesStatus500WithoutDetails() throws IOException
    {
        when(service.state()).thenThrow(new IllegalStateException("secret internal detail"));
        call("POST", "/games", null);

        String[] answer = call("GET", "/games/1", null);

        assertEquals("500", answer[0]);
        assertFalse(answer[1].contains("secret internal detail"));
    }

    @Test
    public void stateIsReadFromTheServiceAndMoveIsNotCalledByARead() throws IOException
    {
        when(service.state()).thenReturn(new GameService.State("WHITE", "playing", null, new ArrayList<GameService.Cell>()));
        call("POST", "/games", null);

        String[] answer = call("GET", "/games/1", null);

        assertEquals("200", answer[0]);
        assertTrue(answer[1].contains("\"turn\":\"WHITE\""));
        verify(service, never()).move(anyInt(), anyInt(), anyInt(), anyInt(), anyInt(), anyInt());
    }

    private String[] call(String method, String path, String body) throws IOException
    {
        HttpURLConnection c = (HttpURLConnection) new URL(base + path).openConnection();
        c.setRequestMethod(method);
        if (body != null)
        {
            c.setDoOutput(true);
            OutputStream out = c.getOutputStream();
            out.write(body.getBytes(StandardCharsets.UTF_8));
            out.close();
        }
        int status = c.getResponseCode();
        InputStream in = status >= 400 ? c.getErrorStream() : c.getInputStream();
        StringBuilder text = new StringBuilder();
        int b;
        while ((b = in.read()) != -1)
        {
            text.append((char) b);
        }
        in.close();
        return new String[] {String.valueOf(status), text.toString()};
    }
}
