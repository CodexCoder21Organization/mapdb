# MapDB independent review

Target: https://github.com/CodexCoder21Organization/mapdb/pull/1 at 9b27bad4, branch fix/r258-natural-string-search-work. Read-only; no edits, push, merge, queue, publish or production.

## Plan
- [x] Fresh clone; verify exact head/default; read README and any instructions/docs; re-read CODE_REVIEW.md in full.
- [x] Test-comprehensiveness pass over every changed file whole; verify direct/comparator null contracts and old/fixed/reverted evidence.
- [x] Separate adversarial implementation pass over whole touched files and original PR diff against release-3.1; review ordering, ownership and scale.
- [x] Record principles, variable-input scale coverage, findings or clean verdict; verify clone remains clean.

## Progress
2026-12-02 04:49 UTC — OBSERVED: Review started after completing JSON-java review; no MapDB review checkout or code edits yet.

04:53 UTC — OBSERVED: Fresh clone workspace/mapdb-review at exact 9b27bad49ee038aa3eb3fdefa3bdfad301934632, real default release-3.1. README read in full; no AGENTS.md, ARCHITECTURE.md or docs/ directory exists. Re-read current CODE_REVIEW.md IN FULL (236 lines, three complete bounded chunks). TESTING.md and PHILOSOPHY.md were already read in full for the immediately preceding independent JSON review; relevant principles revisited here. All five touched MapDB files read whole, including existing test assertions and unchanged serializer methods.

Test-comprehensiveness pass: null exception oracle compares the complete message from the original public JDK null String operation; comparator empty/null path checks every optimized comparator plus reverse and null comparator. Adjacent nonempty/null checks compare the complete exception against the actual supplied comparator. Existing allocation, Unicode/insertion/duplicate/reverse-order, subclass-comparator and finite-heap tests remain unchanged.

Adversarial pass found a separate potential subclass dispatch issue at SerializerString.java:86: explicit natural-comparator search invokes the receiver's overridable direct-search method. A public-API probe is compiling against fresh default/fixed serializer source overlays to distinguish a real observable ordering change from an internal refactor. Root notified before any source change.

## Reading and whole-file inventory

Read CODE_REVIEW.md IN FULL again for this review (236-line current local copy, lines 1–80, 81–158, 159–236). TESTING.md (1,064 lines) and PHILOSOPHY.md (99 lines) had already been read IN FULL in this invocation's preceding JSON review; revisited public API, full-message, TDD, compatibility, ownership and scale principles here. Read MapDB README.md in full. No local AGENTS.md, ARCHITECTURE.md or docs/ exists. Prior r262 review was read in full in the preceding item and its MapDB finding verified here.

Every PR-touched file read whole:

- src/main/java/org/mapdb/serializer/SerializerString.java
- src/test/java/org/mapdb/serializer/SerializerStringEmptyNullSearchTest.java
- src/test/java/org/mapdb/serializer/SerializerStringNonemptyNullSearchTest.java
- src/test/java/org/mapdb/serializer/SerializerStringNaturalSearchWorkTest.java
- src/test/java/org/mapdb/serializer/SerializerStringSearchAllocationTest.java

Also read GroupSerializer.java, SerializerStringDelta.java and SerializerStringOrigHash.java and the Serializer.compare default, to verify the public search surface and predefined comparator behavior. Compared original complete production diff against origin/release-3.1.

## Pass 1 — test comprehensiveness

The requested null-key regression is covered well. EmptyNullSearchTest pins NPE class and full JDK diagnostic for the two-argument direct call, and -1 for empty comparator calls across STRING, DELTA, ORIGHASH, naturalOrder, reverseOrder and null comparator. NonemptyNullSearchTest pins exact exception type/message from each supplied comparator for a null query in nonempty storage. Their oracle uses real public JDK/comparator calls, no mocks or reflection. It deliberately permits the JDK's actual pre-helpful-NPE null message versus newer helpful text, rather than forcing one JDK release's wording everywhere.

