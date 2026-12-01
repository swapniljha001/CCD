package jchess;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Defines the pieces that may be selected when a pawn is promoted.
 */
public final class PromotionPolicy
{
    private static final List<String> ALLOWED_CHOICES =
            Collections.unmodifiableList(Arrays.asList("Queen", "Rook", "Bishop", "Knight"));

    private PromotionPolicy()
    {
    }

    public static List<String> allowedChoices()
    {
        return ALLOWED_CHOICES;
    }

    public static List<String> getAllowedChoices()
    {
        return ALLOWED_CHOICES;
    }

    public static boolean isAllowed(String choice)
    {
        return choice != null && ALLOWED_CHOICES.contains(choice);
    }

    public static boolean isValidChoice(String choice)
    {
        return isAllowed(choice);
    }

    public static boolean isAllowedChoice(String choice)
    {
        return isAllowed(choice);
    }

    public static void validateChoice(String choice)
    {
        if (!isAllowed(choice))
        {
            throw new IllegalArgumentException("Invalid promotion choice: " + choice);
        }
    }

    public static String requireValidChoice(String choice)
    {
        validateChoice(choice);
        return choice;
    }
}
