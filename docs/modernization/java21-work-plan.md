# Dependency-aware Java 21 implementation plan

## Planning basis and controls

This plan implements the architecture in `docs/modernization/java21-target-architecture.md` from reviewed commit `2878a3cc708f111486ecd365f91402d108e60cd6`. Work stays on the run-owned branch, uses focused commits, and does not modify immutable source history or claim mainframe equivalence. The allowed implementation roots are `pom.xml`, `src/main/**`, `src/test/**`, and modernization documentation; legacy `app/**` files are evidence and must not be edited.

Every task begins from a clean recorded SHA, records commands and results, and ends in a focused commit only after its gate passes. Failed or unavailable checks remain explicit. Workers may combine commits only when their changes are inseparable; they must not weaken assertions, suppress scanner findings without rationale, or introduce fixture data resembling live credentials.

## Dependency order

| ID | Task and allowed outputs | Depends on | Acceptance and commit gate |
|---|---|---|---|
| W1 | Maven/Java 21 scaffold: pinned compiler, JUnit 5, Surefire, JaCoCo, PMD, SpotBugs; executable-JAR configuration; package skeleton | accepted architecture | `mvn -version` records Java; minimal `mvn verify` succeeds; effective target is release 21. Commit: `build: scaffold Java 21 card record slice`. |
| W2 | Shared codec contracts, charset validator, safe exception taxonomy, provenance metadata; tests for ASCII-compatible, EBCDIC-compatible, and rejected variable-width charsets | W1, ADR-001/003 | Unit tests prove no default charset, one-byte encoded digits/spaces, no sensitive bytes in errors. `mvn verify`. Commit: `feat: add fixed-width codec contracts`. |
| W3 | `CardRecord` model/codec for exact 150-byte `CVACT02Y`; retain 59 filler bytes; synthetic golden/negative tests | W2 | Tests cover every boundary, 150-only length, account/CVV digits, no inferred date/status/card-number rules, non-space filler, ASCII and explicit EBCDIC byte round trips. `mvn verify`. Commit: `feat: implement 150-byte card record codec`. |
| W4 | `CardCrossReferenceRecord` model/codec for exact 50-byte `CVACT03Y`; retain 14 filler bytes; synthetic golden/negative tests | W2 | Tests cover every boundary, 50-only length, customer/account digits, non-space filler, ASCII and explicit EBCDIC byte round trips. `mvn verify`. Commit: `feat: implement 50-byte card xref codec`. |
| W5 | Fixed-block readers for both canonical lengths with record index and truncation errors | W3, W4 | Multi-record order, empty input, exact EOF, and trailing partial-block tests pass; I/O stays streaming/bounded. `mvn verify`. Commit: `feat: add fixed-record stream readers`. |
| W6 | Separate 36-byte ASCII xref line importer; fourteen-space padding; LF/CRLF handling | W4, ADR-002 | 36-byte positive cases become byte-exact canonical 50-byte records; 35/37 widths, embedded newline, wrong charset fail. Canonical codec still rejects 36 bytes. `mvn verify`. Commit: `feat: add legacy ASCII xref importer`. |
| W7 | CLI `validate`/`round-trip`, explicit type/charset/path options, same-path protection, stable exit categories, redacted diagnostics | W5, W6 | Process-level tests exercise both record types, explicit charsets, partial input, numeric rejection, no raw/card/CVV content in diagnostics, and byte-identical output. Executable JAR smoke test passes. `mvn verify`. Commit: `feat: expose card record CLI`. |
| W8 | Repository fixture integration tests and provenance/current-system docs | W7 | ASCII card lines round-trip as canonical 150-byte records; 36-byte xref lines pass only through importer; EBCDIC aggregate records round-trip under explicitly selected tested charset with uncertainty documented. Tests avoid printing sensitive values. `mvn verify`. Commit: `test: verify repository card fixtures`. |
| W9 | Independent integrated review, scanners, artifact/report refresh | W8 | Clean exact head; `mvn verify`, PMD, SpotBugs, Semgrep, Gitleaks, and the revision-bound modern-output assessment run. Reviewer inspects boundary math, validation semantics, filler retention, log redaction, dependency/plugin versions, and test anti-gaming. Findings are fixed in focused repair commits or retained as residual risks. Commit docs only if evidence needs updating. |
| W10 | Draft PR and exact-head observation | W9 | Worktree clean; source/base/head SHAs recorded; draft PR targets `Invoke-Pub-Sec-AI/aws-mainframe-modernization-carddemo` `main`; repository checks/reviews refreshed at the exact head. No merge and no human-acceptance claim. |

W3 and W4 may proceed in parallel after W2, but the integrating manager must rerun their combined test suite before W5. W6 depends on the canonical xref codec so its tests can prove the adapter does not broaden canonical parsing. W7 waits for both readers and importer so the public command surface is designed once. W9 must review the integrated exact commit, not isolated worker branches.

## Required test matrix

| Concern | Card 150 | Xref 50 | Xref ASCII import |
|---|---|---|---|
| exact valid length | parse + serialize identity | parse + serialize identity | exactly 36 bytes plus LF/CRLF |
| invalid lengths | 149, 151 | 36, 49, 51 | 35, 37 |
| numeric representation | account 11, CVV 3 | customer 9, account 11 | delegated after padding |
| opaque filler | all 59 bytes, including non-space | all 14 bytes, including non-space | exactly fourteen encoded spaces |
| charset | explicit ASCII and available IBM single-byte charset | same | ASCII-compatible only |
| streaming | empty, one, multiple, partial tail | empty, one, multiple, partial tail | line framing and final line policy |
| security | errors/logs redact card/CVV/raw bytes | errors/logs redact card/raw bytes | rejected lines are not echoed |

Tests must assert output bytes, not merely object equality or output length. Mutation-style spot checks should deliberately shift a boundary or change one filler byte and demonstrate a test failure during review. Coverage is supporting evidence, never a substitute for semantic assertions.

## Integration, coexistence, and rollback

This slice initially coexists with COBOL as an offline validator/round-trip tool over extracted fixed-record files; it does not write live VSAM. A future cutover requires an approved extraction mechanism, confirmed code page, key/index reconciliation, record counts and cryptographic digests before/after conversion, and a mainframe-derived behavior oracle. Rollback is retaining the unchanged source dataset and exact input digest; never round-trip in place. Deployment promotion stops on any length/numeric error, digest mismatch, scanner gate failure, or unexplained record-count difference.

The strongest integrated criterion is the parent acceptance statement in the target architecture, executed from a clean exact SHA. Child codec tests cannot prove VSAM behavior, ordering equivalence, or `CEE3ABD` semantics.

## Evidence to retain

- Exact immutable source SHA, run-owned branch, each focused commit SHA, and final clean head.
- Java/Maven versions and complete commands/exit codes for `mvn verify`, PMD, SpotBugs, Semgrep, Gitleaks, and modern-output assessment.
- Digest-backed architecture, plan, build, review, and current-documentation artifacts.
- PR URL/identifier, target branch, observed head SHA, checks, reviews, and branch-protection observation.
- Explicit unavailable tools, residual findings, IBM code-page assumption, absent oracle, non-applicable GUI/screenshots, and pending human acceptance.

## Deferred work and residual risk

VSAM connectors, DD-name emulation, alternate-index access, sorting/collation equivalence, online/CICS flows, import/export workflow parity, data masking policy, and production cutover are deferred. The repository fixture interpretation cannot establish the production code page. Strict Java `PIC 9` validation may reject bytes accepted and displayed by the legacy readers; product/data owners must approve that intentional difference. No GUI is planned, so screenshot capture remains not applicable.
