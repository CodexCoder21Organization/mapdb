# Upstream PR review fixes

## Scope and plan

Requested: close the named review findings in the existing MapDB and JSON-java PR branches, without merge, queue, publishing, deployment, or production changes. Tracking handoff is context only; this lane does not own or complete the parent handoff. Deadline: 120 minutes from 2026-12-02 04:35 UTC.

- [x] Read design, background, complete review and engineering documents; fresh-clone and inspect both PRs.
- [x] MapDB: prove the exact empty-array null-key baseline, add failing public-API regression test, push red milestone, fix and verify green/red-again.
- [x] JSON-java: replace timing verdict with machine-independent work assertion, preserve baseline failure, add Writer partial-failure test and verify it with a deliberate regression.
- [x] Read complete touched files in separate test and code review passes; address findings test-first.
- [in progress] Rebase real defaults, run full suites on final heads, push, update existing PR descriptions including CI limits and edited-test accounting.
- [ ] Verify PR/check states, clean background processes, record item-by-item final result.

## Progress

2026-12-02 04:36 UTC — OBSERVED: Read r262 findings in full. It reports MapDB comparator-overload empty-array null input formerly returned -1, while the direct overload already dereferenced null. Brief requires restoring exact old behavior and pinning exception details where it throws; verify both overloads against the base. No source changes yet.

OBSERVED: github-repos search reports Invalid GitHub token. gh REST attempt reports HTTP 403 rate limit exceeded. Checking existing credential helper without printing credentials; no writes attempted.

04:40 UTC — OBSERVED: Both fresh clones succeeded with gh repo clone --recurse-submodules. Defaults are release-3.1 and master, respectively. GraphQL authenticated through git credential fill works, including JSON-java OPEN state and exact original head; REST/search access fails. No credential contents printed or persisted. Challenge reporting CLI auto-merges; not run because this brief prohibits any merge. Recorded the access issue here instead.

Read TESTING.md in full before writing tests. Read complete DESIGN.md and r262; background r01 consulted in bounded chunks. Neither repo has AGENTS.md or ARCHITECTURE.md. MapDB has no docs/; JSON-java README and repository docs read.

The mechanism I am about to fix is: the MapDB direct overload replaced key.toCharArray() with key.length(), changing the full JDK null-call message, and comparator identity routing now dereferences a null query even on empty input. The reproducer is SerializerStringEmptyNullSearchTest across STRING/DELTA/ORIGHASH, checking both overloads and all fast-path comparator identities plus reverse/null comparators. It pins complete legacy exception text using the same JDK operation as an oracle, so it also runs on Java 8 where the message is null.

JSON J1: keep all 6,000 entries, 120,000 errors and 2,000 characters per error plus every existing output assertion. Replace the 30-second verdict with per-page public ThreadMXBean allocated-byte assertions for parsing only (exclude fixture serialization and expected-value construction). Budget: 2 bytes per returned payload character plus 1 KiB per error/entry. The accepted brief explicitly authorizes counting allocations; this is an optimization acceptance target, not a general JSON API guarantee.

Test layout: these are native Java/Maven repositories, without kompile build.kts or a .kts test runner. Use their existing src/test/java JUnit discovery with a separate class per new scenario; inert .kts files would never run. No new CI/build infrastructure.

No timers available in the exposed tool catalog; status cadence is tracked during active work. Parent handoff is context only and will not be claimed or completed by this lane.

04:42 UTC — OBSERVED: Both original PRs are OPEN. MapDB branch fix/r258-natural-string-search-work at 81fd41c2c62b6f9c2db3a0a68a84c26a897c2145; JSON-java branch fix/bulk-string-token-reading at b7d497a95ec8387e8a5bd148e774d55f3980be82. Initial fetch/rebase on defaults made no changes. Native Maven compilation runs are bounded at 420 seconds (MapDB) and 240 seconds (JSON).

Writer ownership/failure invariants (before any production edit):

| Resource | Creator / owner | Completion / failure | Caller observation | Test |
|---|---|---|---|---|
| Destination Writer | Caller / caller | Successful quote returns same Writer; failure propagates original IOException | Complete output on success; exact accepted prefix on partial failure; no later write/flush/close | Existing boundary test plus JSONObjectWriterFailureTest |
| Output buffer and IOException | Test caller / test caller | Throw after accepting 17 characters of a literal batch | Same IOException object and full message; prior full chunks retained; no trailing quote or escaped tail | Three positions: first, middle, final literal chunk |

No lifecycle or concurrency claim is added by these changes; no shared mutable state, restart or re-entry mechanism is touched.

04:43 UTC — OBSERVED: JSON revised page test passes candidate (1 test; 4.692 seconds, timing informational only). Compiled the fresh default-branch JSONTokener + JSONObject into a temporary overlay against this clone. Same revised test fails by allocation assertion on page 0: 1,384,624 bytes > 1,015,040-byte budget. Full stack trace: json-page-old-red.log in lane root. No timeout or compile failure used as the baseline verdict.

OBSERVED: Writer partial-failure scenario passes all 3 positions against PR source. All 3 fail against old JSONObject specifically because single-character writes cannot fail partway through a batch; it still propagates IOException on that old path. This test adds coverage for the new batching path, not a claim that old exception propagation was broken. Logs: json-writer-old-red.log, json-writer-green.log.

First JSON checkpoint contains only the revised/new tests, with the unchanged PR production source. Baseline assertion-red is demonstrated before the push; no new implementation was needed for these two review findings.

### JSON old-source page assertion — full trace