Existing tests are unchanged by this follow-up. They retain all iteration counts, exact index assertions, Unicode/NUL/supplementary values, empty/duplicate/prefix insertion cases, reverse order, custom subclass comparator ordering, allocation ceilings and fixed heap/workload. Native Java/Maven test layout matches the repository's actual runner; no dormant .kts file is substituted.

**One neighboring gap was found:** a subclass that overrides the two-argument search is not covered. Existing aSubclassComparatorKeepsItsOrdering overrides only compare() and passes the subclass itself as comparator; this avoids the fast natural-comparator route. Consequently it cannot detect the dispatch defect described in the implementation pass.

Principles: CODE_REVIEW.md “A Dearth of Test Coverage,” “Tests Must Only Exercise the Public API,” “Weakening an Existing Test”; TESTING.md “Ultrathink: Are the Tests Comprehensive?”, “Error and Warning Assertions,” and “Bug Fix Testing Workflow.”

## Pass 2 — adversarial code review

### Finding M2 — explicit natural comparator can be replaced by a subclass's direct-search ordering

**Location:** src/main/java/org/mapdb/serializer/SerializerString.java:84–86, particularly the virtual call on line 86.

**Mechanism:** The three-argument overload recognizes an explicit natural comparator but then invokes the receiver's overridable two-argument valueArraySearch. A valid subclass can override the latter for its own ordering. That override now controls an inherited call which explicitly requested a different comparator; the old comparator overload used the supplied comparator itself.

**Concrete public-API reproduction:** Create a SerializerString subclass whose compare and two-argument search both use String.CASE_INSENSITIVE_ORDER. Its direct search reads stored values using valueArraySize/valueArrayGet and runs Arrays.binarySearch with that ordering. Store {"a", "b"} through valueArrayFromArray (correctly sorted under both orderings). Query "A" via inherited valueArraySearch(stored, "A", Comparator.naturalOrder()). Arrays.binarySearch with natural order and the old library source return -1. The reviewed head returns 0 because the subclass's case-insensitive direct search runs instead.

A scratch probe was compiled against the fresh clone's default and reviewed SerializerString sources as isolated class overlays, using the existing published MapDB artifact/dependency classpath solely for API linkage. No repository source was edited. Artifacts are under lane-root/evidence/mapdb-review-probe/: SubclassSearchProbe.java, old.log, fixed.log.

Old source output (exit 0):

```text
Explicit natural comparator: expected=-1, actual=-1
```

Reviewed head output (exit 1):

```text
Explicit natural comparator: expected=-1, actual=0
Exception in thread "main" java.lang.AssertionError: The explicit comparator must determine inherited comparator-search ordering
    at SubclassSearchProbe.main(SubclassSearchProbe.java:21)
```

This is a public ordering regression, not an internal-method preference. Principles: CODE_REVIEW.md “Silent Contract Changes to an Existing API,” “This List Is Not Exhaustive,” and “A Dearth of Test Coverage”; PHILOSOPHY.md “Reproduce a Bug Before You Fix It.” Root was notified with the proof before any fix. A private static natural-search helper shared by the two overloads would avoid receiver dispatch while retaining the allocation reduction; root owns adding the committed failing regression test and any fix.

### Other implementation checks

The requested null restoration is otherwise correct. The direct null-only key.toCharArray() happens before the keys cast, preserving the original operation/order and complete JDK exception diagnostic without allocating on nonnull searches. Excluding null keys from comparator identity routing preserves the empty -1 result and the original nonempty comparator failure, including caller comparators with their own null handling. The ordinary binary search's stored-char minus query-char sign, prefix-length comparison, midpoint and insertion-point encoding agree with the old natural-order comparator.

No input array or character storage is mutated; serialization/deserialization/get/update/put/delete formats and operations are unchanged. Search adds no retained object, shared state, thread/lifecycle owner, or persistence rule. Custom non-predefined comparators still receive real Strings through the old comparator loop. No reflection, extra resource cap, timeout increase, assertion reduction or production change appears in the diff.

## Variable inputs and scale coverage

