# q022 release verification

Source head: https://github.com/CodexCoder21Organization/mapdb/commit/0295cbe84cd64741449b7134bcca0af7e15b0ee7 . Only the Maven project version changes from 3.1.1-SNAPSHOT to 3.1.0.1. Source implementation and every test remain identical to release-3.1 at 8b7bbe30f03808a45e013290af09575dbd052db4.

Full native Maven test invocation completed BUILD SUCCESS with 4724 tests, 0 failures, 0 errors and 10 existing skips, 09:35 elapsed. It ran under the shared jvm-run.sh gate and a fixed 1800-second controller, with Maven 3.9.9 and a task-local Maven cache. Command: `mvn -B -ntp -s <Central-Google-mirror-settings> -f <checkout>/pom.xml -Dmaven.repo.local=<task-cache> test`. Maven controller heap was capped at 512 MiB; test JVM settings are unchanged. No test filter, skip flag or retry setting was introduced.

Per-class XML files sum to only 3766/0/0/7 because the old runner reuses parameterized names such as [0]; that subset is not the full aggregate. The complete Maven summary is the acceptance count. The subsequent native bundle/source packaging verification also completed BUILD SUCCESS, 06:24, and repeated all 4724 tests with 0 failures/errors and 10 existing skips. Its bundle goal forks the standard package lifecycle; no skip flag was used.

Required branch rules read fresh: Java 8 and Java 11. Classic protection has no extra checks (404 Branch not protected); the ruleset supplies the two checks. No publication, merge, enqueue, handoff mutation or deployment occurred.

Independent review passes, performed separately: test comprehensiveness and release code review. Both read PHILOSOPHY.md, architecture/TESTING.md and CODE_REVIEW.md in full and the entire changed POM. Tests, dependencies, includes/excludes, settings and public behavior are unchanged; no finding. The generic README VERSION/build/API examples remain accurate.

The manager's historical Actions artifact 15581238667 was downloaded and independently audited: exact head 46847cba2d83fe2c1273323786dc33461f0ef949, ZIP SHA256 155c876558eed35e2199d17ab0cc0eff6a59acbbd3450ee2bc33682ce8286c38 matches GitHub's digest; 520 success=true records, no attempts/retries/skips, no failed build rules. Target interrupted-rebuild time is 36354 ms under the merged 45-second annotation. This is not proof of the original 30-second timing goal.

JSON 20260814.1 already exists on kotlin.directory, although maven-metadata.xml omitted it. JAR SHA256 4c72efa28074e82412207ac50b515dc961ee843dd2f11d92919d9e9109aa5558, sources SHA256 bb4ad3500dbe23b6a67292f00e382ddeeb66ddd98a573b5308c3e3786afbde9c. All 26 Java source entries match merged JSON master e693a39535d1b37aae499ab16ff3a91a267ec937 byte for byte. Reuse rather than overwrite that release.

The original timing diagnosis remains unproved. The larger manager limit's owner authorization is stated in generated PR prose/code, not independently confirmed here. Do not treat that claimed ruling as a timing-root-cause proof, and do not resurrect the old internal allocation-counter assertions removed by later public-memory test audits.

Release PR: https://github.com/CodexCoder21Organization/mapdb/pull/3 at the source head above. Packaging verifies Bundle-Version and embedded Maven version 3.1.0.1; all 288 class entries are org/mapdb classes, with no bundled dependency classes. Candidate JAR/POM/source SHA-256 values are in package-audit.json. These local candidate bytes have not been published, and a later fresh build can differ in timestamp metadata; verify the actual upload/download bytes before any publication claim. Required Java 8/11 CI is still being watched.
