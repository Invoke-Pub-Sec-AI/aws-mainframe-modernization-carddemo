# Dependency-aware implementation plan

## Scope and controls

This plan realizes [`../architecture/target-architecture.md`](../architecture/target-architecture.md)
for source `59cc6c2fd7ebd7ef7925cad552a01a4b8b6e4d5e`. Work occurs only on the prepared
run-owned branch. Each wave is a focused commit after its checks pass. Do not modify
legacy COBOL/JCL/data, guess an EBCDIC CCSID, merge the PR, or treat tool completion as
human acceptance.

## Ordered waves

### Wave 0 — branch and build scaffold

- Inputs: immutable base SHA and repository intake evidence.
- Allowed roots: run-owned branch; `pom.xml`, modern Java source/test root, and later CI
  workflow as explicitly authorized by the root PM.
- Outputs: Java 21 Maven project with pinned compiler, Surefire, PMD, and SpotBugs plugin
  configuration and no application behavior yet.
- Dependencies: repository-delivery branch preparation at exact base SHA.
- Acceptance: clean status before work; `mvn test` executes on Java 21; dependency tree
  and effective build are reviewable; no legacy files changed.
- Integration check: record base SHA, branch, Java/Maven versions, and commit SHA.

### Wave 1 — layouts and lossless codecs

- Inputs: `CVACT02Y.cpy`, `CVACT03Y.cpy`, JCL key definitions, architecture ADR-001/003.
- Allowed roots: modern main/test Java sources and bounded fixtures.
- Outputs: immutable layout constants, card/xref models, ASCII field accessors, exact-size
  parsers, byte-exact serializers, typed structural errors.
- Dependencies: Wave 0.
- Acceptance: all offsets and total lengths asserted; short/long/null inputs rejected;
  leading/trailing spaces and all filler bytes survive; defensive-copy tests pass;
  ASCII fixture and opaque EBCDIC sample chunks round-trip byte-for-byte without an
  EBCDIC text claim.
- Integration check: `mvn test` and diff review prove no platform-default charset use.

### Wave 2 — explicit validation policy

- Inputs: copybook `PIC 9` slices and ADR-002.
- Allowed roots: validation/model tests and implementation.
- Outputs: structured violations and a baseline digit validator, separately callable
  from parsing.
- Dependencies: Wave 1.
- Acceptance: each numeric slice has positive/negative/boundary tests; parser still
  round-trips malformed semantic bytes; errors omit CVV/full PAN/raw records; unsupported
  date/status/card rules are absent or disabled and documented.
- Integration check: tests prove parse-only and parse-plus-validate modes differ only by
  the explicit policy.

### Wave 3 — streaming application and executable CLI

- Inputs: `CBACT02C.cbl`, `CBACT03C.cbl`, reader/error evidence, architecture CLI contract.
- Allowed roots: application/CLI main and tests plus Maven packaging configuration.
- Outputs: binary fixed-chunk reader, executable entry point, format selector, required
  explicit ASCII profile, optional validation, stable exits, stdout/stderr separation,
  counters.
- Dependencies: Waves 1-2.
- Acceptance: card emits once/record; xref emits twice/record; partial final record and
  I/O/usage failures map to documented exits; no input mutation; resources close;
  integration tests invoke the packaged command on both formats.
- Integration check: package and run the artifact against bounded fixtures, compare
  record/output counts and verify stderr contains no sensitive record data.

### Wave 4 — fixture/oracle strengthening

- Inputs: repository ASCII and EBCDIC samples and accepted legacy observations.
- Allowed roots: test fixtures/tests and provenance documentation.
- Outputs: materialized 50-byte xref fixture (14 filler bytes added explicitly), 150-byte
  card fixture, segmented binary sample tests, fixture hashes/provenance.
- Dependencies: Waves 1-3.
- Acceptance: xref's source 36-character ASCII line is never mislabeled byte-equivalent;
  exact lengths and hashes are asserted; binary samples are used only as opaque-byte
  round-trip oracles; no sensitive sample contents are copied into logs.
