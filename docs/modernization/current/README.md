# Current Java 21 card-record slice

## Scope and status

This document describes the current code at Git commit
`532e0e29e7029bd4044f556a61f7b6001d2cfaf4`. The slice is a Java 21 Maven
command-line program for two fixed-width record images:

- the 150-byte card record defined by `CVACT02Y` and read by `CBACT02C`;
- the 50-byte card cross-reference record defined by `CVACT03Y` and read by
  `CBACT03C`.

The implementation has deterministic local build, test, and scan evidence. It
does **not** establish COBOL/mainframe runtime equivalence, VSAM equivalence,
production readiness, or human acceptance. Human acceptance remains pending.
There is no GUI in this slice, so screenshots are not applicable.

## Build and run

Prerequisites are a Java 21 JDK and Maven. Build the executable JAR with:

```sh
mvn --batch-mode --no-transfer-progress clean verify
```

Run one of the two record modes:

```sh
java -jar target/card-records-1.0.0-SNAPSHOT.jar card cards.bin --profile ascii
java -jar target/card-records-1.0.0-SNAPSHOT.jar xref xrefs.bin --profile ascii
```

Add `--validate` to enforce the slice's narrow ASCII-digit policy:

```sh
java -jar target/card-records-1.0.0-SNAPSHOT.jar card cards.bin --profile ascii --validate
```

The `--profile ascii` argument is mandatory. The input must contain only
complete, unframed 150-byte or 50-byte images; a trailing partial image is an
error. Each accepted card image is copied once to standard output, while each
accepted xref image is copied twice. Every emitted image is followed by a
literal LF byte. A count is written to standard error on success. Exit codes
are 0 for success, 2 for usage/type errors, 3 for rejected records, and 4 for
I/O failures (`CardRecordsCli.java:21-65`). These portable exit codes do not
reproduce the COBOL program's abend conventions.

Standard output contains complete raw record material, including PAN, CVV,
embossed name, and filler for card records. Treat it as sensitive: restrict
sink access and retention, do not attach it to CI logs or review artifacts, and
redirect it only to an approved binary sink. The executable does not redact,
encrypt, or manage retention. Error diagnostics avoid echoing record values;
tests cover that property (`ReaderCliTest.java:42-67`).

## Code map

| Area | Responsibility |
|---|---|
| `cli/CardRecordsCli` | Argument contract, file streaming, profile/optional validation, 1x/2x emission, exit-code mapping |
| `reader/FixedRecordReader` | Reads exact fixed-size images and rejects a partial tail |
| `layout/CardLayout`, `layout/XrefLayout` | Named zero-based byte offsets, widths, and total lengths |
| `model/CardRecord`, `model/XrefRecord` | Exact-length parsing and named ASCII views |
| `model/RawRecord` | Defensive byte ownership and byte-exact serialization |
| `validation/AsciiProfileValidator` | Rejects high-bit bytes in named display fields for the mandatory ASCII profile |
| `validation/DigitValidator` | Optional ASCII-digit checks for the copybook numeric display fields |
| `RecordContractTest` | Layout, digest, defensive-copy, byte-round-trip, and validation tests |
| `ReaderCliTest` | Streaming, partial-tail, CLI multiplicity, output, and safe-error tests |

The dependency direction is CLI to reader/model/validation, model to layout,
and validators to model/layout. The runtime implementation uses only the Java
standard library; JUnit is test-scoped (`pom.xml:5-12`). Serialization returns
a copy of the original image rather than reconstructing fields
(`RawRecord.java:7-13`), which is the basis for byte-exact library-boundary
round trips.

## Fixed-width contracts and provenance

Offsets below are zero-based and the end is exclusive.

### Card: 150 bytes

| Java field | Bytes | Width | Legacy declaration |
|---|---:|---:|---|
| `cardNumber` | 0-16 | 16 | `CARD-NUM PIC X(16)` |
| `accountId` | 16-27 | 11 | `CARD-ACCT-ID PIC 9(11)` |
| `cvv` | 27-30 | 3 | `CARD-CVV-CD PIC 9(03)` |
| `embossedName` | 30-80 | 50 | `CARD-EMBOSSED-NAME PIC X(50)` |
| `expirationDate` | 80-90 | 10 | `CARD-EXPIRAION-DATE PIC X(10)` |
| `activeStatus` | 90-91 | 1 | `CARD-ACTIVE-STATUS PIC X(01)` |
| opaque filler | 91-150 | 59 | `FILLER PIC X(59)` |

Source: `app/cpy/CVACT02Y.cpy:2-11`; implementation:
`src/main/java/com/amazonaws/carddemo/records/layout/CardLayout.java:3-12`.

### Cross-reference: 50 bytes

| Java field | Bytes | Width | Legacy declaration |
|---|---:|---:|---|
| `cardNumber` | 0-16 | 16 | `XREF-CARD-NUM PIC X(16)` |
| `customerId` | 16-25 | 9 | `XREF-CUST-ID PIC 9(09)` |
| `accountId` | 25-36 | 11 | `XREF-ACCT-ID PIC 9(11)` |
| opaque filler | 36-50 | 14 | `FILLER PIC X(14)` |