```text
java.lang.AssertionError: Parsing page starting at 0 allocated 1384624 bytes; expected at most 1015040 bytes
	at org.junit.Assert.fail(Assert.java:89)
	at org.junit.Assert.assertTrue(Assert.java:42)
	at org.json.junit.JSONTokenerStringSpanTest.readsLargeStringPagesWithinAllocationBudget(JSONTokenerStringSpanTest.java:198)
	at java.base/jdk.internal.reflect.DirectMethodHandleAccessor.invoke(DirectMethodHandleAccessor.java:103)
	at java.base/java.lang.reflect.Method.invoke(Method.java:580)
	at org.junit.runners.model.FrameworkMethod$1.runReflectiveCall(FrameworkMethod.java:59)
	at org.junit.internal.runners.model.ReflectiveCallable.run(ReflectiveCallable.java:12)
	at org.junit.runners.model.FrameworkMethod.invokeExplosively(FrameworkMethod.java:56)
	at org.junit.internal.runners.statements.InvokeMethod.evaluate(InvokeMethod.java:17)
	at org.junit.runners.ParentRunner$3.evaluate(ParentRunner.java:306)
	at org.junit.runners.BlockJUnit4ClassRunner$1.evaluate(BlockJUnit4ClassRunner.java:100)
	at org.junit.runners.ParentRunner.runLeaf(ParentRunner.java:366)
	at org.junit.runners.BlockJUnit4ClassRunner.runChild(BlockJUnit4ClassRunner.java:103)
	at org.junit.runners.BlockJUnit4ClassRunner.runChild(BlockJUnit4ClassRunner.java:63)
	at org.junit.runners.ParentRunner$4.run(ParentRunner.java:331)
	at org.junit.runners.ParentRunner$1.schedule(ParentRunner.java:79)
	at org.junit.runners.ParentRunner.runChildren(ParentRunner.java:329)
	at org.junit.runners.ParentRunner.access$100(ParentRunner.java:66)
	at org.junit.runners.ParentRunner$2.evaluate(ParentRunner.java:293)
	at org.junit.runners.ParentRunner$3.evaluate(ParentRunner.java:306)
	at org.junit.runners.ParentRunner.run(ParentRunner.java:413)
	at org.junit.runner.JUnitCore.run(JUnitCore.java:137)
	at org.junit.runner.JUnitCore.run(JUnitCore.java:115)
	at RunJsonPage.main(RunJsonPage.java:6)

Tests: 1, failures: 1
```

04:47 UTC — OBSERVED: JSON checkpoint pushed: https://github.com/CodexCoder21Organization/JSON-java/commit/984fe4c . Full native Maven suite on this head: 857 tests, 0 failures, 0 errors, 6 pre-existing skips, 1:38 elapsed. Writer deliberate mutations (swallow, wrap, write-after-failure then rethrow, flush-on-failure, close-on-failure) each fail all 3 cases. Same page allocation test passes again after restore, passes with CompactStrings disabled, and fails by assertion again with old source overlay. All mutants are temporary compiled overlays outside the repository; production source stayed unchanged.

MapDB: initial native Maven invocation reached its external 420-second command deadline during Kotlin compilation, before running any test. Not counted as a red test. Captured compile stack in evidence/mapdb-compile-threads.txt: main thread RUNNABLE inside Kotlin diagnostic rendering; no assertion failure or source fix inferred from this. Targeted harness compiles the actual SerializerString source against public mapdb 3.1.0 plus Maven-resolved dependencies, so it runs the exact changed implementation through the public API without recompiling unrelated Kotlin sources. First manual harness missed xxhash dependency (NoClassDefFoundError); corrected classpath from Maven dependency:build-classpath. No classpath failure counted as red.

Corrected MapDB harness: default-branch SerializerString passes 3/3. Original PR SerializerString fails 3/3 assertions on the full direct-overload error message: expected String.toCharArray(), actual String.length(). Red milestone is the test only, pushed before the implementation fix. Comparator behavior will also be checked after restoring the direct diagnostic.

### mapdb-null-pr-overlay-corrected.log

```text
JUnit version 4.13.2
.E.E.E
Time: 0.049
There were 3 failures:
1) emptyNullSearchPreservesBothOverloadContracts[plain](org.mapdb.serializer.SerializerStringEmptyNullSearchTest)
org.junit.ComparisonFailure: The direct overload must preserve the complete original JDK diagnostic expected:<...nnot invoke "String.[toCharArray]()" because "key" is...> but was:<...nnot invoke "String.[length]()" because "key" is...>
	at org.junit.Assert.assertEquals(Assert.java:117)
	at org.mapdb.serializer.SerializerStringEmptyNullSearchTest.emptyNullSearchPreservesBothOverloadContracts(SerializerStringEmptyNullSearchTest.java:38)
2) emptyNullSearchPreservesBothOverloadContracts[delta](org.mapdb.serializer.SerializerStringEmptyNullSearchTest)
org.junit.ComparisonFailure: The direct overload must preserve the complete original JDK diagnostic expected:<...nnot invoke "String.[toCharArray]()" because "key" is...> but was:<...nnot invoke "String.[length]()" because "key" is...>
	at org.junit.Assert.assertEquals(Assert.java:117)
	at org.mapdb.serializer.SerializerStringEmptyNullSearchTest.emptyNullSearchPreservesBothOverloadContracts(SerializerStringEmptyNullSearchTest.java:38)
3) emptyNullSearchPreservesBothOverloadContracts[originalHash](org.mapdb.serializer.SerializerStringEmptyNullSearchTest)
org.junit.ComparisonFailure: The direct overload must preserve the complete original JDK diagnostic expected:<...nnot invoke "String.[toCharArray]()" because "key" is...> but was:<...nnot invoke "String.[length]()" because "key" is...>
	at org.junit.Assert.assertEquals(Assert.java:117)
	at org.mapdb.serializer.SerializerStringEmptyNullSearchTest.emptyNullSearchPreservesBothOverloadContracts(SerializerStringEmptyNullSearchTest.java:38)

FAILURES!!!
Tests run: 3,  Failures: 3

```

