# Current Java 21 card-record slice

## What is implemented

The repository-root Maven project targets Java release 21 and builds an executable JAR whose entry point is
`com.amazonaws.carddemo.cardrecord.cli.CardRecordCli`. It is an offline fixed-record validator/converter; it
does not connect to VSAM, reproduce DD-name resolution, or claim `CBACT02C`/`CBACT03C` runtime equivalence.

`CardRecordCodec` accepts exactly 150 bytes and maps the `CVACT02Y` boundaries: card number 0..15, account ID
16..26, CVV 27..29, embossed name 30..79, expiration text 80..89, active status 90, and opaque filler 91..149.
`CardCrossReferenceRecordCodec` accepts exactly 50 bytes and maps `CVACT03Y`: card number 0..15, customer ID
16..24, account ID 25..35, and opaque filler 36..49. `PROVENANCE` metadata on each codec links every field to
the copybook source. The original misspelling `CARD-EXPIRAION-DATE` is retained in that metadata.

Both codecs require an explicit JDK charset whose characters occupy one byte, and reject any field slice whose
bytes do not decode and re-encode identically in that charset. Numeric `PIC 9` fields must use that charset's
encoded digits. This rejection policy is an intentional Java target rule derived from the
copybooks; the legacy reader programs do not demonstrate equivalent validation. `PIC X` fields are neither
trimmed nor normalized, and filler is defensively copied and retained byte-for-byte. Exceptions and model
`toString()` output do not include record contents.

`FixedBlockProcessor` reads exact blocks in physical order with memory bounded to one record and rejects a
partial trailing block with its zero-based record index. `AsciiXrefLineImporter` is a separate adapter for the
repository's exact 36-byte ASCII rows terminated by LF or CRLF; it appends 14 ASCII-compatible encoded spaces
before invoking the canonical 50-byte codec. It does not broaden canonical xref parsing.

The implemented component flow is `CardRecordCli` (`...cardrecord.cli`) -> `FixedBlockProcessor` or the
isolated `AsciiXrefLineImporter` (`...cardrecord.io`) -> `CardRecordCodec` or
`CardCrossReferenceRecordCodec` (`...cardrecord.codec`) -> immutable `CardRecord` or
`CardCrossReferenceRecord` values (`...cardrecord.model`). The CLI owns paths, option parsing, exit codes, and
redacted diagnostics; stream adapters own framing; codecs own fixed byte offsets, digit representation, and
the source-linked `PROVENANCE` tables; models own values and defensively copied filler. The implementation
anchors are `src/main/java/com/amazonaws/carddemo/cardrecord/cli/CardRecordCli.java`,
`src/main/java/com/amazonaws/carddemo/cardrecord/io/FixedBlockProcessor.java`,
`src/main/java/com/amazonaws/carddemo/cardrecord/io/AsciiXrefLineImporter.java`,
`src/main/java/com/amazonaws/carddemo/cardrecord/codec/CardRecordCodec.java`, and
`src/main/java/com/amazonaws/carddemo/cardrecord/codec/CardCrossReferenceRecordCodec.java`.

## Build and command use

Build and run the complete unit, integration, coverage, PMD, and SpotBugs gates:

```text
mvn -B verify
```

The CLI syntax is:

```text
java -jar target/card-record-modernization-1.0.0-SNAPSHOT.jar \
  validate --type card|xref|xref-ascii --charset CHARSET --input INPUT

java -jar target/card-record-modernization-1.0.0-SNAPSHOT.jar \
  round-trip --type card|xref|xref-ascii --charset CHARSET --input INPUT --output NEW_OUTPUT
```

`round-trip` refuses a normalized or filesystem-equivalent input/output path and creates only a new output
file. Exit statuses are 0 success, 64 command/option error, 65 data/validation error, and 74 I/O error.
Diagnostics identify only an error category and, where known, a record index.

Output creation is not transactional: validation or I/O failure after an earlier record was written leaves a
partial new file. Operational callers should select a temporary destination, remove it after failure, and
rename it only after exit 0. Atomic rename, reconciliation, and rollback remain deployment responsibilities.

## Verification and limits

Tests cover all declared widths and numeric-field digit representation, non-space filler, defensive copying, ASCII and explicit
IBM1047 byte identity, variable-width/unencodable charset rejection, fragmented reads, order, truncation,
35/36/37-byte importer cases, LF/CRLF, CLI exits, same-path prevention, redaction, and repository fixtures.
Repository EBCDIC blocks are byte-identical under an explicit IBM1047 interpretation, but the repository does
not establish that as the production code page. ASCII card rows are tested after removing text line framing;
ASCII xref rows pass only through the importer.

No GUI is present, so screenshots are not applicable. Production code-page confirmation, approved production
records, a mainframe behavior oracle, VSAM key/index and collation checks, operational extraction/cutover,
reconciliation, rollback, product approval of strict `PIC 9` rejection, and stronger environment reproducibility
(a Maven wrapper/toolchain and dependency checksum lock) remain required. Direct dependency and plugin versions
are pinned, but those controls are not present. Human acceptance is pending.
