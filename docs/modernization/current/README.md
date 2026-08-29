# Current Java 21 card-record system

## What is executable

`modern/card-records` is a Java 21 Maven command-line slice for exported
fixed-width records shaped by `CVACT02Y` (150-byte card records) and `CVACT03Y`
(50-byte card cross-reference records). It parses, validates, and serializes
one record at a time and can publish a byte-preserving round-trip file. It does
not access VSAM, replace `CBACT02C`/`CBACT03C`, or establish host equivalence.

Build and test from `modern/card-records`:

```text
mvn --batch-mode --no-transfer-progress clean verify
```

Run from the repository root:

```text
java -jar modern/card-records/target/card-records-1.0.0-SNAPSHOT.jar roundtrip --type card --charset IBM1047 --input <input> --output <output>
java -jar modern/card-records/target/card-records-1.0.0-SNAPSHOT.jar roundtrip --type xref --charset US-ASCII --input <input> --output <output>
```

The explicit charset is limited to `US-ASCII` or `IBM1047`; neither identifies
the unknown production CCSID. Existing output requires `--overwrite`. The tool
rejects symlink or aliased paths, writes a sibling temporary file, and requires
an atomic move before publishing. Exit codes and operational constraints are
in [card-record-operations.md](card-record-operations.md).

## Architecture and record boundaries

The CLI/file adapter selects a fixed width and charset, codecs own the
byte/character boundary, immutable values retain original and filler bytes,
and validation reports display-numeric findings separately from parsing.
Unchanged records serialize from retained bytes; edited fields must encode to
their declared width. The strict CLI rejects validation errors and publishes no
output. The detailed design is in
[the target architecture](../architecture/card-record-java21.md).

| Record | Source fields and zero-based byte ranges | Java implementation |
| --- | --- | --- |
| Card, 150 bytes | `CARD-NUM [0,16)`, `CARD-ACCT-ID [16,27)`, `CARD-CVV-CD [27,30)`, name `[30,80)`, expiration `[80,90)`, status `[90,91)`, filler `[91,150)` in `app/cpy/CVACT02Y.cpy:2-11` | `CardRecord` and `CardRecordCodec` under `modern/card-records/src/main/java/io/carddemo/records/card/` |
| Xref, 50 bytes | card number `[0,16)`, customer ID `[16,25)`, account ID `[25,36)`, filler `[36,50)` in `app/cpy/CVACT03Y.cpy:2-8` | `CardXrefRecord` and `CardXrefRecordCodec` under `modern/card-records/src/main/java/io/carddemo/records/xref/` |

`app/cbl/CBACT02C.cbl:29-40,93` and
`app/cbl/CBACT03C.cbl:29-40,93` independently connect the widths and copybook
records to sequential reads. Detailed field and behavior provenance is in
[card-record-provenance.md](card-record-provenance.md).

## Revision and repair history

| Meaning | Exact revision |
| --- | --- |
| Controlled immutable source | `59cc6c2fd7ebd7ef7925cad552a01a4b8b6e4d5e` |
| Initial codec, CLI, and CI implementation | `38bd04a096e8bfa83e49c2038da01c1e69cf893a` |
| Sensitive API and failure-seam repair | `b7c54edc308b4a8b583d7791de3683c290898896` |
| Last material product/workflow change | `082eb6dd979353ce1a8533e97b640b6cac703497` |
| Repaired integration/build-evidence head independently reviewed | `d12ff54a8b4a59e0b03a82c3d83971d7ff0c8e59` |
| Independent re-review evidence head before this final corpus | `df1273ca4e5ff8bcccdc519ad1edba605031246d` |

The first independent review exposed public sensitive accessors and missing
failure-seam tests; `b7c54ed` repaired them. A later independent review exposed
non-exact edited-filler acceptance and a path-filtered pull-request workflow;
`35e165b` enforces 59/14-byte fillers and `082eb6d` runs CI on every pull
request. The independent re-review at `df1273c` records PASS with explicit
residual gaps for integration head `d12ff54`; commits after `082eb6d` through
that head changed documentation only.

## Verified evidence and limits

Direct local verification on 2026-08-29 UTC at pre-corpus evidence head
`df1273c` used Temurin Java 21.0.12 and `mvn clean verify`: 38 tests passed,
PMD 7.7.0 passed, and SpotBugs reported zero bugs and errors. The suite covers
all 50 repository IBM1047 card records and all 50 xref records byte-exactly.
The independently rerun packaged CLI produced identical 7,500-byte and
2,500-byte files with SHA-256 values
`b5d968b6865bd48fb45928ef6cacce9b6aacdaec7b51cfcc9819b9fafcaed3e5`
and `b07ab2e5fa2500501c1dcaffe478ee74c4562a290174020a093dfa6f0e6325d3`.

The repaired-head Semgrep run used `p/java`: 60 rules, 11 tracked Java targets,
zero findings, and four ignored test files. Gitleaks reported no leaks. PMD and
SpotBugs are Maven lifecycle gates. Trivy, Grype, OSV-Scanner, and standalone
OWASP Dependency-Check were unavailable; Semgrep auto configuration was also
unavailable because it required metrics. These are bounded results, not a
complete repository or dependency-security clearance. See
[card-record-build-evidence.md](card-record-build-evidence.md) and
[the independent re-review](../review/independent-rereview-d12ff54.md).

## Residual gaps and acceptance state

- No COBOL execution oracle proves production CCSID, VSAM access/order, file
  statuses, `CEE3ABD`, malformed-host-data behavior, or end-to-end equivalence.
- IBM1047 fixture fidelity proves repository-fixture compatibility only.
- Semgrep ignored four test files; dependency/supply-chain scanners listed
  above were unavailable. Non-POSIX ACL defaults, Java heap copies, and path
  time-of-check/time-of-use remain deployment risks.
- The repository workflow requests only `contents: read`, runs for every
  `pull_request`, installs Java 21, and invokes Maven `verify`. This corpus does
  not claim a draft PR, hosted check result, review, or branch protection;
  those require later repository-host observation at the exact published head.
- This is a CLI-only slice. No GUI was produced, so screenshots are not
  applicable.
- Human acceptance and merge approval remain pending. Tool results, tests,
  reviews, and this documentation are provisional technical evidence only.

The claim-to-source index is [evidence-map.md](evidence-map.md).
