package jchess;

import com.google.inject.Guice;
import com.google.inject.Injector;

/**
 * Builds the injector once, at class load, and hands out the root object of the web app.
 *
 * This is the only place that knows about Guice besides AppModule: the rest of the code only
 * sees constructor parameters.
 */
public final class Container
{
    private static final Injector INJECTOR = Guice.createInjector(new AppModule());

    private Container()
    {
    }

    /**
     * The web layer, wired by the injector.
     * @return a GameApi whose games are made by AppModule
     */
    public static GameApi gameApi()
    {
        return INJECTOR.getInstance(GameApi.class);
    }
}
