package jchess;

import java.awt.Frame;
import java.awt.GraphicsEnvironment;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

import org.junit.Assume;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class PawnPromotionWindowTest
{
    @Test
    public void closeButtonIsConfiguredToDoNothing() throws Exception
    {
        // Swing windows need a display; skip on headless build machines.
        Assume.assumeFalse(GraphicsEnvironment.isHeadless());

        final int[] closeOperation = new int[1];

        // Create, read and dispose the Swing objects on the event dispatch thread.
        SwingUtilities.invokeAndWait(new Runnable()
        {
            @Override
            public void run()
            {
                Frame owner = new Frame();
                PawnPromotionWindow window = new PawnPromotionWindow(owner, "W");
                try
                {
                    closeOperation[0] = window.getDefaultCloseOperation();
                }
                finally
                {
                    window.dispose();
                    owner.dispose();
                }
            }
        });

        assertEquals(WindowConstants.DO_NOTHING_ON_CLOSE, closeOperation[0]);
    }
}