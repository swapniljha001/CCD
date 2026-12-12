# S10: Run the whole app with one command (Docker)

Goal: one command starts the chess service and the browser page together:

    docker compose up --build

Then open http://localhost:8080 in a browser. Stop with Ctrl+C (or `docker compose down`).

## The pieces (one file each, all new, nothing existing changed)

| File | What it is |
| --- | --- |
| `Dockerfile` | Recipe to build the Java game service into a container image. |
| `.dockerignore` | Keeps junk (`target/`, `.git/`) out of the Docker build. |
| `docker-compose.yml` | Starts both containers together with one command. |
| `web/nginx.conf` | Tells the web container how to serve the page and forward API calls. |

## Words to know

- **Image**: a packaged app (code + runtime), like a zip the computer can run.
- **Container**: a running image. Our app runs as two containers that talk to each other.
- **Docker Compose**: a tool that starts several containers from one `docker-compose.yml` file.
- **Service** (compose sense): one entry under `services:` in the yml. We have two: `app` and `web`.
- **Port**: a numbered door a program listens on. The Java service listens on 8080 inside Docker.
- **Volume**: a folder shared from the laptop into a container. We share `web/` into nginx.
- **Proxy**: nginx answers the browser and passes `/games` calls through to the Java service.
- **Origin**: the address a page comes from. Page and API share one origin here, so the browser allows the calls and we need no CORS headers.

## How it fits together

```
browser --> http://localhost:8080 --> [web container: nginx]
                                         |  /            -> static files from web/ (the page)
                                         |  /games/...   -> forwarded to [app container: Java service on 8080]
```

Both containers are on one private Docker network that Compose makes automatically.
Inside that network the name `app` means the app container, so nginx can call `http://app:8080`.

## Setup in numbered batches

Batch 1 - prerequisites (once):
1. Install Docker Desktop and start it.
2. In Docker Desktop settings, turn "Resource Saver" OFF, so the containers do not fall asleep.

Batch 2 - build and start:
3. Open a terminal in the repo folder (the folder with `docker-compose.yml`).
4. Run `docker compose up --build`. The first build takes a few minutes (it downloads Maven and the base images).
5. Wait for the line that the chess server is listening.

Batch 3 - play:
6. Open http://localhost:8080. The page loads, starts a new game and shows the board.
7. Click one of the highlighted player's pieces, then a target square. Illegal moves show the reason from the service.

Batch 4 - stop and clean:
8. Ctrl+C in the terminal, or `docker compose down`.

## What each file says, line by line

### Dockerfile (two stages)
- Stage 1 `build`: starts from a Maven image, copies `pom.xml`, the sources and the tests, and runs `mvn clean package` with `-DskipTests`. Result: `MyOpenChess-standalone.jar` (the jar with all libraries inside). The tests run in CI, not in the image build.
- Stage 2 `run`: starts from a small Java-runtime-only image, copies only the jar, exposes port 8080, and starts `jchess.WebMain` (the headless server from S5).
- `ENV JCHESS_HOST=0.0.0.0`: inside Docker the game server must listen on every network card, otherwise the web container cannot reach it (that was the 502 Bad Gateway). Without this variable, for example in IntelliJ, the server still listens only on localhost, exactly as before.
- Why two stages: the build tools stay out of the final image, so the image we run is small.

### .dockerignore
- `target/` and `.git/` are not sent into the build. Keeps builds fast and repeatable.

### docker-compose.yml
- `services.app`: built from our Dockerfile. `expose: 8080` means only the other container can reach it; it is not visible from the laptop directly.
- `services.web`: uses the ready-made `nginx:alpine` image (no build needed). `ports: 8080:80` maps laptop port 8080 to the container's port 80. Two volumes: the page files and the nginx config. `depends_on: app` starts the service first.

### web/nginx.conf
- `listen 80`: nginx answers inside the container on port 80.
- `root /usr/share/nginx/html`: the page files (mounted from `web/`).
- `location /games`: every call starting with `/games` is forwarded to `http://app:8080`, the Java service.

## Test record (what was verified before this document)

1. `mvn clean package` builds the jar; `java -cp MyOpenChess-standalone.jar jchess.WebMain <port>` starts the service (the shaded jar is required - plain `target/classes` misses libraries).
2. Service alone: POST /games creates a game (201), GET /games/{id} returns 96 cells, 48 pieces, the active player and the status. A legal pawn move is accepted, an illegal one is rejected with a reason (HTTP 400).
3. Page + service through one origin (the same layout the compose file creates): page files served, the page's own api.js created a game, read the board, played a legal move, and the turn rotated to the next player.
4. Note: the starting player is random (team rule D2).
