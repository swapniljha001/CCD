package jchess;

import com.google.inject.AbstractModule;
import com.google.inject.Provides;
import com.google.inject.Provider;

import java.util.Random;
import java.util.function.Supplier;

/**
 * The bindings of the web app, all in one place.
 *
 * Guice builds the object graph from this module: a Game for each game, a GameService around
 * that game, and the Supplier of GameService that GameApi asks for whenever the page starts a
 * new game. Nothing on this path calls "new GameService" or "new Game" itself any more.
 */
public class AppModule extends AbstractModule
{
    /**
     * One fresh three-player board. Deliberately unscoped: every new game needs its own board,
     * so every injection builds a new one.
     * @return a new three-player game
     */
    @Provides
    Game provideGame()
    {
        return new Game(BoardTopology.THREE_PLAYER, new Random());
    }

    /**
     * GameApi asks for a factory, not for one game, because every POST /games starts a new one.
     * This binds that factory to the injector, so each call gets a freshly wired GameService.
     * @param services the injector's provider for GameService
     * @return a supplier that makes one wired game per call
     */
    @Provides
    Supplier<GameService> provideGameFactory(Provider<GameService> services)
    {
        return services::get;
    }
}
