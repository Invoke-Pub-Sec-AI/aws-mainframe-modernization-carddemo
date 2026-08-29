# Independent integrated review

## Verdict and authority

**Disposition: pass for draft-PR publication with explicit residual risks; not proof of
legacy equivalence and not human acceptance.** No critical or high implementation defect
was found at exact head `f518fe54860a99b99932b3210428f84aae57b339`. The strongest
evidence is Java compile/test plus direct source-contract inspection and byte equality.
COBOL runtime equivalence remains unavailable. Repository-hosted CI has not yet run, so
this review does not satisfy the exact-PR-head hosted-check gate.

This review was performed independently of the builder using the assurance method in
`modernization-assurance`. It reviewed the diff from immutable source
`59cc6c2fd7ebd7ef7925cad552a01a4b8b6e4d5e`, the legacy sources, architecture, work plan,
implementation, tests, CI workflow, and the revision-bound assessment
`run70fec343-modern-assessment-v1`. Bounded Project Memory context was retrieved as
`project-memory://context-packs/bc15a961e6192be374973a71bd95a2d18c16a356cc8a9f383b9324fc92c1d223`.
An independent provenance worker also inspected copybooks, readers, Java layouts, tests,
and claims; the manager personally checked its findings against source.

## Findings

### Medium: `DISPLAY` protocol equivalence is not demonstrated

The source supports single card-record display and duplicate xref display
(`app/cbl/CBACT02C.cbl:74-79`, `app/cbl/CBACT03C.cbl:74-79,92-97`). Java preserves that
multiplicity, but writes the original bytes followed by literal LF
(`src/main/java/com/amazonaws/carddemo/records/cli/CardRecordsCli.java:45-65`). No trusted
COBOL/SYSOUT oracle, DISPLAY encoding/framing comparison, or production CCSID exists; the
Java command also omits source start/end banners. Therefore the supported claim is
**source-reconstructed multiplicity**, not byte- or presentation-equivalent `DISPLAY`.
The implementation documentation generally observes this boundary. Its phrase “raw
record images ... bounded legacy display shape” must be read only in that limited sense.

### Medium: successful stdout deliberately exposes sensitive record contents

Successful runs output the full source record, including PAN, CVV, embossed name, and
opaque filler (`CardRecordsCli.java:45-65`; field spans in
`src/main/java/com/amazonaws/carddemo/records/layout/CardLayout.java:4-11`). This is
intentional and disclosed in `docs/modernization/build/implementation.md:34-36`, while
error-path tests establish that diagnostics do not echo record material
(`src/test/java/com/amazonaws/carddemo/records/ReaderCliTest.java:42-67`). Sink access,
retention, redaction, and operator redirection are outside the executable. Raw stdout must
not be attached to CI or review evidence and remains an operational acceptance risk.

### Medium: revision-bound modern assessment did not assess modern source

The digest-backed assessment at
`artifacts/native-modernization/scan-quality/run70fec343-modern-assessment-v1` is bound to
the correct head, but its report says modern roots/files were zero and PMD, SpotBugs, and
Semgrep were skipped. Its two findings are retained legacy findings: an informational
static-profile limitation and oversized COBOL files (medium). This runner artifact is
valid evidence that the adapter ran, but not evidence of modern-code scanner success.
Independent exact-head commands below compensate locally; the adapter limitation remains
explicit and should be retained in final evidence.

### Low: fixture and encoding boundaries remain provisional

The repository ASCII card fixture supplies one exact 150-byte source image. The ASCII
xref file supplies only 36 characters; tests explicitly invent 14 trailing spaces to
form 50 bytes (`src/test/java/com/amazonaws/carddemo/records/RecordContractTest.java:21-29`).
Opaque EBCDIC-labelled chunks prove parse/serialize byte preservation only
(`RecordContractTest.java:71-80`). They do not prove CCSID, EBCDIC numeric semantics,
VSAM behavior, or DISPLAY conversion. The mandatory ASCII CLI correctly rejects high-bit
bytes in named fields. Evidence tier: deterministic repository-fixture and opaque-byte
oracles, not mainframe behavior parity.

### Low: one provenance citation omits the xref filler line

