package jchess;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.StringReader;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * Verifies the game-file service in isolation and through real temporary files.
 */
public class GameFileServiceTest
{
    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void extractsValueFromQuotedHeader()
            throws ReadGameError
    {
        assertEquals("White Player", GameFileService.getValue("[White \"White Player\"]"));
    }

    @Test
    public void rejectsHeaderWithoutQuotedValue()
    {
        assertThrows(ReadGameError.class, () -> GameFileService.getValue("[White White Player]"));
    }

    @Test
    public void findsLineWithRequestedPrefix()
            throws ReadGameError
    {
        BufferedReader reader = new BufferedReader(
                new StringReader("[Event \"Game\"]\n[White \"Player\"]\n"));

        assertEquals("[White \"Player\"]", GameFileService.getLineWithVar(reader, "[White"));
    }

    @Test
    public void savingAndLoadingFilePreservesNamesAndMoves()
            throws IOException, ReadGameError
    {
        File gameFile = temporaryFolder.newFile("saved-game.pgn");
        String moves = "1. e4 e5 2. Nf3 Nc6 ";

        // Exercise both disk writing and parsing together, not just either method alone.
        GameFileService.save(gameFile, "White Player", "Black Player", moves);
        GameFileService.GameRecord loadedGame = GameFileService.load(gameFile);

        assertEquals("White Player", loadedGame.whiteName);
        assertEquals("Black Player", loadedGame.blackName);
        assertEquals(moves, loadedGame.moves);

        try (BufferedReader reader = new BufferedReader(new FileReader(gameFile)))
        {
            assertEquals("[Event \"Game\"]", reader.readLine());
            assertTrue(reader.readLine().startsWith("[Date \""));
            assertEquals("[White \"White Player\"]", reader.readLine());
            assertEquals("[Black \"Black Player\"]", reader.readLine());
        }
    }

    @Test
    public void loadingFileWithoutRequiredHeaderRejectsIt()
            throws IOException
    {
        File gameFile = temporaryFolder.newFile("incomplete-game.pgn");
        GameFileService.save(gameFile, "White Player", "Black Player", "1. e4 e5 ");
        String contents = new String(java.nio.file.Files.readAllBytes(gameFile.toPath()), "UTF-8");
        java.nio.file.Files.write(gameFile.toPath(),
                contents.replace("[Black \"Black Player\"]\n", "").getBytes("UTF-8"));

        assertThrows(ReadGameError.class, () -> GameFileService.load(gameFile));
    }
}
