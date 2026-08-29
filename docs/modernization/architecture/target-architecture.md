# Java 21 card-record target architecture

## Decision scope and evidence boundary

This architecture targets an executable Maven/Java 21 slice for the immutable source
revision `59cc6c2fd7ebd7ef7925cad552a01a4b8b6e4d5e`. It covers only the fixed-width
contracts `CVACT02Y` (150 bytes) and `CVACT03Y` (50 bytes) and the sequential-reader
behavior reconstructed from `CBACT02C` and `CBACT03C`. The accepted legacy evidence is
[`../legacy/estate.md`](../legacy/estate.md). No COBOL executable, VSAM runtime, or
mainframe encoding oracle was available, so this design does not claim runtime
equivalence.

The source-backed as-is shape is: JCL assigns a fixed-record KSDS to a COBOL program;
the program opens it, sequentially reads copybook-shaped records, displays each record,
and closes it. Status `00` means success, `10` means EOF, and other statuses display an
error and call `CEE3ABD` with code 999. `CBACT03C` displays each successful record twice,
whereas `CBACT02C` displays it once. The two copybooks are shared by many other batch
and CICS consumers, and their key offsets are storage contracts, not implementation
details.

## Target boundary

Use one Maven module under a single modern source root, with these dependency-directed
components:

1. `record.layout`: immutable offset/length descriptors for the two formats.
2. `record.codec`: length-checking parsers and serializers operating on `byte[]`.
3. `record.model`: records that expose decoded ASCII business fields while retaining an
   immutable copy of every original byte, including filler.
4. `record.validation`: explicit modern boundary validation with structured violations.
5. `reader.application`: streaming fixed-record orchestration and legacy-shaped display
   multiplicity.
6. `cli`: an executable adapter selecting `card` or `xref`, reading a file, and writing
   records/errors to separate streams.

Dependencies point inward: CLI -> application -> codec/model/layout; validation depends
on model/layout and is invoked explicitly by application or CLI policy. No component
depends on COBOL source at runtime. This is a bounded modular monolith, not a service:
there is no evidenced network boundary, transaction manager, database write, or event
contract in the requested slice.

Suggested packages are `com.amazonaws.carddemo.records.layout`, `.codec`, `.model`,
`.validation`, `.reader`, and `.cli`. The build uses Java release 21, Maven Surefire,
JUnit 5, PMD, SpotBugs, and reproducible plugin versions. Semgrep and Gitleaks remain
workflow/tool invocations rather than application dependencies.

## Record contracts

All offsets are zero-based and end-exclusive in Java.

| Format | Field | Offset | Length | Java representation | Provenance |
|---|---|---:|---:|---|---|
| card | card number | 0 | 16 | ASCII text view + raw bytes | `app/cpy/CVACT02Y.cpy:5`; primary key `(16,0)` in `app/jcl/CARDFILE.jcl:48-63` |
| card | account id | 16 | 11 | digit text view + raw bytes | `CVACT02Y.cpy:6`; alternate key `(11,16)` in `CARDFILE.jcl:78-92` |
| card | CVV | 27 | 3 | digit text view + raw bytes | `CVACT02Y.cpy:7` |
| card | embossed name | 30 | 50 | ASCII text view + raw bytes | `CVACT02Y.cpy:8` |
| card | expiration | 80 | 10 | ASCII text view + raw bytes | `CVACT02Y.cpy:9`; only partial UI shape evidence in `COCRDUPC.cbl` |
| card | active status | 90 | 1 | ASCII text view + raw bytes | `CVACT02Y.cpy:10` |
| card | filler | 91 | 59 | opaque raw bytes | `CVACT02Y.cpy:11` |
| xref | card number | 0 | 16 | ASCII text view + raw bytes | `app/cpy/CVACT03Y.cpy:4`; primary key `(16,0)` in `app/jcl/XREFFILE.jcl:39-52` |
| xref | customer id | 16 | 9 | digit text view + raw bytes | `CVACT03Y.cpy:5` |
| xref | account id | 25 | 11 | digit text view + raw bytes | `CVACT03Y.cpy:6`; alternate key `(11,25)` in `XREFFILE.jcl:67-82` |
| xref | filler | 36 | 14 | opaque raw bytes | `CVACT03Y.cpy:7` |

`parse(byte[])` rejects any length other than exactly 150 or 50. For the initial,
provable slice it decodes named fields with `StandardCharsets.US_ASCII`, retains the
entire original byte array defensively, and does not trim or normalize. `serialize()`
returns a defensive copy of those exact bytes. Field-mutating factories, if added, must
space-pad to exact width and reject overflow; unchanged records must never regenerate
filler. This gives a byte-exact ASCII contract and an encoding-neutral opaque round trip.

The repository contains EBCDIC binary samples and binary-transfer guidance, but no
reviewed source declares their CCSID. Therefore production EBCDIC-to-Unicode conversion
is outside the initial codec. A later `CharsetRecordCodec` may be introduced only after
the CCSID and replacement/error policy are supplied and verified; it must retain raw
bytes and have fixture-backed round trips. Guessing CP037 or silently using the platform
default charset is prohibited.

## Validation and error semantics

Structural parsing and semantic validation are separate:

- Parser failures: null input or wrong record length. These prevent constructing a
  record and identify expected/actual length without echoing record contents.
