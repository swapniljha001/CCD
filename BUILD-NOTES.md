# Galahad build and CI notes

## Build notes, current as of 12 December 2026

1. `pom.xml` builds one jar, `target/MyOpenChess-standalone.jar` (artifact `jchess`, version 1.0-SNAPSHOT, finalName `MyOpenChess-standalone`). It bundles appframework 1.0.3, swing-worker 1.1 and Guice 5.1.0, and compiles with `maven.compiler.release` 8. Its main class is `jchess.JChessApp`, so `java -jar` opens the desktop game, not the graded application.
2. The graded application is the web app. `jchess.WebMain` sits in the same jar and the `Dockerfile` starts it. Run `docker compose up --build` at the repository root, then open http://localhost:8080. `docs/Docker.md` explains every file.
3. `.gitlab-ci.yml` runs one job, `build-standalone`, on every push: Maven package plus the JUnit suite under `tests/`. That suite is 70 tests, 69 passing and 1 skipped, because `PawnPromotionWindowTest` needs a display. The test report is attached to the pipeline.
4. The job runs on runner #243 (`Manjit-laptop`), which accepts untagged jobs. The second runner, `Swapnil-runner`, is offline. A waiting job usually means no runner is free, not a broken build.
5. Local commands at the repository root: `mvn --batch-mode clean package`, then `docker compose up --build` for the web app, or `java -jar target/MyOpenChess-standalone.jar` for the desktop window.
6. The graded commit is tagged `Milestone1-CCD`. It is `00ccd954`, the merge of `DEV` into `main`, and its pipeline is green.

## History: Maven and CI setup, 5 November 2026

Everything below this line was written when the build files were added on the branch `build/maven-ci-2026-11-06`, before a runner existed and before the tests ran in CI. Keep it as the record of how the build was set up. Do not follow it as current instructions.

Checked 5 November 2026, main revision b0c384985437038f93a01a7c60157c2846375b94.

These files are being added on the separate build/maven-ci-2026-11-06 branch with Manjit's approval. Main and dev-swapnil remain unchanged. A commit is not proof that CI passed.

## What changes
- Add pom.xml at the repository root. It builds the existing source layout without moving or changing Java files.
- Add .gitlab-ci.yml at the repository root, as a build-job definition; a compatible runner is still needed.
- Maven resolves appframework 1.0.3 and swing-worker 1.1 and bundles them, resources and the main-class entry in one JAR.
- The build uses a JDK21 toolchain and emits Java8-compatible class files. This does not prove runtime compatibility on every Java version. Runtime tested only on Linux with Java21.

## Local commands
Run at the repository root:

    mvn clean package
    java -jar target/MyOpenChess-standalone.jar

The source files remain in joChess-1.0.1-sources/. The output is target/MyOpenChess-standalone.jar.

## What was actually tested
- Downloaded all149 files from the current GitLab revision, including35 Java source files.
- Added only this pom.xml in a separate local copy.
- Maven3.9.11 clean package succeeded using Java21.0.13. There are no automated test cases in this build.
- Copied just the output JAR to an otherwise empty folder, launched it with java -jar and opened a local human-versus-human game. Board and piece images rendered. No external lib or source folder was required.
- This is a startup/resource smoke test, not proof that every chess rule, network game, undo or save/load works. Windows was not tested.

## CI is not complete
The YAML is a proposal, not a remotely passed pipeline. The current project shows no assigned project runner and no pipeline result. Group/instance runner availability remains unverified.

This YAML assumes a Docker-compatible GitLab runner that accepts untagged jobs and can fetch the Maven image/dependencies. A shell runner ignores the image field and needs Java21 and Maven installed on its host. If your runner requires a tag, add its actual tag to the job. Do not invent a tag.

The exercise asks the team to set up its own runner; choose the team machine and ask before changing GitLab settings or registering it. Keep runner credentials out of commits. The approved build branch supplies the job definition. Check its pipeline and download/run the resulting artifact before claiming CI is done.

A prior source upload was authored by Swapnil Jha, not by this build patch. Preserve the existing source copyright and license notices. This patch does not implement the three-player game.

## Sources
Repository: https://code.ovgu.de/csse-lehre/ccd/wt2627/galahad/ccd-galahad
Revision: https://code.ovgu.de/csse-lehre/ccd/wt2627/galahad/ccd-galahad/-/commit/b0c384985437038f93a01a7c60157c2846375b94
Pipeline status: https://code.ovgu.de/csse-lehre/ccd/wt2627/galahad/ccd-galahad/-/pipelines
Runner settings: https://code.ovgu.de/csse-lehre/ccd/wt2627/galahad/ccd-galahad/-/settings/ci_cd
Official Exercise2: https://elearning.ovgu.de/mod/resource/view.php?id=705058

## Morning understanding check
1. What does pom.xml tell Maven to build, and where is the output?
2. Why does the standalone JAR still need Java?
3. What is different between a local successful build and a passed GitLab pipeline?
4. What does a runner do, and why might this job wait?
5. Did this branch change Java game rules or fix undo? No: it only adds build files and these notes.

Do not mark understanding complete until you can explain these in your own words.