`docs/modernization/build/implementation.md:40-41` cites `CVACT03Y.cpy:4-7` for all xref
offsets and widths, but its filler is declared on line 8. The Java layout and tests include
the correct 14-byte filler, so this is documentation precision, not a code defect.

### Low: shared consumers remain outside this slice

The copybooks have other batch and CICS consumers, as documented in
`docs/modernization/legacy/estate.md:100-112`. Those consumers were neither migrated nor
integration-tested. No compatibility claim should extend beyond the two fixed layouts and
the two sequential readers in scope.

## Requirement-by-requirement judgment

| Requirement | Judgment | Evidence tier / limit |
|---|---|---|
| Java 21 Maven executable | Met locally | `pom.xml`; packaged JAR executed successfully; hosted execution pending |
| 150-byte `CVACT02Y` layout | Met | copybook-to-layout direct inspection; every span and total tested |
| 50-byte `CVACT03Y` layout | Met | copybook-to-layout direct inspection; every span and total tested |
| Fixed-width parse and serialize | Met | exact-length rejection, defensive copies, byte equality tests |
| Byte-exact round trip | Met at library boundary | ASCII-derived and opaque binary chunks; CLI adds output LF framing |
| Validation | Met for stated policy | structural length and optional ASCII-digit policy; not authoritative business validation |
| CBACT02C/CBACT03C behavior | Partially met | source-reconstructed 1x/2x multiplicity; runtime DISPLAY/VSAM/abend parity unavailable |
| Field/behavior provenance | Met with one low citation defect | direct copybook/JCL/COBOL links; shared consumers out of scope |
| Maven tests, PMD, SpotBugs | Met locally | independent `clean verify`: 11 tests, zero failures/skips; PMD zero; SpotBugs zero |
| Semgrep and Gitleaks | Met locally | 60 Java rules/13 targets/zero findings; about 3.98 MB/no leaks |
| Dependency vulnerability scan | Gap | no suitable scanner was available or run; simple runtime has no third-party dependency |
| Revision-bound modern assessment | Ran but limited | correct head; modern roots absent and three modern scanners skipped |
| Least-privilege Java 21 PR CI | Configured | pull-request only, `contents: read`, Java 21 `clean verify`; not yet hosted-observed |
| GUI/screenshots | Not applicable | no GUI was designed or produced |
| Human acceptance | Pending | no tool/agent result constitutes human acceptance |

## Independent commands and observed results

All commands ran with `HEAD=f518fe54860a99b99932b3210428f84aae57b339`.

| Command | Result |
|---|---|
| `mvn --batch-mode --no-transfer-progress clean verify` | success; Java 21 compile; 11 tests, 0 failures/errors/skips; PMD 7.7.0 passed; SpotBugs 0 bugs/errors |
| `semgrep scan --config p/java --error --metrics=off src pom.xml` | success; 60 rules, 13 Java targets, 0 findings; two ignore-pattern skips reported |
| `gitleaks dir . --no-banner --redact --exit-code 1` | success; about 3.98 MB scanned, no leaks |
| packaged JAR, one 150-byte ASCII-derived card | exit 0; 151 stdout bytes (record plus LF); one output image reported |
| packaged JAR, one explicitly padded 50-byte xref | exit 0; 102 stdout bytes (two records plus two LFs); two output images reported |
| `git diff --check 59cc6c2..HEAD` | success |

Scanner success means no findings under those versions/rules, not absence of defects.
PMD's source-XRef warning affected HTML linking, not rule execution. No suppressions or
hardcoded runtime golden path was found. Tests use repository fixtures and explicit
digests and exercise defensive copying, field spans, malformed lengths, partial tails,
validation, output failure, and CLI multiplicity. Their expected output is consistent
with source-inspired requirements, but cannot manufacture missing mainframe evidence.

## Residual disposition

The integrated slice is suitable to publish as a draft PR and obtain exact-head hosted CI
and repository review observations. Before any production adoption, a human must decide
whether full sensitive-record stdout is acceptable, supply/verify CCSID and runtime
fixtures, compare output framing with a trusted mainframe oracle, and assess affected
shared consumers. Portable exit codes replace `CEE3ABD 999`; this incompatibility is
documented. Repository-hosted checks, reviews, and branch protection are not observed by
this local review. Human acceptance remains pending.
