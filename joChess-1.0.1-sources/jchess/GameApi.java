package jchess;

import com.google.inject.Inject;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Plain HTTP front for GameService, using only the JDK web server.
 * POST /games creates a game, POST /games/{id}/moves plays a move, GET /games/{id} reads the state
 * and GET /games/{id}/moves lists the moves the player to move may play.
 */
public class GameApi
{
    private static final Pattern GAME_PATH = Pattern.compile("^/games/(\\d+)(/moves)?$");
    private static final Pattern NUMBER = Pattern.compile("\"%s\"\\s*:\\s*(\\d+)");

    private final Map<Integer, GameService> games = new ConcurrentHashMap<Integer, GameService>();
    private final AtomicInteger nextId = new AtomicInteger(1);
    private final Supplier<GameService> newGame;
    private HttpServer server;
    private String bindHost;

    /**
     * Creates the web layer. The supplier makes each new game, so the game is never built here:
     * the container in jchess.AppModule decides what a game is, and a test can hand in a fake.
     * @param newGame makes one fresh game for every POST /games
     */
    @Inject
    GameApi(Supplier<GameService> newGame)
    {
        this.newGame = newGame;
    }

    /**
     * Starts listening. Use port 0 to let the system pick a free port.
     * @param port the port to listen on
     * @throws IOException when the port cannot be opened
     */
    public void start(int port) throws IOException
    {
        bindHost = System.getenv().getOrDefault("JCHESS_HOST", "127.0.0.1");
        server = HttpServer.create(new InetSocketAddress(bindHost, port), 0);
        server.createContext("/", this::handle);
        server.start();
    }

    /**
     * Returns the port the server listens on. Call it after start.
     * @return the port number
     */
    public int port()
    {
        return server.getAddress().getPort();
    }

    /** Returns the address the server listens on, for example 127.0.0.1. */
    public String host()
    {
        return bindHost;
    }

    /** Stops the server at once. */
    public void stop()
    {
        server.stop(0);
    }

    private void handle(HttpExchange exchange) throws IOException
    {
        try
        {
            route(exchange);
        }
        catch (RuntimeException e)
        {
            send(exchange, 500, error("Server error"));
        }
    }

    private void route(HttpExchange exchange) throws IOException
    {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();
        if (method.equals("POST") && path.equals("/games"))
        {
            int id = nextId.getAndIncrement();
            games.put(id, newGame.get());
            send(exchange, 201, "{\"id\":" + id + "}");
            return;
        }
        Matcher m = GAME_PATH.matcher(path);
        if (!m.matches())
        {
            send(exchange, 404, error("Not found"));
            return;
        }
        GameService game = games.get(Integer.parseInt(m.group(1)));
        if (game == null)
        {
            send(exchange, 404, error("Unknown game"));
        }
        else if (m.group(2) == null && method.equals("GET"))
        {
            send(exchange, 200, toJson(game.state()));
        }
        else if (m.group(2) != null && method.equals("GET"))
        {
            send(exchange, 200, toMovesJson(game.legalMoves()));
        }
        else if (m.group(2) != null && method.equals("POST"))
        {
            playMove(exchange, game);
        }
        else
        {
            send(exchange, 405, error("Method not allowed"));
        }
    }

    private void playMove(HttpExchange exchange, GameService game) throws IOException
    {
        String body = read(exchange.getRequestBody());
        try
        {
            game.move(number(body, "fromRegion"), number(body, "fromFile"), number(body, "fromRank"),
                    number(body, "toRegion"), number(body, "toFile"), number(body, "toRank"));
        }
        catch (IllegalArgumentException e)
        {
            send(exchange, 400, error(e.getMessage()));
            return;
        }
        send(exchange, 200, toJson(game.state()));
    }

    private static int number(String json, String name)
    {
        Matcher m = Pattern.compile(String.format(NUMBER.pattern(), name)).matcher(json);
        if (!m.find())
        {
            throw new IllegalArgumentException("Missing number: " + name);
        }
        return Integer.parseInt(m.group(1));
    }

    static String toJson(GameService.State state)
    {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"turn\":\"").append(state.turn).append("\",\"status\":\"").append(state.status)
                .append("\",\"winner\":").append(state.winner == null ? "null" : "\"" + state.winner + "\"")
                .append(",\"cells\":[");
        boolean first = true;
        for (GameService.Cell c : state.cells)
        {
            if (!first)
            {
                sb.append(',');
            }
            first = false;
            sb.append("{\"region\":").append(c.region).append(",\"file\":").append(c.file)
                    .append(",\"rank\":").append(c.rank)
                    .append(",\"piece\":").append(c.piece == null ? "null" : "\"" + c.piece + "\"")
                    .append(",\"owner\":").append(c.owner == null ? "null" : "\"" + c.owner + "\"").append('}');
        }
        return sb.append("]}").toString();
    }

    static String toMovesJson(List<GameService.LegalMove> moves)
    {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"moves\":[");
        boolean first = true;
        for (GameService.LegalMove m : moves)
        {
            if (!first)
            {
                sb.append(',');
            }
            first = false;
            sb.append("{\"from\":{\"region\":").append(m.fromRegion)
                    .append(",\"file\":").append(m.fromFile)
                    .append(",\"rank\":").append(m.fromRank)
                    .append("},\"to\":{\"region\":").append(m.toRegion)
                    .append(",\"file\":").append(m.toFile)
                    .append(",\"rank\":").append(m.toRank).append("}}");
        }
        return sb.append("]}").toString();
    }

    private static String error(String reason)
    {
        return "{\"error\":\"" + reason.replace("\\", "\\\\").replace("\"", "\\\"") + "\"}";
    }

    private static String read(InputStream in) throws IOException
    {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[1024];
        int n;
        while ((n = in.read(buffer)) > 0)
        {
            out.write(buffer, 0, n);
        }
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }

    private static void send(HttpExchange exchange, int status, String json) throws IOException
    {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody())
        {
            os.write(bytes);
        }
    }
}

