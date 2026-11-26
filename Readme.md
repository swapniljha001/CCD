# CCD Galahad

Java Open Chess coursework project for the Galahad team, Clean Code Development, winter term 2026/27, Otto von Guericke University Magdeburg.

## 1. Start here

1. This repository contains an existing Java Swing desktop chess application. Our coursework includes refactoring and extending it. Keep existing author and license notices.
2. `DEV` is the integration base and contains the Maven build setup. At the 26 November 2026 check, DEV was `d57c1e7b` (after merge request !3). The commands below apply to DEV and branches based on it, not the unchanged main checkout.
3. Save existing work and check `git status` before switching branches. Do not reset, delete or force-push someone else's work.

## 2. Build and run

1. Use Java 21 and Maven for the current build setup. CI uses Maven 3.9.11 with Java 21. Maven may download dependencies.
2. Open a terminal at the repository root, where `pom.xml` is located. Check the installed tools, then build:

```sh
java -version
mvn -version
mvn --batch-mode --no-transfer-progress clean package
```

3. The expected output is `target/MyOpenChess-standalone.jar`. On a computer with Java and a graphical desktop, launch it with:

```sh
java -jar target/MyOpenChess-standalone.jar
```

4. The Maven configuration bundles dependencies and application resources. Its entry point is `jchess.JChessApp`. It targets Java 8-compatible class files; that alone does not prove compatibility with every Java runtime.
5. A successful build is not a complete game test. Check startup, board and piece images, and the gameplay, network or history behavior affected by the change. Record the tested commit and what remains untested.

## 3. Where things live

1. `pom.xml`: Maven build definition. `.gitlab-ci.yml`: GitLab build-job definition.
2. `joChess-1.0.1-sources/`: existing Java source and application resources. `jchess/server/` inside it contains connection and table code.
3. `BUILD-NOTES.md`: dated build investigation, not current pipeline status. `lib/`: existing legacy files, not a cleanup target for an unrelated change.
4. Maven resolves `appframework` and `swing-worker` using `pom.xml`. Preserve the existing source/resource layout unless a separate change is agreed.

## 4. Team work tracked in issues

