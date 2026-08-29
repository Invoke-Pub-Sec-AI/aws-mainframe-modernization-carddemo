# Java 21 card-record slice target architecture

## Decision and evidence boundary

This architecture covers only the `CVACT02Y` 150-byte card record and
`CVACT03Y` 50-byte card cross-reference record read by `CBACT02C` and
`CBACT03C`. It is derived from immutable legacy source
`59cc6c2fd7ebd7ef7925cad552a01a4b8b6e4d5e` and the reviewed estate document
`docs/modernization/legacy/card-record-estate.md`. The architecture was first
committed at `f128ffb8a0acaa745c279fc5461ce2c8464e87bc`; current revision state is
tracked in `docs/modernization/current/README.md`.

The source proves declared layouts, sequential read control flow, and COBOL
file-status branches. It does not provide a host execution oracle, production
CCSID, VSAM implementation, or proof of Java/host equivalence. The Java slice
therefore provides a deterministic fixed-record file seam, not a VSAM emulator.

## Component model

The target is one small Java 21 Maven module under `modern/card-records/`:

```text
CLI (files, charset, record type)
  -> fixed-record stream reader
    -> CardRecordCodec | CardXrefRecordCodec
      -> immutable record value + validation report
    -> redacted diagnostics / deterministic exit status
```

- **Value records** own field values plus every filler byte. Numeric display
  fields remain fixed-width strings so leading zeroes cannot be lost.
- **Codecs** own byte offsets, decoding, encoding, structural checks, and
  serialization. They are the sole byte/character boundary.
- **Validation** distinguishes structural errors (wrong record byte length,
  unrepresentable output) from target-policy field findings (non-display-digit
  `PIC 9`). Parsing never silently trims, normalizes, or repairs input.
- **Stream/CLI adapter** reads exact fixed-size chunks and exposes an executable
  file contract. Domain codecs do not depend on files, Maven, or CLI classes.

No database, web service, transaction manager, asynchronous interface, or GUI
is justified for this bounded slice. A single record transformation is atomic;
there is no multi-record transaction. Screenshots are not applicable.

## Record contracts

All offsets are zero-based, half-open byte ranges. `CardRecord`: card number
`[0,16)`, account ID `[16,27)`, CVV `[27,30)`, embossed name `[30,80)`,
expiration `[80,90)`, active status `[90,91)`, filler `[91,150)`. `CardXrefRecord`:
card number `[0,16)`, customer ID `[16,25)`, account ID `[25,36)`, filler
`[36,50)`. Evidence: `app/cpy/CVACT02Y.cpy:2-11` and
`app/cpy/CVACT03Y.cpy:2-8`; the reader FDs independently state 150 and 50 bytes
at `app/cbl/CBACT02C.cbl:29-40` and `app/cbl/CBACT03C.cbl:29-40`.

### Encoding and exact-byte preservation

The public codec contract accepts and returns `byte[]` of exactly 150 or 50
bytes and requires an explicitly supplied, allow-listed single-byte `Charset`.
The CLI requires `--charset`; supported values are US-ASCII and IBM1047. The
Java 21 tests verify IBM1047 availability and fixture use, but this does not
identify the production CCSID. There is no platform-default fallback.

Parsing retains an immutable copy of the complete input and the filler slices.
An unchanged parsed value serializes to the original bytes exactly, including
spaces, filler, and byte values whose decoded glyph is not normalized. For an
edited value, each field is encoded independently and must produce its declared
byte width; otherwise serialization fails. This makes character count unequal
to byte count an explicit error. Charset decoder/encoder malformed or
unmappable input actions are `REPORT`, never replacement.

## Validation and errors

`parse(byte[], Charset)` rejects null, a wrong byte length, or undecodable bytes
and otherwise returns an immutable record, including when a declared `PIC 9`
field contains non-digits. `validate(record)` returns an ordered list of typed
findings with severity `ERROR`; the initial policy emits `ERROR` for each
non-display-digit `PIC 9` field. It reports field/range/reason but never raw
record data. Display numeric fields are checked for encoded decimal digits
without converting them to numbers. Card number and character fields
retain their bytes; no Luhn, date, `Y/N`, alphabetic-name, referential-integrity,
or uniqueness rule is claimed by default. Those rules are unproven or specific
to the online updater (`app/cbl/COCRDUPC.cbl:762-943`). Optional future policy
validation must be separate from lossless parsing.

The `roundtrip` CLI is strict: it validates every parsed record and treats any
`ERROR` finding as `INVALID_RECORD`. It emits only redacted diagnostics, does
not commit an output file, and deletes its temporary output. Thus the codec can
losslessly inspect source-shaped but invalid data while the executable refuses
to publish it. Tests must prove that non-digit data parses, produces the named
finding, serializes unchanged through the codec, and causes the strict CLI to
fail without a final or residual temporary output.

Errors are stable categories: `USAGE`, `INPUT_IO`, `TRUNCATED_RECORD`,
`INVALID_RECORD`, `ENCODING`, and `OUTPUT_IO`. The CLI returns distinct,
documented non-zero codes, writes concise redacted diagnostics to stderr, and
does not emit partial output: output is written to a sibling temporary file and
atomically moved where the filesystem supports it. Existing output requires an
explicit overwrite option. Invocation is idempotent for identical input and
options.

## Security and observability

