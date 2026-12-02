# Handoff: finish final MapDB native verification and record full-suite counts

Written 2026-12-02. **RE-VERIFY: this is a write-time snapshot. Recheck both PR URLs with GitHub and each remote branch with git ls-remote before acting. Local build outputs are disposable.**

## Design decisions in force

The owner requested “close the review findings on the two upstream library PRs (MapDB, JSON-java; no merge, no publish)”. The original lane had a 120-minute budget. Standing instructions remain: “Do NOT merge, enqueue, publish artifacts, deploy, or change production.” Do not raise repository test timeouts, reduce iterations, weaken/skip/delete assertions or tests. Keep all source changes on the existing PR branches. The parent usage-chart handoff is context only and must not be claimed/completed for this narrower task.

## Mission summary

Finish the full native MapDB verification on the reviewed final source, then replace the explicitly pending count in its existing PR description with the actual complete result. Both requested library review fixes and the extra MapDB ordering finding are already committed, pushed and independently reviewed. JSON-java is complete for this brief, including its final native suite and PR description. No merge, release, consumer adoption or production action is authorized.

Why: the two library PRs remove measured allocation discovered while the owner’s 2026-11-20 per-conversation usage-chart manager test exceeded its deadline. Related manager work: https://github.com/CodexCoder21Organization/AiCliSupervisorManagerEmbedded/pull/103 . This effort does not claim that entire manager timing problem is resolved.

## Found and done

1. MapDB original direct search changed null-call error text from String.toCharArray to String.length. Its natural-comparator shortcut also changed an empty/null query from -1 to an exception. Preserve the old direct exception operation and full JDK diagnostic; null keys now use the unchanged comparator loop. Separate empty/null and nonempty/null scenarios cover all three predefined serializers. Default source passes, original PR source fails assertions, fixed source passes; reverting restores six reds and restoring passes.
2. Independent review found another real issue: explicit natural comparison called an overridable direct-search method. A subclass with case-insensitive direct search returned 0 for stored [a,b], query A, even with explicit natural order; the old source returns -1. A committed failing test came first, then a private static natural-search helper removed the unintended virtual dispatch. The test checks six queries, all four predefined natural comparator identities and positive direct/custom subclass ordering. Reverting only this helper restores the -1/0 assertion failure; restoring passes. Reviewer independently reran its original probe successfully.
3. MapDB final focused source suite passes 19 cases, including all nine existing allocation forms, existing complete ordering/heap scenarios, six null cases and the subclass scenario. Existing MapDB tests were not edited. Main/test Kotlin and Java compilation succeeded at the final source head.
4. JSON replaced only the page test’s host-dependent 30-second verdict with per-page ThreadMXBean allocated-byte assertions. All 6,000 entries, 120,000 errors, 2,000-character values and full output assertions remain. Old source fails page 0 at 1,384,624 bytes versus the 1,015,040-byte target; candidate/restored source passes, including compact strings disabled; reverting fails again. This is the user’s explicit optimization acceptance target, not a general JSON allocation guarantee.
5. JSON adds a real memory Writer that accepts 17 characters of a literal batch before throwing a caller-owned IOException, after zero/one/two preceding complete chunks. It verifies exception identity/full message, exact accepted prefix and zero later write/flush/close calls. All three pass. Swallow/wrap/write-after/flush/close mutations each fail all three cases. Production code already propagated the failure correctly; the finding was missing committed coverage.
6. JSON complete native suite: 857 tests, zero failures/errors, six pre-existing skips on its final head. Its PR description contains the exact count, unchanged workload, sole existing-test edit accounting, fault/reversion evidence and CI limitation.
7. Separate test-comprehensiveness and code review passes read TESTING.md, CODE_REVIEW.md and PHILOSOPHY.md in full, plus every touched file whole. Final source reviews are clean. The only new review finding (subclass dispatch) was fixed test-first, then neighboring overload paths checked.

## Remaining verification

The final bounded run reached its 06:32 UTC controller deadline and returned 124. It reported **3,766 completed tests, zero failures, zero errors and five existing skips**, but did not complete the default suite. No full final-head MapDB pass is claimed. The whole owned process group was confirmed stopped. Additional verification time is the only remaining brief item; code/test/review changes are complete.

The first standalone full native MapDB run ended after 33:54 at 2026-12-02 05:51:58: 3,786 reported tests, zero assertion failures/errors, five skips, then shell “Killed” and Surefire’s “forked VM terminated without properly saying goodbye.” No complete pass is claimed. The container memory counter showed oom_kill=1; kernel logs were unreadable, so memory pressure is an inference, not a PID-specific proved diagnosis. The Java executable currently estimates a 2.50 GiB default maximum heap. The interrupted fork had no explicit heap options.

The controlled replacement runs the same unfiltered default native suite, unchanged POM parallelism/assertions/inputs/iterations/test deadlines/fixed constrained-child heaps, with an explicit lower overall fork cap:

    mvn -s <Maven-Central-mirror-settings> -B -e -Dargline=-Xmx1g surefire:test

It uses the exact-head locally compiled main/test classes. If a new clone is required, read README first, fetch/rebase origin/release-3.1, compile normally with Maven, then run the entire native suite. The lane split cold compilation and test execution into separately bounded stages; it did not change repository test deadlines or use CI as a debugging loop. No code fix has been guessed for the process-ending event.