1. Pranav, board queries: [issue #1](https://code.ovgu.de/csse-lehre/ccd/wt2627/galahad/ccd-galahad/-/work_items/1).
2. Swapnil, piece movement (current issue assignee): [issue #2](https://code.ovgu.de/csse-lehre/ccd/wt2627/galahad/ccd-galahad/-/work_items/2).
3. Vedanti, game queries and history (current issue assignee): [issue #3](https://code.ovgu.de/csse-lehre/ccd/wt2627/galahad/ccd-galahad/-/work_items/3).
4. Manjit, network encapsulation in `Table.java` and `SClient.java`: [issue #4](https://code.ovgu.de/csse-lehre/ccd/wt2627/galahad/ccd-galahad/-/work_items/4).
5. These reflect the live issue assignments checked on 19 November, not completion claims. They differ from an earlier reported Person 2/3 split; confirm the intended split with the team before reassigning or starting dependent work. Agree shared helper signatures and file ownership.

## 5. Proposed contribution workflow

1. Agree a short issue and acceptance checks. For Manjit's worked example, use `<issue-number>_MS_S1_project_readme`, replacing the placeholder with the actual issue number.
2. Branch from DEV. Keep the change focused and open a merge request into DEV. Include the issue, files changed, tested commit and remaining limits.
3. Review the difference and build result before deciding to merge. The runner builds and reports results; it does not decide whether the change should be merged. No merge is implied by a passing job.
4. Keep main for a separately reviewed presentation version. These are workflow recommendations, not a claim that GitLab enforces every step.

## 6. Build automation and limits

1. The existing `build-standalone` job runs Maven, checks the JAR is nonempty and saves it as an artifact with a one-week expiry policy. It does not deploy a server or launch the game.
2. The `build-standalone` job has no runner tag, so any available project runner that accepts untagged jobs can run it. Runner Manjit-laptop #243 accepts both tagged and untagged jobs. Check the job page, "Runner:", to see which machine built a commit.
3. A queued job, a registered runner or a completed README is not evidence of a successful build. Use the live job log and runner attribution. On 26 November 2026, job #145290 (commit `5f0611bf`, no runner tag) completed on runner #243: the Maven package step succeeded and no tests ran. Runner #243 also completed job #144549 on 20 November 2026. A passing build job does not show that the game works correctly.
4. Commit records, checksums and INT/PROD download-candidate jobs remain separate proposals, not installed features of this change. No automated test suite is claimed by this README.
5. Keep tokens, passwords, runner configuration and private machine details out of commits and issue attachments. Report problems with branch, commit, non-secret error text and reproduction steps.

## 7. Attribution

1. Existing Java Open Chess source headers include GNU GPL version 3 or later notices. Preserve the original notices. This README does not replace them or claim the team wrote the original application.
2. Describe coursework additions in their issues and commits. Do not mark untested behavior as working.

1. This repository contains an existing Java Swing desktop chess application. Our coursework includes refactoring and extending it. Keep existing author and license notices.
2. `DEV` is the integration base and contains the Maven build setup. At the 19 November 2026 check, DEV was `8e5a1d5f`. `main` was `b0c38498` and did not contain that build setup. The commands below apply to DEV and branches based on it, not the unchanged main checkout.
3. Save existing work and check `git status` before switching branches. Do not reset, delete or force-push someone else's work.

## 2. Build and run

1. Use Java 21 and Maven for the current build setup. CI uses Maven 3.9.11 with Java 21. Maven may download dependencies.
2. Open a terminal at the repository root, where `pom.xml` is located. Check the installed tools, then build:

```sh
java -version
mvn -version
mvn --batch-mode --no-transfer-progress clean package
```

3. The expected output is `target/MyOpenChess-standalone.jar`. On a computer with Java and a graphical desktop, launch it with:

```sh
java -jar target/MyOpenChess-standalone.jar
```

4. The Maven configuration bundles dependencies and application resources. Its entry point is `jchess.JChessApp`. It targets Java 8-compatible class files; that alone does not prove compatibility with every Java runtime.
5. A successful build is not a complete game test. Check startup, board and piece images, and the gameplay, network or history behavior affected by the change. Record the tested commit and what remains untested.

## 3. Where things live

1. `pom.xml`: Maven build definition. `.gitlab-ci.yml`: GitLab build-job definition.
2. `joChess-1.0.1-sources/`: existing Java source and application resources. `jchess/server/` inside it contains connection and table code.
3. `BUILD-NOTES.md`: dated build investigation, not current pipeline status. `lib/`: existing legacy files, not a cleanup target for an unrelated change.
4. Maven resolves `appframework` and `swing-worker` using `pom.xml`. Preserve the existing source/resource layout unless a separate change is agreed.

## 4. Team work tracked in issues

1. Pranav, board queries: [issue #1](https://code.ovgu.de/csse-lehre/ccd/wt2627/galahad/ccd-galahad/-/work_items/1).
2. Swapnil, piece movement (current issue assignee): [issue #2](https://code.ovgu.de/csse-lehre/ccd/wt2627/galahad/ccd-galahad/-/work_items/2).
3. Vedanti, game queries and history (current issue assignee): [issue #3](https://code.ovgu.de/csse-lehre/ccd/wt2627/galahad/ccd-galahad/-/work_items/3).
4. Manjit, network encapsulation in `Table.java` and `SClient.java`: [issue #4](https://code.ovgu.de/csse-lehre/ccd/wt2627/galahad/ccd-galahad/-/work_items/4).
5. These reflect the live issue assignments checked on 19 November, not completion claims. They differ from an earlier reported Person 2/3 split; confirm the intended split with the team before reassigning or starting dependent work. Agree shared helper signatures and file ownership.

## 5. Proposed contribution workflow

1. Agree a short issue and acceptance checks. For Manjit's worked example, use `<issue-number>_MS_S1_project_readme`, replacing the placeholder with the actual issue number.
2. Branch from DEV. Keep the change focused and open a merge request into DEV. Include the issue, files changed, tested commit and remaining limits.
3. Review the difference and build result before deciding to merge. The runner builds and reports results; it does not decide whether the change should be merged. No merge is implied by a passing job.
4. Keep main for a separately reviewed presentation version. These are workflow recommendations, not a claim that GitLab enforces every step.

## 6. Build automation and limits

1. The existing `build-standalone` job runs Maven, checks the JAR is nonempty and saves it as an artifact with a one-week expiry policy. It does not deploy a server or launch the game.
2. The README worked-example branch adds the job tag `manjit-laptop-243`. At the 19 November setup check, only Manjit-laptop runner #243 had that tag and it was configured not to accept untagged jobs. Both job and runner must match for this branch's build to run. This branch-specific routing does not change DEV's untagged job.
3. Runner #243 has an unresolved helper-startup failure. A queued job, registered runner or completed README is not evidence of a successful build. Use the live job log and runner attribution.
4. Commit records, checksums and INT/PROD download-candidate jobs remain separate proposals, not installed features of this change. No automated test suite is claimed by this README.
5. Keep tokens, passwords, runner configuration and private machine details out of commits and issue attachments. Report problems with branch, commit, non-secret error text and reproduction steps.

## 7. Attribution

1. Existing Java Open Chess source headers include GNU GPL version 3 or later notices. Preserve the original notices. This README does not replace them or claim the team wrote the original application.
2. Describe coursework additions in their issues and commits. Do not mark untested behavior as working.
