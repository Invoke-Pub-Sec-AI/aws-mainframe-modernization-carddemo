# Independent re-review of repaired Java 21 card-record slice

## Decision and reviewed revision

**PASS with explicit residual gaps.** This review independently examined repaired
product head `d12ff54a8b4a59e0b03a82c3d83971d7ff0c8e59`, on the run-owned branch
`codex/run_74f8a5d0942c449d9c98f9cd/card-record-java21`. The worktree was clean at
the start of review, and Git proved that immutable source
`59cc6c2fd7ebd7ef7925cad552a01a4b8b6e4d5e` is an ancestor. No material
correctness, security, or anti-gaming defect was found in the bounded card-record
slice. This is a technical review verdict, not human acceptance or merge
approval.

The review used bounded Project Memory context pack
`project-memory://context-packs/27b9b33b1d98210cba1977cddbd6cedcaf463f5116b04bb098f85557b16ff695`
(digest `27b9b33b1d98210cba1977cddbd6cedcaf463f5116b04bb098f85557b16ff695`).
The pack reported record-limit omissions, so conclusions below rely on direct
repository and executed evidence rather than assuming omitted records.

## Deterministic evidence executed by the re-review manager

All commands were run on 2026-08-29 UTC at the reviewed revision unless noted.

| Criterion | Result |
| --- | --- |
| `java -version` | Temurin OpenJDK `21.0.12` |
| `mvn --batch-mode --no-transfer-progress verify` in `modern/card-records` | `BUILD SUCCESS`; 38 tests, 0 failures, 0 errors, 0 skipped; PMD 7.7.0 passed; SpotBugs reported 0 bugs and 0 errors |
| Packaged JAR round-trip of `AWS.M2.CARDDEMO.CARDDATA.PS` with `IBM1047`, followed by `cmp` | Success; 7,500 input/output bytes; both SHA-256 `b5d968b6865bd48fb45928ef6cacce9b6aacdaec7b51cfcc9819b9fafcaed3e5` |
| Packaged JAR round-trip of `AWS.M2.CARDDEMO.CARDXREF.PS` with `IBM1047`, followed by `cmp` | Success; 2,500 input/output bytes; both SHA-256 `b07ab2e5fa2500501c1dcaffe478ee74c4562a290174020a093dfa6f0e6325d3` |
| Direct JShell probes against compiled classes | Card filler lengths 58 and 60 and null rejected as `LENGTH`; xref lengths 13 and 15 and null rejected as `LENGTH`; valid filler inputs were defensively copied for both models |
| `semgrep scan --config p/java --error --metrics=off modern/card-records/src` | Exit 0; 60 rules, 11 tracked Java targets, 0 findings; four test files ignored by Semgrep configuration were explicitly reported |
| `gitleaks detect --source . --no-banner --redact --exit-code 1` | Exit 0; 17 commits and approximately 3.73 MB scanned; no leaks found |

The packaged comparison exercises the executable JAR, strict CLI path, parser,
validator, serializer, and real repository fixtures. The unit suite separately
executes all 50 card and all 50 xref records byte-exactly.

## Source and repair inspection

`app/cpy/CVACT02Y.cpy:4-11` declares widths
16/11/3/50/10/1/59 (150 bytes), while `app/cpy/CVACT03Y.cpy:4-8` declares
16/9/11/14 (50 bytes). These match the boundaries in
`CardRecordCodec.java:13-17` and `CardXrefRecordCodec.java:8-9`; serializers place
filler after offsets 91 and 36 respectively.

The repaired `FixedWidth.requireBytes` rejects null and non-exact lengths and
clones accepted arrays. `CardRecord.withFiller` requires 59 bytes and
`CardXrefRecord.withFiller` requires 14. Tests at
`CardRecordCodecTest.java:64-73` and `CardXrefRecordCodecTest.java:25-29` cover
short, long, null, and defensive-copy behavior. Direct manager probes reproduced
each rejection and copy invariant against compiled Java 21 classes. The prior
filler finding is therefore closed.

The models defensively copy original and filler bytes and include filler in
their unchanged comparisons. Text edits are strict-width and strict-encoding;
sensitive PAN/CVV access and rendering are constrained and error text is
redacted. The CLI uses distinct paths, rejects symlinks and aliases, creates a
restricted temporary file where POSIX attributes exist, requires an atomic
publish, and cleans failed temporary output.

The pull-request workflow triggers on every `pull_request`, grants only
`contents: read`, installs Java 21, and runs Maven `verify` in the scoped module.

## Anti-gaming and integrated-coverage review

- No `@Disabled`, `@Ignore`, `skipTests`, or `maven.test.skip` control was found.
- No production source refers to the repository fixture or golden-data paths.
- Compatibility is not supported only by generated data: real immutable
  repository EBCDIC fixtures drive 100 byte-exact round trips; synthetic tests
  cover field boundaries, malformed records, encoding, filesystem failures,
  redaction, and filler edits.
- The source-to-head diff adds the modern slice, tests, CI, and documentation;
  it does not delete legacy tests or weaken existing coverage.
- Copybook widths, codecs, models, CLI, tests, provenance, architecture, plan,
  operations, and build evidence compose around the same 150/50-byte contracts.
- A bounded worker independently inspected code, tests, security, CI, and
  anti-gaming concerns. The manager personally reviewed its source-located
  findings and independently executed the required deterministic criteria.

## Evidence tier, advisories, and residual gaps

The strongest behavior evidence is **executed field- and byte-exact fixture
parity** for the 100 repository IBM1047 records, plus Java 21 compile/test and
advisory static-analysis evidence. It is not executed COBOL-oracle parity. No
z/OS/COBOL/VSAM runtime or production CCSID oracle was available, so host
behavior, VSAM access/order, and production equivalence remain needs-human or
future-oracle evidence. Human acceptance remains pending.

Non-material advisories retained for transparent follow-up:

1. `actions/checkout@v4` and `actions/setup-java@v4` are mutable major-version
   tags rather than commit-pinned supply-chain references.
2. CLI validation and later input open/publish are separate filesystem actions.
   A hostile actor able to mutate paths concurrently could create a TOCTOU
   condition; deployment should use trusted, non-shared directories or harden
   path handling if adversarial local writers are in scope.
3. Unit tests reject malformed filler edits and direct probes confirm valid
   defensive copying, but no unit test serializes a *changed valid-length*
   filler and asserts its exact offset. Source inspection shows the correct
   offsets; adding that test would improve regression depth.
4. Semgrep's selected Java rules ignored four test files; those tests were
   covered by Maven execution and manual review, but not by that static ruleset.
5. PMD, SpotBugs, Semgrep, and Gitleaks are not a complete dependency or supply-
   chain vulnerability assessment. Existing documentation records unavailable
   dependency-scanner and non-POSIX ACL limitations.

This bounded Java slice has no GUI, so screenshot evidence is not applicable.
Repository-hosted exact-head checks, reviews, and branch protection are separate
delivery observations owned by the root PM; this local review does not invent
or infer them.