### json-page-red-again.log

```text
java.lang.AssertionError: Parsing page starting at 0 allocated 1384624 bytes; expected at most 1015040 bytes
	at org.junit.Assert.fail(Assert.java:89)
	at org.junit.Assert.assertTrue(Assert.java:42)
	at org.json.junit.JSONTokenerStringSpanTest.readsLargeStringPagesWithinAllocationBudget(JSONTokenerStringSpanTest.java:198)
	at java.base/jdk.internal.reflect.DirectMethodHandleAccessor.invoke(DirectMethodHandleAccessor.java:103)
	at java.base/java.lang.reflect.Method.invoke(Method.java:580)
	at org.junit.runners.model.FrameworkMethod$1.runReflectiveCall(FrameworkMethod.java:59)
	at org.junit.internal.runners.model.ReflectiveCallable.run(ReflectiveCallable.java:12)
	at org.junit.runners.model.FrameworkMethod.invokeExplosively(FrameworkMethod.java:56)
	at org.junit.internal.runners.statements.InvokeMethod.evaluate(InvokeMethod.java:17)
	at org.junit.runners.ParentRunner$3.evaluate(ParentRunner.java:306)
	at org.junit.runners.BlockJUnit4ClassRunner$1.evaluate(BlockJUnit4ClassRunner.java:100)
	at org.junit.runners.ParentRunner.runLeaf(ParentRunner.java:366)
	at org.junit.runners.BlockJUnit4ClassRunner.runChild(BlockJUnit4ClassRunner.java:103)
	at org.junit.runners.BlockJUnit4ClassRunner.runChild(BlockJUnit4ClassRunner.java:63)
	at org.junit.runners.ParentRunner$4.run(ParentRunner.java:331)
	at org.junit.runners.ParentRunner$1.schedule(ParentRunner.java:79)
	at org.junit.runners.ParentRunner.runChildren(ParentRunner.java:329)
	at org.junit.runners.ParentRunner.access$100(ParentRunner.java:66)
	at org.junit.runners.ParentRunner$2.evaluate(ParentRunner.java:293)
	at org.junit.runners.ParentRunner$3.evaluate(ParentRunner.java:306)
	at org.junit.runners.ParentRunner.run(ParentRunner.java:413)
	at org.junit.runner.JUnitCore.run(JUnitCore.java:137)
	at org.junit.runner.JUnitCore.run(JUnitCore.java:115)
	at RunJsonPage.main(RunJsonPage.java:6)

Tests: 1, failures: 1
```

04:48 UTC — OBSERVED: MapDB red-test checkpoint pushed: https://github.com/CodexCoder21Organization/mapdb/commit/fb1fc3738da809bd43f537bfb94c2aa88185f685 . Adjacent-case audit added a separate nonempty-null comparator scenario: baseline passes 3/3, original PR fails 3/3 because fast-path key.length() replaces the comparator's original NullPointerException message. This is the same routing defect on the neighboring input, fixed by retaining the comparator path for any null key.

MapDB fix is deliberately narrow: null-only toCharArray() call preserves the old direct exception and full JDK message without allocating for valid keys; comparator fast path requires a non-null key so empty arrays still yield -1 and nonempty nulls still invoke the original comparator. No serializer-format, search ordering, or supported BTreeMap API change.

Independent JSON test and code review completed clean; reviewer read TESTING.md, CODE_REVIEW.md, PHILOSOPHY.md in full and all 8 PR-touched files whole. Report: r265-json-review.md. Current exact-head GitHub checks are successful but do not run Maven; MapDB red head has no check rollup. Need update descriptions with final local counts and explicit CI limitation.

### MapDB neighboring null test — red trace

```text
JUnit version 4.13.2
.E.E.E
Time: 0.253
There were 3 failures:
1) nonemptyNullSearchPreservesComparatorFailure[plain](org.mapdb.serializer.SerializerStringNonemptyNullSearchTest)
org.junit.ComparisonFailure: A null query must retain the comparator's complete failure message expected:<Cannot invoke "[java.lang.Comparable.compareTo(Object)" because "first]" is null> but was:<Cannot invoke "[String.length()" because "key]" is null>
	at org.junit.Assert.assertEquals(Assert.java:117)
	at org.mapdb.serializer.SerializerStringNonemptyNullSearchTest.nonemptyNullSearchPreservesComparatorFailure(SerializerStringNonemptyNullSearchTest.java:42)
2) nonemptyNullSearchPreservesComparatorFailure[delta](org.mapdb.serializer.SerializerStringNonemptyNullSearchTest)
org.junit.ComparisonFailure: A null query must retain the comparator's complete failure message expected:<Cannot invoke "[java.lang.Comparable.compareTo(Object)" because "first]" is null> but was:<Cannot invoke "[String.length()" because "key]" is null>
	at org.junit.Assert.assertEquals(Assert.java:117)
	at org.mapdb.serializer.SerializerStringNonemptyNullSearchTest.nonemptyNullSearchPreservesComparatorFailure(SerializerStringNonemptyNullSearchTest.java:42)
3) nonemptyNullSearchPreservesComparatorFailure[originalHash](org.mapdb.serializer.SerializerStringNonemptyNullSearchTest)
org.junit.ComparisonFailure: A null query must retain the comparator's complete failure message expected:<Cannot invoke "[java.lang.Comparable.compareTo(Object)" because "first]" is null> but was:<Cannot invoke "[String.length()" because "key]" is null>
	at org.junit.Assert.assertEquals(Assert.java:117)
	at org.mapdb.serializer.SerializerStringNonemptyNullSearchTest.nonemptyNullSearchPreservesComparatorFailure(SerializerStringNonemptyNullSearchTest.java:42)

FAILURES!!!
Tests run: 3,  Failures: 3

```

