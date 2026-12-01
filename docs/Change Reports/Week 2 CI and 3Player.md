# Week 2: CI, Build Setup, IDE Familiarization, and Three-Player Design

## 1. Composition and inheritance

The team studied composition (HAS-A) and inheritance (IS-A), especially for
deciding whether a chess feature should be owned by an existing object or
extracted as a separate object. This established a preference for small,
cohesive objects that receive the dependencies they need instead of creating
deep inheritance hierarchies.

The principle is also relevant to the new design: the board should own square
and piece placement, while a game or player object owns turn and session
state. It does not by itself change the existing implementation.

## 2. Maven build server and executable JAR

A root [`pom.xml`](../../pom.xml) was added to build the existing Java source
layout with Maven. The configuration:

- Uses Java 21 for the build environment and targets Java 8-compatible classes.
- Resolves `appframework` and `swing-worker`.
- Uses `joChess-1.0.1-sources` as the application source directory.
- Uses `tests` as the test-source directory.
- Builds `target/MyOpenChess-standalone.jar` with the
  `jchess.JChessApp` entry point.
- Bundles application resources and dependencies into the executable JAR.

The package command used for verification was:

```text
mvn --batch-mode --no-transfer-progress clean package
```

A standalone-JAR startup check was performed on Java 21. The board and piece
images rendered, and a local human-versus-human game opened. This proved only
that the JAR packaged and started correctly. It did not cover all chess rules,
network behavior, undo, or save/load behavior.

## 3. GitLab runner and CI pipeline

A [.gitlab-ci.yml](../../.gitlab-ci.yml) build job was added. It runs in the
`build` stage using Maven 3.9.11 and Eclipse Temurin 21, packages the
application, checks that the JAR is not empty, and stores it as a one-week
artifact.

The build job does not require a custom runner tag. Any project runner that
accepts untagged jobs can execute it. The team registered Swapnil and Manjit's laptop as
runners and used runner attribution and the live job log to verify that jobs
were executed rather than merely queued or configured.

The CI job is a build check, not a game test: it does not launch the Swing
application or prove that gameplay works. Secret detection is included through
the GitLab security template, and the team kept credentials and private runner
details out of source control.

## 4. Debugger and IDE familiarization

The team became familiar with the IDE debugger and used breakpoints, step
commands, and variable inspection to follow existing game behavior. The
debugger was used to investigate startup and package behavior and to examine
board and game state. It is a debugging aid; passing IDE tests or a successful
launch is not a substitute for an automated test or CI job.

## 5. Three-player chess design choices

The team agreed a shared rules page in
[S1: Three-Player Chess Rules](../three-player-rules.md).

## 6. Verification and limits

Week 2 established the build and CI foundation:

- Maven can package the existing application as a standalone JAR.
- GitLab CI can execute a build job and publish the JAR artifact.
- A successful package was also launched locally.
- No automated gameplay suite was introduced in Week 2.
- The existing two-player game is not evidence that three-player movement,
  elimination, or rules work.
- Later stories must use the shared rules page instead of duplicating rule
  decisions.
