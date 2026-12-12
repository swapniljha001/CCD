package jchess;

import java.util.Arrays;
import java.util.List;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class PromotionPolicyTest
{
    @Test
    public void exposesTheFourNormalPromotionChoices()
    {
        List<String> choices = PromotionPolicy.allowedChoices();

        assertEquals(Arrays.asList("Queen", "Rook", "Bishop", "Knight"), choices);
    }

    @Test
    public void acceptsEachNormalPromotionChoice()
    {
        assertTrue(PromotionPolicy.isAllowed("Queen"));
        assertTrue(PromotionPolicy.isAllowed("Rook"));
        assertTrue(PromotionPolicy.isAllowed("Bishop"));
        assertTrue(PromotionPolicy.isAllowed("Knight"));
    }

    @Test
    public void rejectsInvalidPromotionChoices()
    {
        assertFalse(PromotionPolicy.isAllowed("King"));
        assertFalse(PromotionPolicy.isAllowed("Pawn"));
        assertFalse(PromotionPolicy.isAllowed(null));
        assertFalse(PromotionPolicy.isAllowed(""));

        assertThrows(IllegalArgumentException.class,
                () -> PromotionPolicy.validateChoice("King"));
    }
}
