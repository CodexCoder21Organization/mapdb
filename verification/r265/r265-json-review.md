# JSON-java independent review

Target: https://github.com/CodexCoder21Organization/JSON-java/pull/1 at 984fe4c. Read-only review; no source edits, push, merge, publish or production operations.

## Plan
- [x] Fresh-clone and read repository instructions, required engineering documents, and prior review in full.
- [x] Test-comprehensiveness pass: read every PR-touched file whole; verify unchanged assertions/workload and new allocation/Writer-failure coverage.
- [x] Adversarial code pass: inspect whole production files and diffs for public behavior, ownership, failure and scale issues.
- [x] Record complete file/document inventory, findings with principles/evidence, and final verdict.

## Progress
2026-12-02 04:44 UTC — OBSERVED: Review started; no commands affecting repositories yet.

04:47 UTC — OBSERVED: Fresh clone workspace/json-review is at 984fe4c054c1791c411bd52c12ec348e4fb337e3. No AGENTS.md or ARCHITECTURE.md exists. Read all eight PR-touched Java files whole (production JSONObject + JSONTokener; six test classes). Read original production diff and the exact b7d497a-to-984fe4c test edit.

Test-comprehensiveness pass: no finding so far. The revised page scenario retains all original loop counts, fixture lengths and full-value assertions; its only removed verdict is the explicitly rejected 30-second annotation, replaced by the authorized per-page allocation budget. Writer failure test verifies partial acceptance in all three literal chunk positions; exception identity/full message, exact output prefix, earlier chunks and no later write/flush/close are asserted. Native test discovery is consistent with existing Java/Maven repository layout.

OBSERVED: Root full-suite log says 857 tests, zero failures/errors, six pre-existing skips on the reviewed head. Read root old-code assertion log (1,384,624 >1,015,040 at page 0) and candidate Writer log (3 passed). These runs were executed by root, not repeated here.

Adversarial code pass in progress: unchanged escape switch, bounded literal helper and IOException propagation checked; complete parser cursor/Reader/subclass/close paths checked. No new behavior defect found.

## Completed reading and file inventory

Engineering documents read IN FULL: DocumentationRepository architecture/TESTING.md (1,064 lines; full text supplied in the inherited session and relevant sections revisited locally), CODE_REVIEW.md (236-line current local copy, read in three bounded chunks), PHILOSOPHY.md (99-line current local copy, read in bounded chunks). Also read r262-findings.md in full. Repository reading: README.md, CONTRIBUTING.md, CODE_OF_CONDUCT.md, and every docs/ document (CONTRIBUTING.md, FILES.md, NOTES.md, RELEASES.md, SECURITY.md); no AGENTS.md or ARCHITECTURE.md exists.

Every PR-touched file was read whole, including unchanged sections and pre-existing assertions inside edited files:

- src/main/java/org/json/JSONObject.java (3,714 lines; re-read the one truncated middle segment separately)
- src/main/java/org/json/JSONTokener.java (698 lines)
- src/test/java/org/json/junit/JSONObjectGenericWriterHeapTest.java
- src/test/java/org/json/junit/JSONObjectLiteralWriterWorkTest.java
- src/test/java/org/json/junit/JSONObjectWriterBoundaryTest.java
- src/test/java/org/json/junit/JSONObjectWriterFailureTest.java
- src/test/java/org/json/junit/JSONTokenerLiteralAllocationTest.java
- src/test/java/org/json/junit/JSONTokenerStringSpanTest.java

Original production changes were compared with origin/master; the review-follow-up edit was separately compared with b7d497a95ec8387e8a5bd148e774d55f3980be82. The clone remains clean.

## Pass 1 — test comprehensiveness

**Verdict: clean for the requested review findings.** No further test change requested.

J1 is closed by JSONTokenerStringSpanTest.java:165–216: the 600-page loop, 6,000 entries, 120,000 errors, 2,000-character strings, every full string equality check, entry/error counts and test-name checks remain. Only fixture serialization is moved outside the measured parse operation. The count has an explicit input-sized budget (1,015,040 bytes/page); no machine-speed branch or wall-clock pass/fail criterion remains in that scenario. The required bean capability fails explicitly rather than skipping the assertion. Baseline source fails the numerical assertion rather than a deadline: root/json-page-old-red.log shows 1,384,624 bytes on page 0 against 1,015,040. Candidate root/json-page-green.log passes. These are root's executed runs; this review verified their logs, not a separate execution.

Principles applied: CODE_REVIEW.md “Hardware-Dependent Test Bounds,” “Weakening an Existing Test,” and “Tests Must Only Exercise the Public API”; TESTING.md “Test Verdicts Must Be Hardware-Independent” and “Ultrathink: Are the Tests Comprehensive?”. The brief expressly allows allocation counting, overriding the general documentation preference against pinning internal allocations. This remains an optimization acceptance target for this workload; it is not asserted as a general JSON API allocation guarantee. Existing finite-heap tests continue to cover the caller-facing bounded-memory property.

J2 is closed by JSONObjectWriterFailureTest.java:28–77. A caller-owned Writer accepts the opening quote and zero, one or two complete literal chunks, then accepts exactly 17 characters of the next literal write and throws the same named IOException object. Assertions cover that exact exception identity and full message; partial-batch execution; complete preceding writes; the complete accepted prefix; and zero subsequent write, flush or close calls. Thus a swallowed/wrapped failure, a trailing quote or escaped tail written after failure, or ownership changes cannot satisfy the test. Existing boundary tests separately verify successful complete output, Writer identity, 8,191/8,192/8,193 boundaries, partial final chunks, quotes/newlines and </ escaping.