- Baseline validator: ASCII digits in COBOL `PIC 9` slices (card account/CVV; xref
  customer/account). This is a modern boundary policy, not reconstructed reader
  behavior, and returns all violations with field, offset, and rule.
- Optional business validator: card-number, status, and expiration policies remain off
  by default until authoritative domains are supplied. Copybook width and partial UI
  checks do not establish universal rules.

Validation must not log CVV or full card numbers. Diagnostic rendering identifies the
record index/type and rule; if an identifier is operationally necessary it is masked.
The library throws typed exceptions; the CLI maps usage errors to exit 2, malformed
input/validation failure to exit 3, and I/O failure to exit 4. Success is exit 0. These
portable codes intentionally replace `CEE3ABD 999`; the incompatibility is documented
because a JVM cannot reproduce the mainframe abend contract directly.

## Executable reader contract

The initial CLI shape is `card-records <card|xref> <path> --profile ascii [--validate]`.
Requiring the profile prevents opaque EBCDIC bytes from being mislabeled as displayable
ASCII; a future EBCDIC profile requires the evidenced CCSID and new fixtures. It reads
binary bytes in exact 150- or 50-byte chunks, rejects a final partial record, and does not interpret
newlines. On success it writes one ASCII record image per card input and two per xref
input, preserving the source-observed CBACT02C/CBACT03C display asymmetry. Startup/end
banners may be supported as compatibility output only when tests tie them to source;
machine diagnostics go to stderr.

This command is read-only: there are no writes, transactions, retries, idempotency keys,
or reconciliation side effects. It should stream one record at a time, close resources
deterministically, avoid retaining PAN/CVV beyond the record scope, and expose counts
(records read, rejected, output images) without sensitive field values. Outputting raw
record images is itself sensitive legacy behavior; operators must redirect and protect
stdout appropriately.

## Verification tiers and parent integration criterion

- Tier 1, deterministic layout: offset/width/total-size tests and rejection of short,
  long, and partial records.
- Tier 2, byte oracle: parse/serialize equality for synthetic boundary bytes, materialized
  150-byte ASCII card fixtures, explicitly padded 50-byte xref fixtures, and opaque
  binary/EBCDIC samples without decoding claims.
- Tier 3, semantic boundary: per-field digit violations, no trimming, filler preservation,
  defensive copying, masking, and optional validation behavior.
- Tier 4, reader/CLI: record counts, card single output, xref duplicate output, exit-code
  and stderr contracts, partial-record failure, and bounded-memory streaming.
- Tier 5, build/security: Java 21 Maven tests, PMD and SpotBugs; available Semgrep and
  Gitleaks scans with unavailability/failures and residual findings retained honestly.
- Tier 6, unavailable equivalence: COBOL/mainframe execution comparison remains pending
  until a trusted runtime and agreed encoded fixtures exist.

The strongest parent integration criterion is: at the exact committed PR head, a clean
Java 21 Maven verification plus at least one terminal-successful repository-hosted check
demonstrates both formats parse and serialize byte-exactly, the executable streams exact
record sizes and preserves display multiplicity, scanners have explicit results, and no
claim exceeds the ASCII/opaque-byte evidence boundary.

## ADRs

### ADR-001: Preserve raw bytes as the compatibility authority

Context: filler and unknown encoding bytes affect fixed-record compatibility. Decision:
models retain the complete immutable source image and unchanged serialization returns it.
Alternatives rejected: reconstructing from strings loses filler/encoding; mapping directly
to numeric Java types loses leading zeros. Consequence: safe exact round trips, with
explicit factories required for mutation.

### ADR-002: Separate parsing from validation

Context: the readers do not validate individual fields, while the modernization asks for
validation. Decision: parsing enforces only structural safety; semantic checks are an
explicit policy. Alternative rejected: rejecting all non-digit data during parse would
overclaim COBOL reader behavior. Consequence: compatibility and modern hardening can be
tested independently.

### ADR-003: ASCII first; defer EBCDIC decoding

Context: EBCDIC samples exist but no CCSID is evidenced. Decision: prove ASCII field
views and opaque byte equality; require a declared CCSID before transcoding. Alternative
rejected: guessing a common IBM charset. Consequence: production decoding is an explicit
residual gap, while byte preservation remains testable.

### ADR-004: Deliver a CLI modular monolith

Context: the requested behavior is a sequential read/display utility with no evidenced
network contract. Decision: a small executable Maven artifact with internal package
boundaries. Alternatives rejected: microservice/API introduces unsupported operational
semantics; one class obscures contract boundaries. Consequence: simple deployment and
clear extension seams.

## Security, operations, gaps, and GUI

The executable accepts a local path under caller permissions; it must not follow an
application-supplied default path, modify input, or include record contents in errors.
Dependency versions and scanner suppressions require review. Logs/metrics exclude PAN,
CVV, names, and raw bytes. Repository CI should use least-privilege `pull_request`
permissions and Java 21.

Open gaps are the production CCSID, authoritative date/status/card rules, exact desired
banners and abend mapping, absence of a COBOL runtime oracle, and unverified behavior of
other shared-copybook consumers. Coexistence is file-level: run the Java reader against
a copy of input and compare counts/output under human control; rollback is selecting the
unchanged COBOL/JCL path. No storage cutover or record rewrite is authorized. No GUI is
designed or produced, so screenshots are not applicable.
