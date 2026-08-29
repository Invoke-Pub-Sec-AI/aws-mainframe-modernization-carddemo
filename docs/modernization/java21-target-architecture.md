# Java 21 card-record target architecture

## Scope, evidence, and assurance boundary

This design is for a bounded, executable Java 21 Maven slice that reads and writes the records described by `CVACT02Y` and `CVACT03Y`. It is based on immutable source revision `59cc6c2fd7ebd7ef7925cad552a01a4b8b6e4d5e` and the reviewed evidence committed at `2878a3cc708f111486ecd365f91402d108e60cd6`. The as-is programs are sequential readers over VSAM KSDS files: `CBACT02C` selects `CARDFILE`, copies `CVACT02Y`, and displays each record (`app/cbl/CBACT02C.cbl:29-45,71-85,92-115`); `CBACT03C` does the same for `XREFFILE` and `CVACT03Y` (`app/cbl/CBACT03C.cbl:29-45,71-85,92-115`). Both treat status `00` as success, `10` as EOF, and otherwise call `CEE3ABD` (`app/cbl/CBACT02C.cbl:118-173`, `app/cbl/CBACT03C.cbl:118-173`).

The target preserves fixed-width record structure and lossless bytes; it does not emulate VSAM, DD-name resolution, EBCDIC collation, CICS, or `CEE3ABD`. No executable mainframe oracle or captured reader output exists. Structural and fixture checks can establish codec correctness against the reviewed layouts, but not full legacy equivalence. There is no GUI in this slice, so screenshots are not applicable.

## Target boundary and module layout

Create one repository-root Maven project (`pom.xml`) with production code under `src/main/java` and tests/resources under `src/test`. It targets Java release 21 and produces an executable JAR. One module is sufficient because the bounded slice has a single release and no independently deployed component; Java packages enforce the boundaries without premature multi-module build complexity.

| Package / component | Responsibility | Must not own |
|---|---|---|
| `...cardrecord.model` | Immutable `CardRecord` and `CardCrossReferenceRecord` values, including opaque filler bytes | file I/O, charset lookup, CLI parsing |
| `...cardrecord.codec` | Exact-length decode/encode, field slicing, `PIC 9` validation, and provenance metadata | newline framing, path access, display formatting |
| `...cardrecord.io` | Fixed-record stream iteration for canonical 150/50-byte data; separate ASCII xref import adapter | domain validation policy, CLI exit codes |
| `...cardrecord.cli` | Command selection, charset/config validation, input/output streams, diagnostics, exit status | byte offsets or duplicated codec logic |

Public interfaces should remain narrow:

```java
interface FixedWidthCodec<T> {
    int recordLength();
    T parse(byte[] record, Charset charset);
    byte[] serialize(T value, Charset charset);
}

interface FixedRecordReader<T> {
    Stream<T> read(InputStream input, Charset charset) throws IOException;
}
```

Concrete `CardRecordCodec` and `CardCrossReferenceRecordCodec` expose layout constants and field provenance. Readers consume exact fixed-size blocks and fail on a trailing partial block. The CLI selects record type (`card` or `xref`), operation (`validate` or `round-trip`), charset, and input/output paths. `validate` parses all records without emitting sensitive field values; `round-trip` serializes each parsed value to an output stream. Diagnostics include record index, field name, and error category, never the card number, CVV, or raw record. Success is exit `0`, validation/input errors are a stable nonzero usage/data exit, and unexpected I/O is a distinct nonzero exit. Exact numeric values should be documented by the implementation and covered by CLI tests.

The command-line boundary intentionally replaces COBOL `DISPLAY` and `CEE3ABD`; byte output is the compatibility surface. Replicating `CBACT03C`'s duplicate display (`app/cbl/CBACT03C.cbl:76-78,92-96`) would add a known legacy quirk without serving record interoperability, so it is not a target requirement. A future presentation adapter may reproduce captured output if an oracle becomes available.

## Canonical schemas and validation policy

Offsets are zero-based and lengths are bytes in the selected single-byte charset.