Principles applied: TESTING.md “In-Memory Implementations for Error Simulation,” “Error and Warning Assertions,” “Failure Injection and Crash Recovery”; CODE_REVIEW.md “A Dearth of Test Coverage.” The test Writer is a real memory sink with a deliberate partial-write fault, not a mock. All new assertions use public APIs and caller-owned state.

No existing heap, iteration count, payload or assertion was weakened. Replacing the explicitly rejected timing verdict is the user-authorized test correction. Native Maven/JUnit layout is appropriate here because no kompile runner/build.kts exists; inert .kts files would not run and new infrastructure was expressly excluded.

## Pass 2 — adversarial implementation review

**Verdict: clean.** No production output, cursor, ownership or exception regression found in the complete original PR change. This follow-up head changes tests only.

- JSONObject.quote's escape switch remains unchanged. Ordinary spans are flushed before each escape, literalStart advances after it, the remaining literal span is flushed before the final quote, and c/b still track adjacent characters for </ escaping. The helper limits every String write to 8,192 characters, reducing generic Writer's temporary buffer from whole-span size to bounded size. It does not catch IOException, flush, close or replace the caller's destination. Thus a partial write exits immediately through the same exception instance.
- JSONTokener's shortcut is limited to exact JSONTokener instances constructed from immutable String input, with no pending backtrack and no EOF. Reader inputs and subclass next() overrides retain their old path. Literal validation rejects backslash, CR, LF and NUL so the normal decoder retains error locations and escape handling. Successful StringReader.skip advances the reader and diagnostic index/character/previous quote consistently. The reader is known to be a StringReader on that path; no user Reader can enter it. EOF/NUL disables the shortcut, protecting recovery when physical and diagnostic cursors diverge. close releases source in finally and preserves the underlying Reader close call.
- Existing JSONObject reflection/regex paths are unchanged by this PR. No new reflection, shared mutable state, concurrency promise, lifecycle owner, persistence format or public hook is introduced.

Principles applied: CODE_REVIEW.md “Silent Contract Changes to an Existing API,” “Written Justifications Deserve Extra Scrutiny,” “This List Is Not Exhaustive”; PHILOSOPHY.md “Fix the Root Cause, Never Mask the Symptom,” “Reproduce a Bug Before You Fix It,” and “Measure Performance, Never Speculate About It.” Review does not infer that the manager's whole timeout is resolved; this PR's measured parser/Writer work reduction is a narrower claim.

### Variable-sized touched paths and scale coverage

| Path/input | Growth under test | Committed test |
|---|---|---|
| String literal parsing | 12 Mi-character non-Latin string plus retained 44 MiB caller payload, 128 MiB child heap; all returned characters checked | JSONTokenerStringSpanTest.readsLargeValueWithinChildHeap |
| Repeated large pages | 600 complete pages, 120,000 errors, exact full values and per-page parse allocations | JSONTokenerStringSpanTest.readsLargeStringPagesWithinAllocationBudget |
| Closed tokenizer retention | Four closed tokenizers with large inputs retained by caller, finite heap, subsequent closed reads rejected | JSONTokenerStringSpanTest.closedTokenizersReleaseStringInputs |
| Literal parsing allocations | 256 1-KiB literals, full-value equality and explicit count target | JSONTokenerLiteralAllocationTest |
| Generic Writer buffering | 4 Mi-character non-Latin string, 10 MiB retained caller payload, 24 MiB child heap; every emitted character checked | JSONObjectGenericWriterHeapTest |
| Writer work/chunk boundaries | 1-KiB call count; 8,191/8,192/8,193 chunks with and without escapes; complete exact output | JSONObjectLiteralWriterWorkTest / JSONObjectWriterBoundaryTest |
| Partial-write failure | Three fault positions in a >16-KiB literal, including the final short batch; unchanged exception and stopped writes | JSONObjectWriterFailureTest |

This satisfies CODE_REVIEW.md “Unbounded Inputs and Variable-Size Data Without a Scale Test” for the paths modified here. No growing history cache, queue or retained projection was added by this PR.

## Evidence and limits

Root's final full-suite log on the reviewed head reports 857 tests, 0 failures, 0 errors and 6 existing skips. No full suite or heavy build was launched by this reviewer. The old generic-writer implementation's passing heap test is not counted as old-code failure: that test guards the unbounded intermediate batching variant, as r262 already established. Root is additionally checking five failure-handling mutations; those results should accompany the PR evidence.

CI still requires the explicit limitation note requested by the user: the checks do not execute the native Maven suite. This review neither adds CI infrastructure nor treats a no-build.kts check as test evidence.

## Final evidence checkpoint — 2026-12-02 04:48 UTC

Read all five completed root mutation logs. Each injected source variant fails all 3 Writer parameter cases for the intended reason: swallowing fails assertThrows; wrapping fails assertSame; writing after failure fails the exact prefix assertion; flushing fails its zero-count assertion; closing fails its zero-count assertion. No source file in either the reviewed clone or root's repository checkout was changed for those overlays.

Read root/json-page-red-again.log: restoring old source again fails the same allocation assertion (1,384,624 >1,015,040). Read root/json-page-green-restored.log and root/json-page-green-utf16.log: both report 1 test, 0 failures; the latter also verifies the fixed budget with compact strings disabled. These executed results strengthen the line-by-line test assessment above.

Completion audit: fresh clone/read requirements done; separate test-comprehensiveness pass clean; separate adversarial implementation pass clean; full touched-file inventory, variable-input coverage, ownership/failure reasoning and observed local-suite result recorded. No finding remains in this review. Root still owns final PR descriptions and exact-head CI limitation reporting. No source modifications, push, merge, queue, publication, deployment, production operation, full-suite duplicate or background process was started by this reviewer.
