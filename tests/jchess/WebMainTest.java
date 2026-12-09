package jchess;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import org.junit.Test;

import static org.junit.Assert.*;

public class WebMainTest
{
    @Test
    public void startedServerAnswersAndNoWindowIsNeeded() throws IOException
    {
        GameApi api = WebMain.start(0);
        try
        {
            HttpURLConnection c = (HttpURLConnection) new URL("http://127.0.0.1:" + api.port() + "/games")
                    .openConnection();
            c.setRequestMethod("POST");
            assertEquals(201, c.getResponseCode());
        }
        finally
        {
            api.stop();
        }
    }

    @Test
    public void portComesFromTheFirstArgumentOrDefaultsTo8080()
    {
        assertEquals(9000, WebMain.portFrom(new String[] {"9000"}));
        assertEquals(8080, WebMain.portFrom(new String[0]));
    }
}