| Touched path/input | Scale/bound coverage |
|---|---|
| Natural string search, variable key length | SerializerStringSearchAllocationTest.largeSearchFitsTheExistingValuesAndQuery: 4 Mi-character non-Latin query plus stored char array, 24 MiB child heap, 20 searches, all 3 serializers × 2 call forms |
| Natural comparator search across nodes | SerializerStringNaturalSearchWorkTest: 128 stored values with 8,192-character prefixes, 1,024 queries, exact indices, all 3 serializers × 3 call forms, 1 MiB allocation acceptance target |
| Ordering and insertion across variable strings | Existing ordering scenario covers empty/NUL/prefix/supplementary/high character values, missing matches, duplicates, reversed order and empty arrays |
| Null input surface | New empty/nonempty null scenarios through public API; real JDK/comparator exception oracle |
| Receiver override versus supplied comparator | Missing committed test on reviewed head; M2 public probe proves this gap |

Applies CODE_REVIEW.md “Unbounded Inputs and Variable-Size Data Without a Scale Test,” TESTING.md “Extreme-Condition Testing,” and “Test Verdicts Must Be Hardware-Independent.” Allocation counts are the investigation's explicit acceptance target, not a new general MapDB contract. No growing queue/cache/history was added.

## Evidence and outcome

Reviewed root's completed null logs: old-source null tests pass; original PR source fails full-message assertions; restored null tests pass all 6 cases. The root reports its broader targeted set passes 18 tests. I did not run or duplicate a full/heavy suite; root owns the final exact-head native suite and CI limitation note. No claim that these changes resolve the entire downstream manager timeout is made.

**Review result at 9b27bad49ee038aa3eb3fdefa3bdfad301934632: one confirmed adjacent ordering defect (M2), requested null behavior otherwise correct.** Root has the reproducer and will fix test-first. A final clean verdict requires reviewing that fix and its committed test. Fresh review checkout is clean, all probe processes exited, and no push/merge/queue/publish/deploy/production operation occurred.

## Final-head re-review — 2026-12-02

Requested follow-up: independently review c3357ca1e36f8e7d6a31e3a0786b77bf77eb1a8a after the committed subclass regression test and private static natural-search helper fix.

- [x] Fetch/rebase review clone, confirm exact final head, re-read CODE_REVIEW.md in full and every touched file whole.
- [x] Separate test re-review: baseline/red/revert/green evidence, public contract and adjacent coverage.
- [x] Separate implementation re-review: helper dispatch, null diagnostic, custom comparator behavior, ordering, ownership/scale.
- [x] Record M2 disposition and final verdict, verify clean checkout and no remaining processes.

### Final re-review reading and snapshot

OBSERVED 2026-12-02 04:59 UTC: fetched the existing review clone, rebased it onto origin/fix/r258-natural-string-search-work and origin/release-3.1, and verified exact HEAD c3357ca1e36f8e7d6a31e3a0786b77bf77eb1a8a. No local changes remain. Re-read CODE_REVIEW.md IN FULL for this re-review (236 lines, three complete bounded chunks). TESTING.md and PHILOSOPHY.md were already read in full as recorded above; reapplied the TDD, public API, full-message, compatibility, scale and test-strength principles.

Every final PR-touched file was re-read whole, not just the additional diff:

1. src/main/java/org/mapdb/serializer/SerializerString.java
2. src/test/java/org/mapdb/serializer/SerializerStringEmptyNullSearchTest.java
3. src/test/java/org/mapdb/serializer/SerializerStringNonemptyNullSearchTest.java
4. src/test/java/org/mapdb/serializer/SerializerStringNaturalSearchWorkTest.java
5. src/test/java/org/mapdb/serializer/SerializerStringSearchAllocationTest.java
6. src/test/java/org/mapdb/serializer/SerializerStringSubclassSearchTest.java

### Re-review pass 1 — test comprehensiveness

