# Dependency-aware Java 21 card-record work plan

## Guardrails

Inputs are `docs/modernization/architecture/card-record-java21.md`, the reviewed
legacy estate, immutable source `59cc6c2fd7ebd7ef7925cad552a01a4b8b6e4d5e`,
and baseline execution `baseline-59cc6c2-v1`. Work stays on the run-owned branch.
Each task is a focused commit after its acceptance checks pass. Allowed roots
are explicitly bounded below; unrelated legacy files and `main` are not edited.

Before W1, publish the reviewed architecture and this work plan through the
approved runner evidence seam. Record each returned artifact reference and
digest plus the exact Git revision in Project Memory. Implementation must not
treat the documents as accepted merely because they exist in Git; failed or
missing publication is a gate, not a passing check.

## Ordered tasks

### W1 — Maven and CI scaffold

- **Depends on:** approved architecture.
- **Allowed roots:** `modern/card-records/pom.xml`,
  `.github/workflows/modernization-ci.yml`, module-level Maven metadata only.
- **Output:** Java 21 module, pinned compiler/Surefire/JUnit/PMD/SpotBugs setup;
  pull-request workflow with `contents: read` and Maven `verify`.
- **Acceptance:** clean Java 21 compile/test skeleton; effective POM shows release
  21; workflow has no write permission and addresses only the modern module.

### W2 — Shared byte contract and test builders

- **Depends on:** W1.
- **Allowed roots:** `modern/card-records/src/main/java/**/codec/`,
  `modern/card-records/src/test/java/**/codec/`.
- **Output:** declared ranges, charset allow-list, strict encoder/decoder,
  defensive byte utilities, typed redacted error categories.
- **Acceptance:** boundary/length/charset tests; errors contain no supplied
  payload or synthetic CVV; value rendering, stdout, and stderr redact sentinel
  PAN/CVV; unsupported/multibyte charset is rejected.

### W3 — Card codec vertical slice

- **Depends on:** W2.
- **Allowed roots:** module main/test codec and card-domain packages; referenced
  fixtures remain read-only.
- **Output:** immutable 150-byte card value, parse/validate/serialize, original
  and 59-byte filler preservation, field provenance in Javadoc or module docs.
- **Acceptance:** all offsets and widths tested; numeric fields preserve leading
  zeroes; unchanged synthetic and all 50 EBCDIC fixture records round-trip
  exactly; edits must encode to exact width; no record/CVV logging.

### W4 — Xref codec vertical slice

- **Depends on:** W2 (may be implemented after W3 to avoid overlapping roots).
- **Allowed roots:** module main/test codec and xref-domain packages; fixtures
  remain read-only.
- **Output:** immutable 50-byte xref value with 14-byte filler preservation and
  source provenance.
- **Acceptance:** all offsets/widths, digit checks, leading zeroes, and all 50
  50-byte EBCDIC fixture round trips pass. The 36-character ASCII xref fixture
  is explicitly rejected as a byte-exact oracle.

### W5 — Streaming executable seam

- **Depends on:** W3 and W4.
- **Allowed roots:** `modern/card-records/src/main/java/**/cli/`, corresponding
  tests, module packaging metadata.
- **Output:** `roundtrip` command, fixed-chunk reader, temporary output/atomic
  replacement, stable exit codes, aggregate redacted diagnostics.
- **Acceptance:** executable tests cover both types, empty and multi-record
  inputs, order, truncated tail, I/O/encoding/validation failures, overwrite
  policy, no partial output, idempotent identical invocation, and redaction.
  Non-digit `PIC 9` data parses and round-trips at codec level with an `ERROR`
  finding, while the strict CLI returns `INVALID_RECORD`, creates or replaces
  no final output, and leaves no temporary file. Tests prove both that an absent
  final remains absent and that a pre-existing final remains byte-identical.
  They also cover input/output alias and symlink rejection, exclusive temp
  creation, POSIX `0600` where supported, cleanup failures, and fail-closed
  behavior when atomic replacement is absent.

### W6 — Integrated assurance and documentation

- **Depends on:** W1–W5.
- **Allowed roots:** modern module, workflow, `docs/modernization/current/`, and
  runner-owned artifact locations through approved tools; no legacy source edits.
- **Output:** Maven package/verify evidence, PMD, SpotBugs, Semgrep, Gitleaks and
  other available bounded scans; current-code/operations/provenance docs.
- **Acceptance:** executable seam byte-identically round-trips 7,500-byte card
  and 2,500-byte xref EBCDIC datasets; scanners and residuals are explicit;
  unavailable tools are not presented as passing; GUI marked not applicable.

### W7 — Independent review and repository delivery

- **Depends on:** W6 and clean worktree.
- **Allowed roots:** review/documentation corrections within prior roots; Git/PR
  state through repository delivery tools.
- **Output:** independent source/test/security review, repaired findings or
  explicit residual risk, focused commits, draft PR to `main`, exact-head hosted
  check and review/protection observation.
- **Acceptance:** exact source/head SHAs recorded; at least one terminal-success
  repository-hosted check is observed at exact PR head; absent reviews or branch
  protection are recorded as not observed; PR stays draft and is not merged.
  Independent-review evidence identifies the reviewed commit. Any consequential
  correction after that review invalidates the verdict and requires independent
  re-review of the repaired exact head before delivery acceptance.

## Integration, reconciliation, and rollback gate

Before any producer/cutover expansion, a new approved task must capture the
production charset and host oracle, compare counts and cryptographic hashes of
exported inputs and Java outputs, reconcile every validation category, and test
operational failure handling. Until then Java is a read-only coexistence tool
and COBOL remains authoritative. Rollback is removal from scheduling, preserving
original inputs, and resuming the unchanged COBOL job.

## Explicit exclusions and residual work

No task implements VSAM keyed access, alternate indexes, CICS, `CEE3ABD`, host
file-status compatibility, duplicate xref display, database/service APIs, or
business rules such as Luhn/date/`Y|N`. Adding any requires new evidence and an
architecture decision. Human validation is required for no-oracle equivalence;
passing fixture tests cannot satisfy it.