Source: `app/cpy/CVACT03Y.cpy:2-8`; implementation:
`src/main/java/com/amazonaws/carddemo/records/layout/XrefLayout.java:3-9`.

The Java layouts and tests check every span and both totals
(`RecordContractTest.java:30-40`). Tests preserve one repository-derived
150-byte ASCII card image exactly. The repository ASCII xref line is only 36
characters, so its test fixture explicitly adds the copybook's 14 filler
spaces. EBCDIC-labelled repository chunks are used only as opaque byte images
to prove parse/serialize preservation (`RecordContractTest.java:21-29,71-80`).
The production CCSID is unknown; those tests do not establish EBCDIC text or
numeric semantics.

## Validation boundaries

Parsing validates only null/exact record length. It deliberately preserves all
bytes, including filler. Under the mandatory ASCII profile, named display
fields must contain seven-bit bytes. With `--validate`, account ID and CVV in a
card and customer ID and account ID in an xref must contain ASCII digits
(`AsciiProfileValidator.java:11-44`; `DigitValidator.java:11-29`). These checks
are an explicit modernization policy, not evidence of complete legacy or
business validation. Card number, dates, status, names, relationships,
referential integrity, and filler semantics are not business-validated.

## Legacy behavior boundary

Source inspection supports one `DISPLAY` of each successful card record and
two `DISPLAY`s of each successful xref record because `CBACT03C` displays both
in its main loop and successful read paragraph
(`app/cbl/CBACT02C.cbl:74-79`; `app/cbl/CBACT03C.cbl:74-79,92-97`). Java
reconstructs only that 1x/2x multiplicity. Its raw bytes plus LF framing, lack
of start/end banners, file I/O, diagnostics, and exit codes are not equivalent
to COBOL `DISPLAY`, SYSOUT conversion, VSAM status handling, or `CEE3ABD`.
There is no COBOL/mainframe oracle and no trusted runtime framing or CCSID
comparison, so no legacy-equivalence claim is made.

The two copybooks have shared batch and CICS consumers outside this bounded
slice (`docs/modernization/legacy/estate.md:100-112`). Those consumers were not
migrated or integration-tested. Compatibility claims must not be extended to
them.

## Verification, scanning, and CI

At exact documentation input head
`532e0e29e7029bd4044f556a61f7b6001d2cfaf4`, the documentation manager ran:

| Command | Direct local observation |
|---|---|
| `mvn --batch-mode --no-transfer-progress clean verify` | success on Temurin 21.0.12/Maven 3.8.7; 11 tests, 0 failures/errors/skips; PMD 7.7.0 passed; SpotBugs 0 bugs/errors |
| `semgrep scan --config p/java --error --metrics=off src pom.xml` | Semgrep 1.165.0; 60 rules on 13 Java targets; 0 findings; 2 ignore-pattern skips reported |
| `gitleaks dir . --no-banner --redact --exit-code 1` | Gitleaks 8.30.1; about 4.30 MB scanned; no leaks found |
| `git diff --check 59cc6c2fd7ebd7ef7925cad552a01a4b8b6e4d5e..HEAD` | success |

Zero findings means only that these versions and configurations reported none;
it is not proof that defects or leaks are absent. No dependency vulnerability
scanner was available or run. The runtime has no third-party dependency, while
Maven plugins and the test-scoped JUnit dependency still create build-time
supply-chain exposure.

The revision-bound modern-output adapter ran against the retained baseline and
correct modern head, but detected zero configured modern roots/files and
therefore skipped its PMD, SpotBugs, and Semgrep modern-code passes. Its result
is evidence that the adapter ran, not that it scanned this Java source. The
direct local commands above are the modern-code scan evidence; the adapter
limitation remains unresolved.

`.github/workflows/modernization-ci.yml:1-22` defines a `pull_request`-only
GitHub Actions job, grants only `contents: read`, installs Java 21, and runs
Maven `clean verify`. At this documentation stage, a draft PR and its hosted
checks had not yet been observed. Repository-hosted exact-head check status,
reviews, and base-branch protection were therefore unavailable and pending;
local execution does not substitute for them.

## Evidence tiers and residual gaps

| Claim | Evidence tier | Residual limit |
|---|---|---|
| Layout offsets and totals | Semantically reviewed copybooks, Java constants, and deterministic tests | No production file-catalog/CCSID confirmation |
| Parse/serialize preservation | Deterministic byte equality, digests, and defensive-copy tests | Library boundary only; CLI adds LF framing |
| CLI 1x/2x output | Source-reconstructed COBOL multiplicity plus Java tests and local execution | No COBOL/SYSOUT oracle; `DISPLAY` equivalence unavailable |
| Validation | Source-reviewed Java policy and negative tests | Not comprehensive business validation |
| Build and direct scanners | Exact-head local command observations | Not repository-hosted; bounded rules/tools; dependency scanner unavailable |
| CI definition | Source-reviewed workflow | Hosted check/review/protection observations pending |

Production adoption requires human decisions and stronger evidence for the
unknown CCSID, trusted mainframe fixtures/oracle, `DISPLAY` framing, shared
consumer compatibility, sensitive-output controls, dependency/supply-chain
assessment, and hosted exact-head checks and reviews. No GUI was produced, so
UI evidence and screenshots are not applicable. Human acceptance remains
pending.