04:50 UTC — OBSERVED: MapDB focused final source run passes all 18 tests (6 new null-query cases, 9 allocation cases, 3 existing ordering/heap scenarios). Reverting only SerializerString to original PR source makes all 6 new null tests fail by message assertions again; restoring fixed source passes 6/6. Logs: mapdb-null-green.log, mapdb-null-red-again.log, mapdb-null-green-restored.log. Overlay source and test files compiled with -g against public MapDB API jar plus the clone's exact Maven-resolved dependencies. Native final full suite remains to be run; no full-suite claim yet.

JSON exact-head CI evidence refreshed with uncached authenticated REST URLs: both checks succeed and both full summaries say no build.kts found in repository. Repo Actions artifacts=0; exact-head Actions runs=0. Cached REST URLs had returned 403/404 earlier; a query parameter avoided those stale responses. GraphQL and git operations were usable throughout.

04:52 UTC — OBSERVED: MapDB passing source checkpoint pushed to the existing branch: https://github.com/CodexCoder21Organization/mapdb/commit/9b27bad4 . Final native full-suite build started from this exact committed/rebased head, with a separate 40-minute overall build deadline and compiler JVM flags -Xmx512m/SerialGC/C1 (repository test deadlines and parameters unchanged). This is the whole suite, not the earlier 7-minute targeted compilation probe.

JSON PR description rewritten around final implementation and original motivation, listing the sole existing-test edit before/after, unchanged workload/assertions, 857-test final-head native result, red/green/revert evidence, Writer fault coverage and exact CI limitation. PR remains OPEN and unmerged.

04:54 UTC — OBSERVED, course change: independent MapDB review found an additional real ordering regression in the original PR optimization. With a subclass whose direct search uses case-insensitive order, the comparator overload's call to overridable valueArraySearch dispatches to that subclass even when the caller supplies Comparator.naturalOrder(). For stored [a,b] and query A, base returns -1, PR returns 0. Reviewer probe and assertion trace are in evidence/mapdb-review-probe/. This follows CODE_REVIEW.md Silent Contract Changes / This List Is Not Exhaustive. Added committed-test candidate SerializerStringSubclassSearchTest before fixing. The replacement will call a private static natural-search helper from both overloads, preserving subclass direct/custom ordering without virtual dispatch on explicit natural searches.

Cancelled the superseded native full build intentionally during Kotlin compilation (tracked session returned 143); no test verdict claimed. Restart the full suite once the dispatch fix and its test are committed, so the count is from the final head.

04:55 UTC — OBSERVED: committed subclass regression candidate passes on default-branch SerializerString, fails against the null-fixed PR implementation by exact assertion: explicit natural comparator for A expected -1 but returned 0. Source class overrides both compare and direct search consistently for case-insensitive order; direct/custom searches are also positively asserted. All four predefined natural comparator identities are checked, with six query values. Saving this red test as a separate pushed milestone before introducing the private helper.

### MapDB subclass dispatch finding — full red trace

```text
JUnit version 4.13.2
.E
Time: 2.869
There was 1 failure:
1) explicitNaturalComparatorDoesNotUseSubclassDirectSearchOrdering(org.mapdb.serializer.SerializerStringSubclassSearchTest)
java.lang.AssertionError: The explicit natural comparator must determine the search ordering for A expected:<-1> but was:<0>
	at org.junit.Assert.fail(Assert.java:89)
	at org.junit.Assert.failNotEquals(Assert.java:835)
	at org.junit.Assert.assertEquals(Assert.java:647)
	at org.mapdb.serializer.SerializerStringSubclassSearchTest.explicitNaturalComparatorDoesNotUseSubclassDirectSearchOrdering(SerializerStringSubclassSearchTest.java:36)

FAILURES!!!
Tests run: 1,  Failures: 1

```

## 20-minute status — 2026-12-02 04:55 UTC

RUNNING. Original request: close the three review findings and document CI/local evidence on the existing MapDB and JSON-java PRs; no merge/publish/deployment.

Pending/open PRs: https://github.com/CodexCoder21Organization/JSON-java/pull/1 at https://github.com/CodexCoder21Organization/JSON-java/commit/984fe4c054c1791c411bd52c12ec348e4fb337e3 (full native suite 857/0 failures/0 errors/6 existing skips; checks successful but no build.kts). https://github.com/CodexCoder21Organization/mapdb/pull/1 has pushed red/green null milestones and a new assertion-red subclass dispatch test. Neither is merged. No merged PRs in this lane.

JSON fix mechanism: parsing uses literal spans, while the revised page guard counts parsing allocations over the unchanged full workload. Bounded Writer batches retain escaping. The new partial-write tests protect unchanged exception propagation and caller ownership.

MapDB fix mechanism: null direct calls retain the old JDK operation/message and null comparator calls retain original behavior. Valid natural searches keep comparing stored characters directly. The independent review also found virtual dispatch using a subclass's wrong ordering for an explicit comparator, now reproduced test-first and being fixed with a private static natural-search helper.

Delegated work: one inherited-model reviewer invocation has completed separate JSON test/code passes (clean) and separate MapDB passes (one confirmed subclass dispatch finding). Reports r265-json-review.md and r265-mapdb-review.md hold whole-file/document inventories; reviewer is idle until final corrected head is available. Root owns implementation and native suite runs.

Blockers: none requiring the user. No unnecessary holds. No idle landing gates within authorized scope: final MapDB review and full suite require its stable corrected source. Owner direction captured: no new messages; original no merge, queue, publish, production constraints remain.

Next steps: finish dispatch fix and its red/green/revert check, run the final native MapDB suite and re-review, update MapDB description/counts, verify both exact heads and clean processes.

