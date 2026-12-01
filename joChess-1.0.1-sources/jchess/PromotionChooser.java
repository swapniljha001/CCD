package jchess;

import java.util.List;

/**
 * Allows a player to select a promoted piece without coupling the rules to UI.
 */
public interface PromotionChooser
{
    String choose(List<String> allowedChoices);
}
