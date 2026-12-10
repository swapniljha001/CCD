# C4 model - Galahad three-player chess

Drawn from the code on `DEV` at commit `f35d5197` (the merge of MR !22, 10 December 2026), not from a textbook template.

Every box in these diagrams exists in this repository. Where something the milestone slide implies does not exist, it is listed at the end under "What the code does not have" instead of being drawn as if it did.

The diagrams are Mermaid C4 sources, kept below in this page so they stay reviewable as text, and rendered to PNG in `images/` so they can go into a slide or a document without a Mermaid renderer.

## C1 - System context

![C1 system context](images/c1_system_context.png)

**Say this:** The whole thing is one web application for three players: it draws the board, holds the rules and keeps the running game in memory. A player only needs a browser. The only outside system is the university GitLab, which hosts the code and builds the jar; nothing else is called at runtime, there is no database and no third-party service.

```mermaid
C4Context
    Person(player, "Player (one of three)", "Opens the page in a browser, clicks two squares per move. Three people share one board in one browser.")
    System(chess, "Galahad three-player chess", "A web chess application for three players: draws the 96-square board, holds the rules, keeps the game in memory while it runs.")
    Person(dev, "Team developer", "Works on the code, runs the build and the tests, opens merge requests.")
    System_Ext(gitlab, "OVGU GitLab (code.ovgu.de)", "Hosts the repository and the CI pipeline that builds the jar.")

    Rel(player, chess, "Plays moves", "HTTP :8080")
    Rel(dev, chess, "Runs it locally", "docker compose up")
    Rel(dev, gitlab, "Pushes commits, opens MRs", "git over HTTPS")
    Rel(gitlab, chess, "Builds the jar it runs", "Maven in CI")

    UpdateRelStyle(player, chess, $offsetY="-50")
    UpdateRelStyle(dev, chess, $offsetY="10", $offsetX="-140")
    UpdateRelStyle(dev, gitlab, $offsetY="10", $offsetX="20")
    UpdateRelStyle(gitlab, chess, $offsetY="-40", $offsetX="140")
    UpdateLayoutConfig($c4ShapeInRow="1", $c4BoundaryInRow="1")
```

## C2 - Containers

![C2 containers](images/c2_container.png)

**Say this:** At deployment there are two containers on one host. nginx serves the static page and forwards every `/games` call to the Java app, so the page and the service share one origin and no CORS handling is needed. The Java container is one JVM that holds both the HTTP service and the game engine, and the game state lives only in that process.

```mermaid
C4Container
    Person(player, "Player", "One browser, three players taking turns.")

    Container_Boundary(host, "One host, one origin: http://localhost:8080") {
        Container(web, "Web container", "nginx:alpine", "Serves the static page from web/ and forwards every /games call to the app container. Same origin, so no CORS headers are needed.")
        Container(app, "App container", "Java 21, MyOpenChess-standalone.jar", "Headless HTTP service plus the three-player engine, both in one JVM. Game state lives in memory only.")
    }

    Rel(player, web, "Opens the page, clicks squares", "HTTP :8080")
    Rel(web, app, "Proxies game calls", "HTTP/JSON: POST /games, GET /games/{id}, POST /games/{id}/moves")

    UpdateRelStyle(player, web, $offsetY="-60", $offsetX="60")
    UpdateRelStyle(web, app, $offsetY="0", $offsetX="160")
    UpdateLayoutConfig($c4ShapeInRow="1", $c4BoundaryInRow="1")
```

## C3 - Components in the app container (service path)

![C3a service](images/c3a_service.png)

**Say this:** A request comes in at `GameApi`, which is the only HTTP surface and holds the map of running games. It hands the move to `GameService`, which knows whose turn it is and rejects anything illegal with a reason. `Game` applies the rules, `Moves` decides what is legal, and `Chessboard` holds the pieces. The dependency direction is one way: web entry, then service, then rules, then board.

```mermaid
C4Component
    Container_Boundary(app, "App container - one JVM, jchess package") {
        Component(webmain, "WebMain", "main class", "Reads the port, binds JCHESS_HOST, starts the server.")
        Component(gameapi, "GameApi", "com.sun.net.httpserver", "The only HTTP surface and the map of running games.")
        Component(gameservice, "GameService", "Java", "One game. Checks the turn, rejects illegal moves, returns 96 cells.")
        Component(game, "Game", "Java", "The rules: turn order, check, resignation, winner. Applies the move to the squares.")
        Component(moves, "Moves", "Java", "Legal move generation and history.")
        Component(chessboard, "Chessboard", "Java", "Holds the pieces on the squares.")
    }

    Rel(webmain, gameapi, "Starts")
    Rel(gameapi, gameservice, "move(), state()")
    Rel(gameservice, game, "Plays the move")
    Rel(game, moves, "Validates the move")
    Rel(moves, chessboard, "Asks for the piece")

    UpdateLayoutConfig($c4ShapeInRow="1", $c4BoundaryInRow="1")
```

