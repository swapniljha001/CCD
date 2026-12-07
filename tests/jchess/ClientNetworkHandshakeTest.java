package jchess;

import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import jchess.server.Connection_info;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ClientNetworkHandshakeTest
{
    private boolean originalPrintSetting;
    private Level originalClientLogLevel;

    @Before
    public void suppressExpectedClientRejectionLog()
    {
        originalPrintSetting = Client.isPrintEnable;
        Client.isPrintEnable = false;
        Logger logger = Logger.getLogger(Client.class.getName());
        originalClientLogLevel = logger.getLevel();
        logger.setLevel(Level.OFF);
    }

    @After
    public void restoreClientLogging()
    {
        Client.isPrintEnable = originalPrintSetting;
        Logger.getLogger(Client.class.getName()).setLevel(originalClientLogLevel);
    }

    @Test(timeout = 5000)
    public void successfulJoinSendsTheExpectedPlayerDetails() throws Exception
    {
        JoinResult result = joinWithResponse(Connection_info.all_is_ok);

        assertTrue(result.joined);
        assertEquals(42, result.request.tableId);
        assertTrue(result.request.asPlayer);
        assertEquals("Alice", result.request.nickname);
        assertEquals("hashed-password", result.request.password);
    }

    @Test(timeout = 5000)
    public void rejectedJoinReturnsFalse() throws Exception
    {
        JoinResult result = joinWithResponse(Connection_info.err_bad_password);

        assertFalse(result.joined);
        assertEquals(42, result.request.tableId);
        assertTrue(result.request.asPlayer);
    }

    private static JoinResult joinWithResponse(Connection_info response) throws Exception
    {
        try (ServerSocket server = new ServerSocket(0))
        {
            FutureTask<JoinRequest> requestTask = new FutureTask<JoinRequest>(() -> {
                try (Socket socket = server.accept())
                {
                    socket.setSoTimeout(3000);
                    ObjectInputStream input = new ObjectInputStream(socket.getInputStream());
                    ObjectOutputStream output = new ObjectOutputStream(socket.getOutputStream());
                    JoinRequest request = new JoinRequest(input.readInt(), input.readBoolean(),
                            input.readUTF(), input.readUTF());
                    output.writeInt(response.getValue());
                    output.flush();
                    return request;
                }
            });
            Thread serverThread = new Thread(requestTask, "client-network-handshake-test");
            serverThread.setDaemon(true);
            serverThread.start();

            Client client = new Client("127.0.0.1", server.getLocalPort());
            boolean joined;
            try
            {
                joined = client.join(42, true, "Alice", "hashed-password");
            }
            finally
            {
                if (client.s != null)
                {
                    client.s.close();
                }
            }

            return new JoinResult(joined, requestTask.get(3, TimeUnit.SECONDS));
        }
    }

    private static class JoinRequest
    {
        private final int tableId;
        private final boolean asPlayer;
        private final String nickname;
        private final String password;

        JoinRequest(int tableId, boolean asPlayer, String nickname, String password)
        {
            this.tableId = tableId;
            this.asPlayer = asPlayer;
            this.nickname = nickname;
            this.password = password;
        }
    }

    private static class JoinResult
    {
        private final boolean joined;
        private final JoinRequest request;

        JoinResult(boolean joined, JoinRequest request)
        {
            this.joined = joined;
            this.request = request;
        }
    }
}