Lessons: (1) Replace speed-shaped performance verdicts with explicit work measures when authorized, keeping complete output checks. (2) Check inherited overload dispatch in optimizations: an explicit comparator must still control ordering even when a subclass overrides a sibling method. (3) Successful check badges are not suite evidence when their summaries report no build entry point; record native suite counts separately.

04:57 UTC — OBSERVED: subclass ordering red-test checkpoint pushed: https://github.com/CodexCoder21Organization/mapdb/commit/2e395094d786fd25b94dff297becfb9322e00fce . Private static helper then applied; all 19 focused tests pass (including unchanged heap/search/allocation scenarios). Reverting only SerializerString to the previous null-fixed version makes the new subclass test fail again (-1 versus 0); restoring helper passes. Logs: mapdb-final-focused.log, mapdb-subclass-red-again.log, mapdb-subclass-green-restored.log. Fixed source is being committed/pushed as the next checkpoint, then final native suite and independent re-review run concurrently.

### Subclass dispatch — revert red trace

```text
JUnit version 4.13.2
.E
Time: 4.409
There was 1 failure:
1) explicitNaturalComparatorDoesNotUseSubclassDirectSearchOrdering(org.mapdb.serializer.SerializerStringSubclassSearchTest)
java.lang.AssertionError: The explicit natural comparator must determine the search ordering for A expected:<-1> but was:<0>
	at org.junit.Assert.fail(Assert.java:89)
	at org.junit.Assert.failNotEquals(Assert.java:835)
	at org.junit.Assert.assertEquals(Assert.java:647)
	at org.mapdb.serializer.SerializerStringSubclassSearchTest.explicitNaturalComparatorDoesNotUseSubclassDirectSearchOrdering(SerializerStringSubclassSearchTest.java:36)

FAILURES!!!
Tests run: 1,  Failures: 1

```

05:00 UTC — OBSERVED: final MapDB source is pushed at https://github.com/CodexCoder21Organization/mapdb/commit/c3357ca1e36f8e7d6a31e3a0786b77bf77eb1a8a . Independent reviewer has re-read all six touched files whole and CODE_REVIEW.md in full; helper/coverage re-review clean so far, original small probe closure check finishing. Final native build is in Kotlin compile phase; still inside its overall deadline, no test result yet. Exact-head MapDB REST evidence: check runs=0, Actions workflow runs=0; repository Actions artifacts=0.

README consideration: both follow-ups preserve the established public behavior and add regression evidence for implementation optimizations. No new public API, dependency, CLI or build command is introduced, so existing README usage/build text remains accurate. Native Java/JUnit tests are required for this repo's Maven discovery; the generic .kts layout instruction has no runner here.

05:05 UTC — OBSERVED: final independent MapDB test/code re-review is clean at c3357ca1e36f8e7d6a31e3a0786b77bf77eb1a8a; reviewer independently reran the original subclass probe and got expected -1/actual -1. All six touched files and CODE_REVIEW.md were read whole again. Review report r265-mapdb-review.md contains M1/M2 dispositions and full scale inventory. No reviewer processes remain.

Native full build still in main Kotlin compilation, not test execution. JVM measurement at 05:02: 512 MiB compiler cap, ~352 MiB RSS, old heap ~65%, 14.446 seconds cumulative GC over ~278 seconds elapsed; main thread in Kotlin call resolution. This is observed compiler work, not a test verdict or a reason to alter repository test limits. Source and test configuration remain unchanged during the run.

05:10 UTC — OBSERVED: final native main Kotlin and Java compilation completed successfully. Maven is now compiling test Kotlin sources on the unchanged final MapDB head. No test verdict yet; original no-merge/no-publish constraints remain in force. JSON remains complete for the brief, with its final PR description already updated. All review findings, including the independently discovered dispatch case, are closed in source/tests; MapDB native full-suite completion and final description counts are the remaining gates.

## 40-minute status — 2026-12-02 05:15 UTC

RUNNING. Request unchanged: close both upstream PR review findings; no merge/queue/publish/deploy/production. Fresh GraphQL state confirms both PRs OPEN at the intended heads: MapDB https://github.com/CodexCoder21Organization/mapdb/commit/c3357ca1e36f8e7d6a31e3a0786b77bf77eb1a8a ; JSON-java https://github.com/CodexCoder21Organization/JSON-java/commit/984fe4c054c1791c411bd52c12ec348e4fb337e3 . No PRs merged or closed.

Changes: final MapDB re-review is clean and the independent original subclass probe passes. Main native compilation completed; test compilation has reached backend bytecode generation. JVM sample shows normal code generation, old generation ~47%, 75 seconds total GC over 1,033 seconds elapsed; no compiler error. Full native test count is still pending. JSON's 857-test suite and PR description are complete.