- Integration check: full Maven verification passes from a clean checkout.

### Wave 5 — CI and assessment

- Inputs: verified Maven commands and repository policy.
- Allowed roots: `.github/workflows/modernization-ci.yml` plus scanner configuration only
  when authorized; no broad workflow permissions.
- Outputs: least-privilege `pull_request` Java 21 Maven job; retained PMD, SpotBugs,
  Semgrep, Gitleaks, and other available scan results.
- Dependencies: Waves 0-4.
- Acceptance: workflow permissions are read-only/minimal; local Maven tests, PMD and
  SpotBugs run; Semgrep/Gitleaks run when available; missing tools, skipped checks,
  suppressions, and residual findings are explicit rather than converted to success.
- Integration check: commit a clean exact head, publish/recover a draft PR, and observe at
  least one terminal-successful repository-hosted check for that exact head.

### Wave 6 — independent review and documentation

- Inputs: exact PR head, build/test/scanner artifacts, implementation diff, architecture.
- Allowed roots: documentation/evidence fixes and bounded code repairs returned through
  earlier waves.
- Outputs: independent review, anti-overclaim audit, current-code documentation, command
  log, exact SHAs, PR/check/review/protection observations, explicit residual gaps.
- Dependencies: Wave 5 and post-build modern-output assessment against the retained
  baseline.
- Acceptance: reviewer traces every field/offset and CLI behavior to source/tests;
  consequential findings are fixed or retained as risks; absent reviews/protection are
  recorded as not observed; GUI remains not applicable; human acceptance remains pending.
- Integration check: root PM requirement-by-requirement audit at exact head.

## Commit and verification strategy

Preferred focused commits are: build scaffold; record contracts/codecs; validation;
reader/CLI; fixture/oracle tests; CI; documentation/review repairs. Combining adjacent
waves is acceptable only when the diff remains bounded and independently reviewable.
Every test claim names its command and commit. Generated build output is not committed.

The required local command set is expected to include `mvn clean verify`, configured PMD
and SpotBugs goals, Semgrep, Gitleaks, repository status/diff inspection, and packaged CLI
smoke tests. Exact commands depend on the implemented Maven paths and installed tools;
unavailable commands are evidence gaps, not passing results.

## Coexistence, rollback, and reconciliation

The Java slice is initially a read-only shadow utility. Run it on copied, access-controlled
files; compare input record count, output multiplicity, byte round trips, and validation
violations. Do not rewrite VSAM or switch CICS consumers. Rollback is stopping the Java
command and retaining the existing COBOL/JCL execution path. Human validation is required
for display formatting, production encoding, operational exit mapping, and any future
cutover because no executable legacy oracle exists here.

## Acceptance matrix

| Requirement | Evidence required | Authority |
|---|---|---|
| 150/50-byte contracts | layout unit tests + source provenance | deterministic/source-reviewed |
| byte-exact unchanged round trip | fixture and property/boundary tests | deterministic |
| validation | explicit-policy tests; malformed parse remains lossless | deterministic, modern policy |
| CBACT02C/03C reader shape | CLI integration counts, including xref duplicate | source reconstruction + deterministic test |
| production EBCDIC semantics | declared CCSID + trusted encoded fixtures/runtime comparison | pending human/runtime oracle |
| build and code quality | Java 21 Maven/PMD/SpotBugs outputs at exact SHA | tool-observed |
| security | Semgrep/Gitleaks outputs or explicit unavailability | tool-observed |
| integration | draft PR and terminal successful hosted check at exact head | repository-host observed |
| equivalence | trusted COBOL-vs-Java comparison | unavailable; must not be claimed |
| GUI | none designed or produced | not applicable; no screenshot |

Residual risks carried through all waves: unknown production CCSID; incomplete domain
rules; no mainframe execution oracle; sensitive stdout behavior; shared-copybook consumers
outside this slice; and portable exit codes differing from `CEE3ABD 999`.