Card number, CVV, embossed name, and entire raw records are sensitive. They
must not appear in logs, exceptions, test names, CI annotations, or stdout.
Value types must override or avoid generated `toString` output that could reveal
fields; PAN may be represented only as an explicitly requested last-four form,
and CVV is always fully redacted. Tests capture stdout, stderr, exception text,
and value rendering using sentinel PAN/CVV values. Defensive copies reduce
aliasing but Java heap copies cannot be reliably zeroized; that residual memory
risk is documented rather than represented as solved.
Diagnostics may include record ordinal, record type, field name, byte range,
and error category. In particular, the legacy `DISPLAY` of the full card record
is intentionally not reproduced because it exposes CVV
(`app/cbl/CBACT02C.cbl:74-80`). The CLI output is a binary file only; stdout
reports generic success rather than record data or counts. Inputs retain their existing permissions; newly created
output follows the owner-only POSIX/non-POSIX residual rule below. The slice
does not claim encryption or secure deletion.

## Executable seam

The initial CLI is equivalent to:

```text
card-records roundtrip --type card|xref --charset <name> --input <path> --output <path> [--overwrite]
```

It reads fixed chunks, fails on a trailing partial record, parses and validates
each record, serializes it, and writes the result. It preserves input order.
Unlike VSAM, it provides no keyed lookup or alternate index. Unlike the legacy
readers, it does not reproduce start/end banners, duplicate xref display, file
status numbers, or `CEE3ABD 999`; these are explicit incompatibilities whose
migration path is operational mapping to the documented CLI exit categories.

The output path must not alias the input after normalized absolute-path and,
where available, same-file checks. A sibling temporary file uses an
unpredictable name and exclusive creation; it is never opened through a
caller-supplied symlink. On POSIX file stores it is created owner-read/write
only (`0600`) and the final file retains that mode. On stores without POSIX
attributes, provider-default ACLs are an explicit residual risk that deployment
must constrain. Every failure path attempts temp cleanup and reports cleanup
failure without exposing data. Existing final output is rejected unless
overwrite is explicit. Publication requires `ATOMIC_MOVE`; unsupported atomic
replacement fails closed rather than falling back to a visible partial copy.

## Build, tests, and CI

Maven must compile with `--release 21`; pin plugin versions and use JUnit 5.
Unit tests cover every boundary and declared field, wrong lengths, digits,
leading zeroes, blank/opaque filler, defensive copying, unencodable edits, and
redacted errors. Fixture tests split repository EBCDIC card/xref files into
50 exact records and assert parse/serialize byte equality. ASCII card lines may
be tested after newline removal; the 36-character ASCII xref fixture is not a
50-byte oracle. CLI tests cover multi-record order, empty file, truncated tail,
no partial output, and exit codes. Tests must use synthetic CVVs and must not
print fixture records.

The strongest integration criterion is: on Java 21, Maven tests round-trip all
50 EBCDIC card records (7,500 bytes) and all 50 EBCDIC xref records (2,500
bytes) byte-for-byte through the executable seam, with negative/error and log
redaction tests passing. This is fixture compatibility, not host equivalence.
CI at `.github/workflows/modernization-ci.yml` uses `pull_request`, least
privilege `contents: read`, Java 21, and runs Maven verification plus configured
PMD and SpotBugs. Semgrep and Gitleaks results remain separately recorded when
available; unavailable tools and residual findings remain explicit.

## Coexistence, migration, and rollback

The Java artifact initially runs read-only beside the COBOL/VSAM estate against
exported fixed-record files. COBOL remains system of record. Compare byte counts,
record counts, whole-file and per-record SHA-256 hashes, key/order observations,
and validation categories without exposing record data.
Promotion to any producer role requires a separately approved charset, host
oracle comparison, operational ownership, and reconciliation design. Rollback
is stopping Java invocation and retaining the original input and COBOL job;
because initial operation does not update VSAM, no data rollback is required.

## ADRs

### ADR-001: Lossless bytes with explicit decoding

**Decision:** bytes are authoritative; require a single-byte charset and retain
original/filler bytes. **Alternatives:** strings with trimming (breaks fidelity),
platform charset (non-repeatable), packed numeric types (lose zeroes).
**Consequence:** edits can fail encoding; callers handle byte-aware errors.

### ADR-002: Separate contract validation from business policy

**Decision:** enforce length/encoding/display digits, but do not universalize
online updater rules. **Alternative:** enforce date, Luhn, and `Y/N` immediately.
**Consequence:** parser fidelity is testable while unproven rules remain gaps.

### ADR-003: Fixed-file CLI before VSAM replacement

**Decision:** implement an executable streaming file seam and coexist read-only.
**Alternatives:** one-for-one VSAM emulation or a service/database redesign.
**Consequence:** bounded delivery is useful and reversible, but keyed behavior,
ordering, file statuses, and transactions remain out of scope.

### ADR-004: Redact rather than reproduce DISPLAY

**Decision:** never log record payloads or CVV. **Alternative:** reproduce reader
SYSOUT. **Consequence:** deliberate security incompatibility; operational proof
uses counts/hashes/categories rather than record text.

## Assumptions, gaps, and acceptance

Production CCSID, host ordering, malformed-host-data behavior, and business
value sets remain unknown. IBM1047 is tested in the current Java runtime, but
no production charset is inferred from a filename. No legacy runtime comparison is possible with current
evidence. Human acceptance remains pending.

Architecture acceptance requires source-linked offsets, explicit encoding and
security boundaries, buildable component contracts, documented incompatibilities,
coexistence/rollback, dependency-ordered implementation criteria, independent
review, and digest-backed publication. Implementation acceptance additionally
requires the integration criterion above and no secret-bearing output.