| Record | Field | Offset | Length | Java validation | Provenance |
|---|---|---:|---:|---|---|
| card | card number | 0 | 16 | any round-trippable bytes | `app/cpy/CVACT02Y.cpy:4-5`; KSDS key `app/jcl/CARDFILE.jcl:78-88` |
| card | account id | 16 | 11 | encoded digits `0`-`9` only | `app/cpy/CVACT02Y.cpy:6` (`PIC 9(11)`) |
| card | CVV code | 27 | 3 | encoded digits `0`-`9` only | `app/cpy/CVACT02Y.cpy:7` (`PIC 9(03)`) |
| card | embossed name | 30 | 50 | any round-trippable bytes | `app/cpy/CVACT02Y.cpy:8` |
| card | expiration text | 80 | 10 | any round-trippable bytes; no inferred date rule | `app/cpy/CVACT02Y.cpy:9` |
| card | active status | 90 | 1 | any round-trippable byte; no inferred enum | `app/cpy/CVACT02Y.cpy:10` |
| card | filler | 91 | 59 | opaque, retained byte-for-byte | `app/cpy/CVACT02Y.cpy:11` |
| xref | card number | 0 | 16 | any round-trippable bytes | `app/cpy/CVACT03Y.cpy:4-5` |
| xref | customer id | 16 | 9 | encoded digits `0`-`9` only | `app/cpy/CVACT03Y.cpy:6` (`PIC 9(09)`) |
| xref | account id | 25 | 11 | encoded digits `0`-`9` only | `app/cpy/CVACT03Y.cpy:7`; alternate key `app/jcl/XREFFILE.jcl:67-80` |
| xref | filler | 36 | 14 | opaque, retained byte-for-byte | `app/cpy/CVACT03Y.cpy:8` |

Wrong canonical length and non-digit bytes in `PIC 9` regions are rejected. The digit rule is a deliberate target validation derived from the picture clauses; neither reader program demonstrates field-level rejection. `PIC X` values are not trimmed or normalized. Text accessors may be convenient views, but the model or codec must retain original fixed-width bytes so `serialize(parse(bytes))` is byte-identical, including trailing spaces and non-space filler. Serialization rejects a value that cannot be encoded without replacement or does not occupy its declared byte width.

## Charset and import decisions

The charset is explicit at every external boundary and must be an ASCII-compatible or EBCDIC-compatible single-byte charset supported by the JDK. The codec verifies that encoded `0` through `9` each occupy one byte and uses those encoded bytes for `PIC 9` checks; it must not assume ASCII byte values when IBM-1047 is selected. UTF-8 and other variable-width encodings are rejected even if a particular fixture happens to contain only ASCII characters. There is no process-global default-charset fallback.

Canonical xref input is always 50 bytes. The checked-in `app/data/ASCII/cardxref.txt` contains 36-character lines, whereas `CVACT03Y` and `XREFFILE.jcl` require 50 bytes (`app/cpy/CVACT03Y.cpy:2-8`, `app/jcl/XREFFILE.jcl:39-44`). A separately named ASCII fixture importer may accept exactly 36 bytes before `LF` or `CRLF`, append fourteen bytes encoding the space character, and then invoke the canonical codec. It rejects other line widths, embedded line breaks, and non-ASCII-compatible charsets. This is an import policy for repository fixtures, not a second canonical record format. Canonical serialization always emits 50 bytes and never strips filler.

The EBCDIC fixture files have exact aggregate sizes, and IBM-1047 is a plausible interpretation, but the repository does not prove its production code page. Therefore `IBM1047` may be an explicit test/runtime selection, never an implicit production default. Deployment owners must confirm the code page before migration acceptance.

## Data, security, and operational contracts

- Input/output is streaming and record-ordered. No transaction spans files; a failed `round-trip` command must write to a caller-selected new/temporary destination or fail if input and output resolve to the same path, preventing in-place corruption. Atomic final rename is a caller/deployment concern.
- The fixed-record reader preserves physical order but does not claim VSAM key ordering or alternate-index behavior. Key uniqueness and relational consistency between card and xref records are outside this slice.
- Card number and CVV are sensitive. Do not log record contents, command arguments containing data, or failed byte slices. Logs/diagnostics contain record index and metadata only.
- Parsing and serialization are deterministic and have no time, network, locale, or default-charset dependency. Memory is bounded to one record plus stream buffers.
- Provenance is maintained in Javadoc or a checked-in mapping table referring to copybook/JCL paths and lines. The misspelled COBOL name `CARD-EXPIRAION-DATE` remains in provenance, while idiomatic Java may use `expirationDateText`.

## Verification architecture

