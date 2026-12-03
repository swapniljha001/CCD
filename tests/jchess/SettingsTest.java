package jchess;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SettingsTest
{
    @Test
    public void settingAndClearingTimeLimitKeepsRelatedValuesConsistent()
    {
        Settings settings = new Settings();

        assertFalse(settings.isTimeLimitSet());
        assertEquals(0, settings.getTimeForGame());

        settings.setTimeLimit(600);

        assertTrue(settings.isTimeLimitSet());
        assertEquals(600, settings.getTimeForGame());

        settings.clearTimeLimit();

        assertFalse(settings.isTimeLimitSet());
        assertEquals(0, settings.getTimeForGame());
    }
}