## Relevant PRs and refs

| Repo | Branch | Remote source head | PR | State |
|---|---|---|---|---|
| MapDB | https://github.com/CodexCoder21Organization/mapdb/tree/fix/r258-natural-string-search-work | c3357ca1e36f8e7d6a31e3a0786b77bf77eb1a8a | https://github.com/CodexCoder21Organization/mapdb/pull/1 | Open; compilation and 19 focused cases pass; complete final native result pending |
| JSON-java | https://github.com/CodexCoder21Organization/JSON-java/tree/fix/bulk-string-token-reading | 984fe4c054c1791c411bd52c12ec348e4fb337e3 | https://github.com/CodexCoder21Organization/JSON-java/pull/1 | Open; full suite 857/0 failures/0 errors/6 existing skips; reviews and description complete |
| Verification evidence | https://github.com/CodexCoder21Organization/mapdb/tree/evidence/r265-upstream-review-verification | Read exact snapshot SHA from the final MapDB PR description / git ls-remote; this file cannot contain its own commit hash | No PR; do not merge this evidence branch | Raw red/green/revert/mutation/native logs, thread snapshots, both review reports and findings under verification/r265/ |

Deployed or published but unmerged: **none**. This lane ran only local compilation/tests and GitHub reads, branch pushes and PR description updates; no publish, deploy, merge or enqueue command ran. Binary outputs/dependency caches are deliberately excluded from the evidence branch.

## CI

MapDB final head had zero check runs, zero Actions runs and zero Actions artifacts. JSON final head had two successful kotlin.build checks, both explicitly saying “no build.kts found in repository”; zero Actions runs/artifacts. Neither CI executes the native Maven suite. Both PR descriptions explicitly state this. Do not add new CI infrastructure for this brief or treat those badges as test evidence.

## Next steps

1. Re-verify PR state/head and remote refs. Both library PRs must stay open/unmerged unless the owner separately changes the standing rule.
2. Obtain one complete final-head native MapDB result with all default tests, and preserve the exact command/counts. Do not reuse a failed/incomplete native attempt as a complete result, weaken tests, increase their timeouts or change iteration counts. If an assertion fails, reproduce through the public API and fix it test-first at its source before relying on another full run.
3. Update the existing MapDB PR description’s pending count and any execution limitation honestly. Source changes require full test/code re-review; no source change is currently pending.
4. Verify clean working trees/no stashes/unpushed commits and stop every owned process. No merge, publish, queue, deploy or production work belongs to this handoff.

## Operational details

- Real default branches: MapDB release-3.1; JSON-java master. Use fresh clones in workspace/ and read repo README/instructions/docs. There is no AGENTS.md or ARCHITECTURE.md in either; MapDB has no docs/.
- These are native Java/Maven repositories, with no kompile build.kts runner. New separate scenarios use src/test/java JUnit discovery; inert .kts files would never run. No new CI/build infrastructure was created.
- Required reading: https://github.com/CodexCoder21Organization/DocumentationRepository/blob/main/architecture/TESTING.md ; https://github.com/CodexCoder21Organization/DocumentationRepository/blob/main/CODE_REVIEW.md ; https://github.com/CodexCoder21Organization/DocumentationRepository/blob/main/PHILOSOPHY.md . Read full documents and whole touched files for review.
- Existing test edit: only JSONTokenerStringSpanTest.readsLargeStringPagesWithinBudget was renamed/reworked to readsLargeStringPagesWithinAllocationBudget, replacing the explicitly rejected time verdict. All workload/value assertions remain. MapDB adds three scenario classes; JSON adds one fault scenario class.
- MapDB red checkpoints: https://github.com/CodexCoder21Organization/mapdb/commit/fb1fc3738da809bd43f537bfb94c2aa88185f685 and https://github.com/CodexCoder21Organization/mapdb/commit/2e395094d786fd25b94dff297becfb9322e00fce . Final source: https://github.com/CodexCoder21Organization/mapdb/commit/c3357ca1e36f8e7d6a31e3a0786b77bf77eb1a8a . JSON follow-up: https://github.com/CodexCoder21Organization/JSON-java/commit/984fe4c054c1791c411bd52c12ec348e4fb337e3 .
- GitHub REST calls initially returned stale 403/404 responses; authenticated GraphQL works, and adding a fresh query parameter to REST avoided cached failures. Use the configured git credential helper without printing/storing credentials.
- Handoff service preparation: published handoff-cli 0.0.9 --help succeeds. A bounded 25-second health command returned no response before exit 124; service reachability is unverified. No parent tracking handoff was changed. The current create-handoff skill says central service/no PR; PlanRepository/handoffs/README.md still has a legacy merge exception. The owner’s no-merge rule takes priority, so this fallback evidence/handoff branch has no PR/merge/queue action.
- Parent usage-chart handoff, context only: url://handoff/handoffs/hf-2026-11-20-add-a-per-conversation-stacked-token-dollar-usage-chart-under-quota-available-on-aiclisupervisor-supervisor-pages . Do not claim/complete that broader work based on this narrow verification task.