## C3 - Components in the app container (board model and storage)

![C3b model](images/c3b_model.png)

**Say this:** `BoardTopology` is the piece that makes three-player chess work: it owns the region, file and rank coordinates and knows how a move crosses the seam into the next region. `BoardSetup` places the starting pieces, `Square` holds at most one piece, and the piece classes ask the topology where they may go. `GameFileService` is the only part that writes to disk, used for save and load.

```mermaid
C4Component
    Container_Boundary(model, "Board model and storage - jchess package") {
        Component(topology, "BoardTopology", "Java", "Region, file, rank. Knows movement across the seams.")
        Component(setup, "BoardSetup", "Java", "The starting layout of the three regions.")
        Component(square, "Square", "Java", "One of the 96 cells, with an optional piece.")
        Component(pieces, "Piece subclasses", "Java", "Pawn, Rook, Knight, Bishop, Queen, King. Each asks BoardTopology where it may go.")
        Component(files, "GameFileService", "Java", "Saves and loads a game to a file.")
        Component(settings, "Settings", "Java", "The three players and their colours.")
    }

    Rel(setup, topology, "Uses the coordinates")
    Rel(square, pieces, "Holds one")
    Rel(files, settings, "Writes and reads the players")

    UpdateRelStyle(setup, topology, $offsetY="0", $offsetX="130")
    UpdateRelStyle(square, pieces, $offsetY="0", $offsetX="120")
    UpdateRelStyle(files, settings, $offsetY="0", $offsetX="130")
    UpdateLayoutConfig($c4ShapeInRow="1", $c4BoundaryInRow="1")
```

## C3 - Components in the browser page

![C3 page](images/c3c_page.png)

**Say this:** The page is plain HTML, CSS and JavaScript with no framework. `app.js` is the glue: first click picks a piece, second click sends the move, and it shows whose turn it is and why a move was refused. `api.js` is the only file that knows the service and the three endpoints. `board.js` only draws, and knows no rules. `mock-api.js` is a fake service for trying the page with `?mock=1`.

```mermaid
C4Component
    Container_Boundary(page, "Browser page - plain HTML, CSS and JavaScript, no framework") {
        Component(index, "index.html", "HTML", "The page: a board element, a status line, a message line, a New game button.")
        Component(appjs, "app.js", "JavaScript", "Glue: picks a piece on the first click, sends the move on the second, shows the turn and the refusal reason. Draws through board.js.")
        Component(boardjs, "board.js", "JavaScript", "Draws three blocks of 8x4 squares, each turned 120 degrees. Knows no rules. Called by app.js.")
        Component(apijs, "api.js", "JavaScript", "The only part that knows the service: POST /games, GET /games/{id}, POST /games/{id}/moves.")
        Component(mockjs, "mock-api.js", "JavaScript", "Optional fake service for ?mock=1. Checks turn order only, not chess rules. Called by app.js.")
    }

    Rel(index, appjs, "Loads")
    Rel(appjs, apijs, "newGame, getState, move")

    UpdateRelStyle(index, appjs, $offsetY="0", $offsetX="80")
    UpdateRelStyle(appjs, apijs, $offsetY="0", $offsetX="180")
    UpdateLayoutConfig($c4ShapeInRow="2", $c4BoundaryInRow="1")
```

## What the code does not have (checked, not assumed)

1. **No microservice split.** Exercise 5 asks for a microservice architecture; the code is one Java process that serves JSON and holds the rules. Two containers is a deployment shape, not a set of services. Say "one service, two containers" rather than "microservices".

2. **The page only works through nginx.** `GameApi` sends no CORS headers and serves no files: `GET /` and `GET /index.html` are 404 on the service itself. Same-origin access exists only through the nginx proxy added by MR !22. Without docker compose, the page runs only against the mock.

3. **No check information over HTTP.** The page can print "In check", but `GameApi` sends only `turn`, `status`, `winner` and `cells`, so that display can never appear. The engine knows about check; the API does not expose it.

4. **The packaged jar still starts the desktop app.** The jar's main class is `jchess.JChessApp`; the web server is `jchess.WebMain`, started explicitly by the Dockerfile. The web application is real, but it is not the jar's default entry point.

5. **Not implemented, and not required for Milestone 1:** three-player pawn promotion, draw rules, army transfer. They are listed as deferred in `docs/Milestone 2.md`, and the milestone slide says "Extra pieces and rules not mandatory yet".

## Note on rendering

GitLab renders Mermaid in Markdown, but its Mermaid build may not include the C4 diagram types. If a block below a diagram shows as plain code or stays empty on the merge request page, the PNG in `images/` is the copy to trust: it was rendered from these sources and checked by eye.
