# Java card-record slice operations

## Purpose and boundary

`modern/card-records` is a Java 21 command-line tool for losslessly validating
and round-tripping exported fixed-record files shaped like `CVACT02Y` (150-byte
card) and `CVACT03Y` (50-byte card cross-reference). It operates read-only with
respect to the input. It is not a VSAM emulator, keyed lookup service, or
producer-of-record; COBOL remains authoritative.

Build from the module directory with:

```text
mvn --batch-mode --no-transfer-progress clean verify
```

Run the packaged JAR from the repository root:

```text
java -jar modern/card-records/target/card-records-1.0.0-SNAPSHOT.jar roundtrip --type card --charset IBM1047 --input <input> --output <output>
java -jar modern/card-records/target/card-records-1.0.0-SNAPSHOT.jar roundtrip --type xref --charset US-ASCII --input <input> --output <output>
```

The charset is mandatory and allow-listed to `US-ASCII` or `IBM1047`; neither
choice asserts the unknown production CCSID. Use `--overwrite` explicitly to
replace an existing regular output. The CLI checks that input and output are
distinct, regular endpoint paths and rejects observed endpoint symlinks; these
checks do not eliminate parent-path or time-of-check/time-of-use races.

## Exit contract

| Code | Category | Meaning |
|---:|---|---|
| 0 | `SUCCESS` | Every fixed-width record validated and output was atomically published. |
| 2 | `USAGE` | Command/options or path relationship is invalid. |
| 3 | `INPUT_IO` | Input is unavailable, unsuitable, or fails while reading. |
| 4 | `TRUNCATED_RECORD` | A trailing chunk is shorter than the selected record width. |
| 5 | `INVALID_RECORD` | A declared `PIC 9` field contains a non-display digit. |
| 6 | `ENCODING` | Charset selection, decoding, or encoding failed. |
| 7 | `OUTPUT_IO` | Output creation, write, cleanup, overwrite, or atomic publication failed. |

The tool writes a sibling temporary file, requests POSIX mode `0600` when
supported, and requires atomic move for publication. On failure it does not
publish a new final output and attempts to remove the temporary file. Existing
final content remains unchanged before publication. Unsupported atomic moves
fail closed.

## Security and observability

Stdout reports aggregate success only. Error diagnostics may include record
ordinal, field, range, and category, but never PAN, CVV, embossed name, raw
record bytes, or user file paths. Public record APIs expose PAN only through an
explicit last-four method and do not expose CVV. Do not add payload logging.

Input files retain their permissions. On non-POSIX providers the output uses
provider-default ACLs, which deployment must constrain. Java heap copies cannot
be reliably zeroized; avoid long-lived record retention and diagnostic dumps.

## Reconciliation and rollback

For a coexistence observation, compare input/output byte counts, record counts,
and cryptographic hashes without printing data. A producer or cutover role
requires separate approval, known production CCSID, a host oracle, and
reconciliation design. Rollback is stopping Java scheduling, retaining the
original exported input, and continuing the unchanged COBOL process.

No GUI exists, so screenshots are not applicable.