**Clean.** The new test is a public caller subclass with its own case-insensitive compare and direct search. It checks six queries (A/a/B/b/C/c), confirming the subclass's direct search and explicit custom comparator retain their own ordering, then verifies all four recognized natural comparator identities use natural ordering. This covers matches, missing values and insertion points across both original and newly added routes. Existing null, Unicode, duplicate, reverse-order, heap and allocation assertions remain intact. There is no reflection, mock, private API access, timeout increase or iteration/workload reduction.

The test was committed before the fix in https://github.com/CodexCoder21Organization/mapdb/commit/2e395094d786fd25b94dff297becfb9322e00fce. Verified root logs: mapdb-subclass-old-red-check.log passes old default source; mapdb-subclass-pr-red-check.log fails the prior source at expected -1 versus actual 0; mapdb-subclass-red-again.log fails the same assertion after restoring the old virtual dispatch; mapdb-subclass-green-restored.log passes restored code. mapdb-final-focused.log reports all 19 focused tests passing. These are root's executions, independently read here.

Principles applied: CODE_REVIEW.md “A Dearth of Test Coverage,” “Weakening an Existing Test,” “Tests Must Only Exercise the Public API”; TESTING.md “Bug Fix Testing Workflow” and “Ultrathink: Are the Tests Comprehensive?”. The regression found in the first pass is fixed test-first, and the adjacent dispatch surfaces are now explicitly covered.

### Re-review pass 2 — adversarial implementation

**Clean. M2 is closed.** Both public overloads now call a private static naturalValueArraySearch helper for their natural-order work. The three-argument overload therefore cannot dispatch into a receiver subclass's unrelated two-argument override. The public direct overload keeps the null-only key.toCharArray() guard before the helper, preserving the original exception operation and diagnostic. The comparator fast path still requires a nonnull query and an exact recognized comparator identity; every caller comparator outside those identities uses the unchanged comparator loop with real Strings. A subclass can still override either public operation intentionally; the fix removes only the unintended cross-overload call.

Re-checked neighboring paths: the binary-search algorithm itself was moved unchanged, so comparison sign, prefix comparison, midpoint choice and insertion-point encoding retain the previously reviewed behavior. The helper has no virtual receiver call, allocation, retained state or shared mutable state. No serializer/storage representation, callback, comparator invocation or resource ownership changed. The earlier variable-input/scale inventory remains applicable; its formerly missing receiver-override row is now covered by SerializerStringSubclassSearchTest.

Principles applied: CODE_REVIEW.md “Silent Contract Changes to an Existing API,” “This List Is Not Exhaustive,” “Unbounded Inputs and Variable-Size Data Without a Scale Test”; PHILOSOPHY.md “Fix the Root Cause, Never Mask the Symptom” and “Reproduce a Bug Before You Fix It.”

Independently reran this reviewer's original small public-API probe against the final clone's SerializerString source (isolated scratch class overlay, no repository edit or heavy build). It now exits 0 and prints:

```text
Explicit natural comparator: expected=-1, actual=-1
```

Evidence: lane-root/evidence/mapdb-review-probe/final.log. The earlier fixed.log records the old failing result for the same probe. All probe subprocesses exited.

### Final finding disposition and limits

| Item | Disposition at c3357ca1e36f8e7d6a31e3a0786b77bf77eb1a8a |
|---|---|
| M1 requested empty/null direct and comparator behavior | Closed; original exact direct exception operation retained; empty comparator result remains -1; full-message public tests retained |
| Adjacent nonempty/null comparator diagnostic | Closed; null bypasses optimized natural routing, preserving the supplied comparator's failure; tests retained |
| M2 receiver override controls an explicitly supplied natural comparator | Closed by static helper plus committed public-API regression, red/reverted-red/restored-green evidence and independent original-probe green |
| Other test or implementation finding | None found in the final two passes |

The root's exact-head full native Maven suite was still running when this re-review completed; its result and the requested CI-does-not-run-tests note remain root's final verification responsibility. This clean source/test verdict does not substitute for that suite and makes no claim that the whole downstream manager timeout is resolved. No source edits, remote writes, push, merge, queue, publishing, deployment, production change or duplicate full suite occurred. The fresh review checkout is clean and this reviewer has no remaining background processes.