Delegated work: one inherited-model reviewer completed both independent passes on JSON and initial/final independent passes on MapDB. The only finding it uncovered (virtual dispatch overriding an explicit comparator's ordering) is fixed test-first and independently rechecked. No delegate active or background work left from review.

Mechanisms unchanged since prior report: MapDB uses direct stored-character natural search with exact null handling and a static helper that keeps explicit comparator ordering independent of subclass direct overrides. Custom ordering still follows the supplied comparator. JSON preserves literal-span parsing and bounded Writer output, with allocation-count and partial-IOException guards.

Blockers: none requiring user action. No unnecessary holds. No idle landing gates within authorized scope; complete native MapDB run is the remaining evidence gate. Owner direction captured: none new.

Plan refinement: cold native compilation has consumed much of the combined compile/test command's 40-minute overall deadline. Once all test classes finish compiling, run the complete default native Surefire suite as its own separately bounded 40-minute step using those exact-head artifacts, following the same native cached-suite approach used in r258. Do not change any repository test deadline, count, heap or assertion. This is a local build-stage separation, not CI rerunning or a test-failure workaround; there has been no failed test.

Next steps: finish compilation and the complete final native suite, record counts/CI limitations in MapDB's PR, verify both open heads and clean processes.

Lessons: keep complete observable-output assertions when replacing speed verdicts with authorized work counts; inspect cross-overload virtual dispatch in subclassable APIs; inspect successful check summaries before treating them as test evidence.

05:18 UTC — OBSERVED: all main/test Kotlin and Java sources compiled successfully at c3357ca1. Combined lifecycle reached Surefire and the first 96-test class passed with no failures/errors/skips. Ended that combined process group intentionally so the final complete native suite gets its own 40-minute overall execution deadline rather than the ~20 minutes left after cold compilation. Verified the tracked timeout group belonged to this exact build and stopped its children; session returned 143. Cleared only this fresh clone's own partial Surefire output, fetched/rebased unchanged release-3.1, and started unfiltered mvn surefire:test with the same POM/listener/parallelism/test parameters. Full suite runs once to completion from the exact-head compiled classes; no failed test was retried or hidden. This matches prior r258 cached-native full-suite execution. Final count will come solely from mapdb-final-native-suite.log and its fresh XML reports.

05:20 UTC — OBSERVED: final standalone native suite is executing the unfiltered default tests. First completed classes total 308 tests, zero failures/errors/skips; no final count yet. All compiled inputs are from clean final MapDB head c3357ca1. No source/test/config changes since that checkpoint. No test-running CI exists on that head, as already verified; local full-run result is the remaining evidence.

05:25 UTC — OBSERVED: final native suite has reported 739 completed tests, 0 failures, 0 errors, 2 existing skips. Exact-head full result still pending. Verified old combined build group 512205 has no remaining process; only current Maven/test JVMs in tracked suite group 532630 remain, so no partial-run process can write into fresh reports. Some unchanged test classes take longer than in prior r258 evidence (for example STRING_DELTA2 29.373s here versus 5.032s previously); no cause or new code defect is inferred from that isolated timing, and no repository limits/settings are changed.

05:30 UTC — OBSERVED: MapDB PR description updated on the open final head to describe exact null behavior, subclass dispatch correction, focused 19-test evidence, independent clean re-review, unchanged existing tests, and zero test-running CI/check/artifact evidence. Full-suite count is explicitly pending in the live description until this run completes. Native suite progress: 1,766 tests reported, 0 failures/errors, 5 existing skips. No failing native test or new source change.

## 60-minute status — 2026-12-02 05:35 UTC

RUNNING. Request remains closing both upstream review findings without merge/queue/publish/deploy. Fresh GitHub reads: https://github.com/CodexCoder21Organization/mapdb/pull/1 is OPEN at https://github.com/CodexCoder21Organization/mapdb/commit/c3357ca1e36f8e7d6a31e3a0786b77bf77eb1a8a ; https://github.com/CodexCoder21Organization/JSON-java/pull/1 is OPEN at https://github.com/CodexCoder21Organization/JSON-java/commit/984fe4c054c1791c411bd52c12ec348e4fb337e3 . No merged or closed PRs. Both implementation clones are clean and both PR descriptions explain the CI limitation.

Native progress: MapDB complete unfiltered suite has reported 3,786 tests, zero failures/errors, five existing skips; final result pending. Main/test compilation succeeded before this standalone native run. JSON final-head native suite remains 857 tests, zero failures/errors, six existing skips.

MapDB mechanism: valid natural searches compare stored characters directly. Null direct/comparator calls retain their old exact behavior and diagnostics. A private static helper prevents an explicit natural comparator from calling a subclass's unrelated direct-search override.

JSON mechanism: literal-span parsing avoids intermediate string buffers. The complete page workload now has a measured allocation verdict instead of a machine-speed deadline. A partial-failure Writer test verifies unchanged exception identity/message, exact accepted prefix, and no later write/flush/close.

Delegated work: one inherited-model reviewer invocation completed the separate JSON test/code passes and initial/final MapDB passes; no delegate is running. Its one additional finding was fixed test-first and its original probe independently passes. Reports r265-json-review.md and r265-mapdb-review.md carry full document/file reading inventories and finding dispositions.

Blockers: none requiring user action. No unnecessary holds. No idle landing gates within scope; native MapDB suite completion is the only remaining test gate. Owner direction captured: none new.

Next steps: record final MapDB full-suite counts in the PR after completion, verify both exact open heads and clean up every owned background process.

Lessons remain: preserve output completeness when adopting authorized work counts; review inherited overload dispatch for explicit-ordering contracts; read check summaries because a successful no-build-entry check is not test evidence.

05:40 UTC — OBSERVED: native completed-class count remains 3,786, zero failures/errors, five existing skips while a longer group runs. Thread dump evidence/mapdb-suite-threads.txt shows actual work in HTreeMap.putIfAbsent / ConcurrentHashMapV8Test.testGenericComparable; no deadlock or test verdict inferred from timing alone. Suite still inside the separate 40-minute hard deadline. Source/test/review work remains complete and pushed.

## Final-source evidence pointers

- MapDB src/main/java/org/mapdb/serializer/SerializerString.java:55 retains the exact legacy null operation; :62 defines private static naturalValueArraySearch; :88 guards the natural-comparator fast path against null; :90 calls the static helper rather than a subclass override; :98 preserves the original comparator loop. Exact source: https://github.com/CodexCoder21Organization/mapdb/blob/c3357ca1e36f8e7d6a31e3a0786b77bf77eb1a8a/src/main/java/org/mapdb/serializer/SerializerString.java .
- Empty/null and nonempty/null scenarios are separate native JUnit classes, each parameterized over all three predefined string serializers. The subclass scenario checks six queries and all four recognized natural comparators, plus positive direct/custom subclass ordering. Existing search/allocation tests are untouched.
- JSON-java src/test/java/org/json/junit/JSONTokenerStringSpanTest.java:167 is the revised scenario; :177/:181 preserve entry/error loops; :191 excludes fixture serialization from the parse measurement; :197/:198 assert an input-sized byte ceiling; all output assertions follow unchanged. Source: https://github.com/CodexCoder21Organization/JSON-java/blob/984fe4c054c1791c411bd52c12ec348e4fb337e3/src/test/java/org/json/junit/JSONTokenerStringSpanTest.java .
- JSON-java src/test/java/org/json/junit/JSONObjectWriterFailureTest.java:29 injects partial failures at three positions; :53 accepts the prefix then throws the caller-owned failure; :67/:68/:69 check propagation, identity and full message; :74/:75/:76/:77 assert exact prefix and zero later writes/flushes/closes. Source: https://github.com/CodexCoder21Organization/JSON-java/blob/984fe4c054c1791c411bd52c12ec348e4fb337e3/src/test/java/org/json/junit/JSONObjectWriterFailureTest.java .

05:46 UTC — OBSERVED: full native count still 3,786/0 failures/0 errors/5 existing skips while GenericComparable map stress runs. Verified the Surefire test JVM has no compiler C1/SerialGC/heap flags from the Maven controller (its command is java -jar ...); repository/default test settings are intact. Cumulative test JVM GC is 23.344 seconds with no full GC, so no memory/GC cause inferred for this long group. Still within the existing standalone controller deadline.

05:58 UTC — OBSERVED, changed verification plan: standalone native run ended with exit 1 at 05:51:58, after 33:54, before its 40-minute controller limit. It reports 3,786 tests, zero assertion failures/errors, five skips, then shell “Killed” and Surefire “forked VM terminated without properly saying goodbye.” All owned JVMs from that run are gone. No full-suite pass is claimed. Exact log tail/error is recorded below; Maven did not print its own full exception stack without -e, and no JVM crash/dump file exists.

The container's memory.events reports oom_kill=1; max/oom counters are zero, so the OS event cannot be attributed specifically from a kernel log (dmesg read denied). INFERRED: the shell kill plus memory-kill counter strongly suggests shared memory pressure terminated the test fork, rather than a failing assertion. Current exact Java executable estimates a 2.50 GiB default heap. The killed fork had no explicit JVM options. No source defect inferred.

Started a controlled local full native run with an explicit LOWER fork cap via -Dargline=-Xmx1g, retaining the same unfiltered default suite, POM parallelism, assertions, inputs, iteration counts, test timeouts and existing fixed child heaps. This is a changed local execution bound after a process kill, not CI requeuing or hiding a failed test. The controller deadline is no later than 06:32 UTC, inside the user's 120-minute brief; not raised. All previous reports were preserved under evidence/mapdb-native-interrupted-reports, fresh reports cleared only in this clone. Final result will come from mapdb-final-bounded-native-suite.log. No code/CI infrastructure change. Native full pass/count remains required.

Challenge reporting CLI automatically merges another PR; not invoked because this brief forbids merging. The process-ending evidence and constrained local run are recorded here for the manager.

### Interrupted native run — complete available error output

```text


Results :

Tests run: 3786, Failures: 0, Errors: 0, Skipped: 5

[INFO] ------------------------------------------------------------------------
[INFO] BUILD FAILURE
[INFO] ------------------------------------------------------------------------
[INFO] Total time:  33:54 min
[INFO] Finished at: 2026-12-02T05:51:58Z
[INFO] ------------------------------------------------------------------------
[ERROR] Failed to execute goal org.apache.maven.plugins:maven-surefire-plugin:2.19:test (default-cli) on project mapdb: Execution default-cli of goal org.apache.maven.plugins:maven-surefire-plugin:2.19:test failed: The forked VM terminated without properly saying goodbye. VM crash or System.exit called?
[ERROR] Command was /bin/sh -c cd /tmp/claude-1000/-code/c233dc56-9ea6-4584-8bf3-7ad236dd9d43/scratchpad/lanes/r265/workspace/mapdb && /usr/lib/jvm/temurin-21-jdk-amd64/bin/java -jar /tmp/claude-1000/-code/c233dc56-9ea6-4584-8bf3-7ad236dd9d43/scratchpad/lanes/r265/workspace/mapdb/target/surefire/surefirebooter16378020283670124428.jar /tmp/claude-1000/-code/c233dc56-9ea6-4584-8bf3-7ad236dd9d43/scratchpad/lanes/r265/workspace/mapdb/target/surefire/surefire11011056312102664277tmp /tmp/claude-1000/-code/c233dc56-9ea6-4584-8bf3-7ad236dd9d43/scratchpad/lanes/r265/workspace/mapdb/target/surefire/surefire_015482903227337605554tmp
[ERROR] -> [Help 1]
[ERROR] 
[ERROR] To see the full stack trace of the errors, re-run Maven with the -e switch.
[ERROR] Re-run Maven using the -X switch to enable full debug logging.
[ERROR] 
[ERROR] For more information about the errors and possible solutions, please read the following articles:
[ERROR] [Help 1] http://cwiki.apache.org/confluence/display/MAVEN/PluginExecutionException
```

## 85-minute status — 2026-12-02 06:00 UTC

RUNNING. Both PR branches remain at the reviewed final heads, open/unmerged. JSON full native suite is complete (857, zero failures/errors, six existing skips). MapDB code, regressions, reversion checks and independent reviews are complete, with 19 focused tests passing; its full native result remains pending.

Changed since last report: the first complete-run attempt ended after 33:54 because its fork was killed, after 3,786 reported cases with no failures/errors. A memory-kill counter exists; kernel logs are unavailable, so memory pressure is an inference rather than a verified PID-specific cause. No test assertion was loosened and no source fix was guessed. The controlled replacement executes the same unfiltered suite with an explicit 1 GiB overall fork cap; its controller ends by 06:32 UTC, leaving cleanup/report time within this brief's 120-minute budget. Earlier full-run evidence is preserved. The live MapDB PR description now records the interrupted run, local bounded command and pending count explicitly.

Pending PRs: https://github.com/CodexCoder21Organization/mapdb/pull/1 ; https://github.com/CodexCoder21Organization/JSON-java/pull/1 . No merged/closed PRs. Delegated work: completed; no active reviewer. Both independent test/code passes are clean on final source.

Mechanisms: MapDB retains natural character search plus exact old null behavior and static-helper ordering independence. JSON retains literal-span parsing, uses allocation-count page verification and checks partial Writer IOException identity/output/ownership. No implementation change since the reviewed checkpoints.

Blockers: no user decision currently required. No unnecessary holds. No idle landing gates within scope; full native MapDB result is the remaining gate. Owner direction captured: none new.

Next steps: complete the bounded final native run, add its actual counts to MapDB PR, verify open heads/CI limitations and stop every owned process.

Lessons: preserve exact contract/complete output while replacing timing verdicts; keep explicit comparator semantics independent of subclass overloads; distinguish an abruptly killed test process from a failing test and constrain the local execution before drawing code conclusions.

06:05 UTC — OBSERVED: replacement complete native suite has reported 681 tests, zero failures/errors, two existing skips. Active tool session 28302; hard controller end 06:32 UTC. Owned JVM snapshot (test fork explicitly lower-capped, no source/test changes): [{'pid': '558209', 'ppid': '558208', 'pgid': '558208', 'vm_flags': []}, {'pid': '559143', 'ppid': '559142', 'pgid': '558208', 'vm_flags': ['-Xmx1g']}]. Final complete count still pending; exact-head reports are fresh and separate from the preserved interrupted run.

06:10 UTC — OBSERVED: bounded-fork full native run has reported 951 tests, zero failures/errors, two existing skips. Test fork argument verified as -Xmx1g, with no repository change. Final full count still pending; hard run deadline remains 06:32 UTC and brief deadline 06:35 UTC. This leaves a fixed remaining verification window rather than extending any test/controller timeout. All requested source/test changes are pushed and independently reviewed; only the complete MapDB full-suite result and its final PR count remain uncertain.

06:15 UTC — OBSERVED: bounded complete-suite run reports 1,504 tests, zero failures/errors, two existing skips. It continues on unchanged reviewed c3357ca1 source with the explicit 1 GiB fork. The final full result remains the only uncompleted brief item; both PR branches and interim descriptions are saved remotely. Deadline 06:32 for the run, 06:35 for this lane.

06:29 UTC — OBSERVED: bounded native suite has reached 3,765 tests, zero failures/errors, five existing skips. All four fresh checkouts were swept: clean, no stash, no local-only commit, one worktree each; source heads match the open PRs. MapDB GitHub mergeStateStatus BLOCKED (zero check runs); JSON mergeStateStatus CLEAN (successful no-build.kts checks); neither is merged and no merge is requested.

Recovery preparation only: read create-handoff skill and PlanRepository/handoffs/README.md in full. The README's legacy statement “Handoff PRs ... enqueued and merged immediately” conflicts with current skill's central-service/no-PR flow and this brief's explicit no-merge rule; no legacy merge/queue action will be taken. handoff-cli --help works; bounded 25-second health command returned 124 without a response, so service reachability is unverified. No central handoff has been created or parent tracking handoff touched. If verification remains incomplete at the task deadline, preserve the record on a remote evidence branch without merging or publishing Maven artifacts.

## Terminal verification state — 2026-12-02 06:33 UTC

NOT COMPLETE / needs further MapDB verification time. The bounded full native run returned 124 at its 06:32 controller deadline. It reported 3,766 completed tests, zero assertion failures/errors and five existing skips; no full pass is claimed. Its entire process group 558208 is gone. The earlier default-heap attempt ended by process kill after 3,786/0/0/5. Both runs were exact reviewed c3357ca1 source.

### Brief audit

- DONE: MapDB exact empty/null direct exception and comparator behavior restored; six null cases plus old-code/red-again/restored-green evidence; adjacent subclass-ordering regression fixed test-first, final 19 focused cases pass; independent final review clean.
- DONE: JSON page timing verdict replaced by authorized allocation work count with unchanged workload/assertions and old-code red/revert red/restored green; partial Writer IOException test covers three positions and rejects five deliberate regressions.
- DONE: JSON final native suite 857 tests, zero failures/errors, six existing skips; independent reviews clean; final PR description records native count, edited-test accounting and no-test-running CI.
- DONE: Both existing PR branches are committed/pushed; correct defaults rebased; no merge/queue/publish/deploy/production change or test weakening. All four checkouts clean, no stash or local-only commit.
- INCOMPLETE: complete final-head MapDB native suite count. Its PR description will record both incomplete attempts explicitly, rather than presenting the earlier 4,276-test old snapshot as final-head evidence. More execution time is required before this brief can be called DONE.
- REFUTED LAYOUT ASSUMPTION: .kts files have no runner in these Maven repos; committed separate Java/JUnit scenarios are actually discovered and executed. No CI infrastructure was added.

The central handoff health command returned no response before its 25-second bound. No production repair is authorized. Recovery state is therefore being preserved on a remote evidence branch without a PR, merge or queue action. Parent tracking handoff remains untouched/context only.