JUnit tests cover every offset boundary, exact 150/50 lengths, too-short/too-long input, every `PIC 9` field, opaque non-space filler, unencodable characters, unsupported variable-width charsets, stream truncation, multiple-record order, CLI redaction, and exit codes. Golden tests use deterministic synthetic records rather than publishing additional card-like secrets. For ASCII and an explicitly available EBCDIC charset, assert `serialize(parse(bytes))` equals the original byte array. The 36-byte importer gets positive LF/CRLF cases and negative 35/37-byte cases; its result must be a 50-byte canonical record with fourteen encoded spaces.

Maven gates are `mvn verify` with compiler release 21, Surefire/JUnit 5, JaCoCo coverage, PMD, and SpotBugs (including FindSecBugs if dependency resolution permits). Semgrep and Gitleaks remain repository-level external gates because they are not Maven bytecode plugins. Pin plugin/dependency versions and fail the build on test, PMD, or SpotBugs findings. Build and scanner availability/failures must be reported explicitly rather than converted to a pass.

Parent-level integration acceptance is: from a clean exact commit on Java 21, `mvn verify` succeeds; the CLI parses and byte-exactly round-trips all structurally valid 150-byte card and 50-byte xref fixture records under an explicitly selected charset; the separate 36-byte ASCII importer deterministically pads to canonical 50-byte records; negative length/numeric/charset cases fail without disclosing sensitive bytes; PMD, SpotBugs, Semgrep, and Gitleaks results are retained; and all claims remain bounded by the absent mainframe oracle.

## ADRs

### ADR-001: Byte-preserving codecs with explicit single-byte charset

**Decision.** Keep canonical records as fixed byte layouts, require a caller-selected validated single-byte charset, and retain `PIC X` and filler bytes losslessly. **Alternatives rejected.** Java `String`-only models and platform-default charset would lose byte identity; hard-coding ASCII would exclude EBCDIC fixtures; silently defaulting IBM-1047 would overstate uncertain code-page evidence. **Consequences.** APIs are slightly more explicit, but byte-exact tests and later oracle comparison remain possible. **Evidence.** `CVACT02Y`, `CVACT03Y`, corresponding JCL lengths, and the encoding gap in `docs/modernization/legacy-card-records.md`.

### ADR-002: Strict canonical lengths; isolated 36-byte xref importer

**Decision.** The xref codec accepts exactly 50 bytes. A separate ASCII-line importer accepts the repository's exact 36-character fixture shape and appends fourteen encoded spaces. **Alternatives rejected.** Letting the codec accept both widths would make serialization semantics ambiguous; rejecting the fixture entirely would discard useful bounded evidence. **Consequences.** The padding rule is visible and testable and cannot accidentally redefine the VSAM contract. **Evidence.** `app/cpy/CVACT03Y.cpy:2-8`, `app/jcl/XREFFILE.jcl:39-44`, and measured `app/data/ASCII/cardxref.txt` line length.

### ADR-003: Target validation is explicit and narrower than business validation

**Decision.** Reject wrong lengths and non-digits in `PIC 9` fields; preserve `PIC X` without inferred formats or enums. **Alternatives rejected.** Zero validation misses declared numeric representation; date/status/card-number rules are not evidenced. **Consequences.** Validation is stronger than the observed reader logic and must not be presented as COBOL behavioral equivalence. **Evidence.** Picture clauses in both copybooks and the absence of validation in `CBACT02C`/`CBACT03C`.

### ADR-004: CLI/stream adapter instead of VSAM emulation

**Decision.** Deliver an executable streaming CLI around canonical codecs and fixed-record readers. **Alternatives rejected.** Implementing VSAM, DD mapping, or CICS in this slice would exceed available contracts; duplicating console-display quirks offers no interoperability value. **Consequences.** The slice is locally executable and testable, while VSAM ordering, status mapping, and job integration remain future adapters. **Evidence.** reader and JCL dependency evidence in `docs/modernization/dependency-evidence.md`.

## Residual gaps and required human decisions

- Confirm the production EBCDIC code page and obtain representative, approved records before operational use.
- Obtain a mainframe run or trusted captured output to compare ordering, status/error behavior, and any required display formatting. Until then, legacy equivalence remains unproven.
- Decide deployment DD-name/path mapping, VSAM extraction/cutover, reconciliation, rollback, and key/index validation outside this codec slice.
- Confirm whether the target's stricter `PIC 9` rejection is operationally acceptable and how invalid legacy records are quarantined.
- GUI evidence is not applicable because the target is a CLI/library slice. Human acceptance remains pending.
