package jchess;

import java.io.IOException;

/**
 * Starts the game server without any window. Run: java -cp target/classes jchess.WebMain [port]
 */
public final class WebMain
{
    static final int DEFAULT_PORT = 8080;

    private WebMain()
    {
    }

    /**
     * Starts the server on the given port. Port 0 lets the system pick a free port.
     * The web layer comes from the container, so nothing here builds its own GameApi.
     */
    static GameApi start(int port) throws IOException
    {
        GameApi api = Container.gameApi();
        api.start(port);
        return api;
    }

    static int portFrom(String[] args)
    {
        return args.length > 0 ? Integer.parseInt(args[0]) : DEFAULT_PORT;
    }

    /**
     * Starts the server. The optional first argument is the port.
     * @param args command line arguments
     * @throws IOException when the port cannot be opened
     */
    public static void main(String[] args) throws IOException
    {
        GameApi api = start(portFrom(args));
        System.out.println("Three-player chess server on http://" + api.host() + ":" + api.port());
    }
}
