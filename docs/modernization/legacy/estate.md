# Legacy card-record estate

## Evidence scope

This document describes the repository at immutable source revision
`59cc6c2fd7ebd7ef7925cad552a01a4b8b6e4d5e`. It is limited to the batch readers
`CBACT02C` and `CBACT03C`, their `CVACT02Y` and `CVACT03Y` contracts, and directly
relevant storage/runtime surfaces. Claims marked `semantically_reviewed` were checked
against the cited source excerpts. No mainframe job or COBOL executable was run in this
workspace; runtime statements are source reconstruction, not execution evidence.

## Fixed-width contracts

COBOL character positions below are one-based and inclusive. For a Java byte-array
implementation, the corresponding start offset is one less. All fields in these two
copybooks are DISPLAY character/numeric fields rather than `COMP`, so their declared
lengths add directly to the record length. The repository does not declare a code page
in either copybook.

### `CVACT02Y`: 150-character card record

| Position | Zero-based start | Length | COBOL field | Clause | Meaning supported by source |
|---:|---:|---:|---|---|---|
| 1-16 | 0 | 16 | `CARD-NUM` | `PIC X(16)` | Card number and primary KSDS key |
| 17-27 | 16 | 11 | `CARD-ACCT-ID` | `PIC 9(11)` | Account identifier and alternate-index key |
| 28-30 | 27 | 3 | `CARD-CVV-CD` | `PIC 9(03)` | CVV code |
| 31-80 | 30 | 50 | `CARD-EMBOSSED-NAME` | `PIC X(50)` | Embossed name |
| 81-90 | 80 | 10 | `CARD-EXPIRAION-DATE` | `PIC X(10)` | Expiration date (misspelling is the source name) |
| 91 | 90 | 1 | `CARD-ACTIVE-STATUS` | `PIC X(01)` | Active status |
| 92-150 | 91 | 59 | `FILLER` | `PIC X(59)` | Reserved/padding, no semantics evidenced |

Evidence status: `semantically_reviewed`. The copybook declares the structure and
record length ([`app/cpy/CVACT02Y.cpy`](../../../app/cpy/CVACT02Y.cpy), lines 2-11).
`CBACT02C` independently declares a 16-character key plus 134 characters and reads into
the copybook record ([`app/cbl/CBACT02C.cbl`](../../../app/cbl/CBACT02C.cbl), lines
29-45 and 92-103). `CARDFILE.jcl` defines a 150-byte fixed-size VSAM cluster, primary
key `(16,0)`, and account alternate key `(11,16)`
([`app/jcl/CARDFILE.jcl`](../../../app/jcl/CARDFILE.jcl), lines 48-63 and 78-92).

### `CVACT03Y`: 50-character card cross-reference record

| Position | Zero-based start | Length | COBOL field | Clause | Meaning supported by source |
|---:|---:|---:|---|---|---|
| 1-16 | 0 | 16 | `XREF-CARD-NUM` | `PIC X(16)` | Card number and primary KSDS key |
| 17-25 | 16 | 9 | `XREF-CUST-ID` | `PIC 9(09)` | Customer identifier |
| 26-36 | 25 | 11 | `XREF-ACCT-ID` | `PIC 9(11)` | Account identifier and alternate-index key |
| 37-50 | 36 | 14 | `FILLER` | `PIC X(14)` | Reserved/padding, no semantics evidenced |

Evidence status: `semantically_reviewed`. The copybook declares the structure and
record length ([`app/cpy/CVACT03Y.cpy`](../../../app/cpy/CVACT03Y.cpy), lines 2-8).
`CBACT03C` independently declares a 16-character key plus 34 characters and reads into
the copybook record ([`app/cbl/CBACT03C.cbl`](../../../app/cbl/CBACT03C.cbl), lines
29-45 and 92-103). `XREFFILE.jcl` defines a 50-byte fixed-size cluster, primary key
`(16,0)`, and account alternate key `(11,25)`
([`app/jcl/XREFFILE.jcl`](../../../app/jcl/XREFFILE.jcl), lines 39-52 and 67-82).

## Reader behavior and error contract

Both programs are sequential indexed-file readers. They open the assigned DD, read each
record into its copybook layout, display the complete record, and close the file.
`CBACT02C` displays each successful record once. `CBACT03C` contains a consequential
source asymmetry: it displays each successful cross-reference record inside the read
paragraph (line 96) and again in the caller (line 78), so its source-defined output has
two record displays per successful read.
File status `00` is success and `10` is EOF. Any other open/read/close status is displayed
and ends in `CALL 'CEE3ABD'` with abend code 999. This is `semantically_reviewed` source
reconstruction, not an executed trace: `CBACT02C` lines 69-158 and `CBACT03C` lines
69-158.

The programs do **not** parse delimited input, validate individual fields, normalize
values, or define a standalone serialization algorithm. A faithful bounded Java record
slice can preserve byte positions and round-trip bytes, but stricter checks (record
length, ASCII digits in `PIC 9` fields, status/date/card rules) must be labeled
modern boundary validation unless separately tied to another consumer's behavior.

The source does show that other programs interpret individual fields. For example,
`COCRDUPC` splits expiration text at positions 1-4, 6-7 and 9-10 and performs screen-edit
validation before updating card data ([`app/cbl/COCRDUPC.cbl`](../../../app/cbl/COCRDUPC.cbl),
lines 641-714, 1354-1367 and 1503-1517). That supports an observed `YYYY?MM?DD`
shape but does not prove the separator characters or a universal record-level validator.

## Storage, load, and runtime surfaces

- `CARDFILE.jcl` deletes/recreates `AWS.M2.CARDDEMO.CARDDATA.VSAM.KSDS`, loads it by
  IDCAMS `REPRO` from `CARDDATA.PS`, builds the account alternate index, and opens CICS
  files (`semantically_reviewed`, lines 19-123).
- `XREFFILE.jcl` performs the equivalent KSDS load and account alternate-index build for
  `CARDXREF` (`semantically_reviewed`, lines 19-102).
- `READCARD.jcl` runs `CBACT02C` from `AWS.M2.CARDDEMO.LOADLIB` with DD `CARDFILE`
  bound to the card KSDS (`semantically_reviewed`, lines 19-28).
- `READXREF.jcl` runs `CBACT03C` with DD `XREFFILE` bound to the cross-reference KSDS
  (`semantically_reviewed`, lines 19-28).
- `samples/proc/BUILDBAT.prc` invokes IBM `IGYCRCTL`, resolves copybooks through
  `SYSLIB`, and links with `HEWL`; it is explicitly a sample requiring environment
  adaptation (`semantically_reviewed`, lines 19-83). `samples/jcl/BATCMP.jcl` is the
  parameterized sample entry point (lines 22-42). Neither was executed here.
- The README identifies the two source datasets as FB 150/50 and directs binary transfer
  for EBCDIC sample data ([`README.md`](../../../README.md), lines 126-140).

## Dependency and consumer map

| Source | Direct dependency or consumer | Evidence and interpretation |
|---|---|---|
| `CBACT02C` | `CVACT02Y`, DD `CARDFILE`, KSDS card data, `CEE3ABD` | `semantically_reviewed`; program lines 29-45, 92-158; `READCARD.jcl` lines 22-26 |
| `CBACT03C` | `CVACT03Y`, DD `XREFFILE`, KSDS xref data, `CEE3ABD` | `semantically_reviewed`; program lines 29-45, 92-158; `READXREF.jcl` lines 22-26 |
| `CVACT02Y` | online card view/list/update, transaction batch, import/export | `source_excerpt_checked`; COPY sites include `COACTVWC`, `COCRDLIC`, `COCRDUPC`, `CBTRN01C`, `CBIMPORT`, `CBEXPORT` |
| `CVACT03Y` | account/card lookup, billing, transaction posting/reporting, import/export | `source_excerpt_checked`; COPY sites include `COACTVWC`, `COACTUPC`, `COTRN02C`, `CBTRN01C/02C/03C`, `COBIL00C`, `CBIMPORT`, `CBEXPORT` |
| Both datasets | CICS file definitions | `source_excerpt_checked`; [`app/csd/CARDDEMO.CSD`](../../../app/csd/CARDDEMO.CSD), lines 1-69, names base clusters and alternate-index paths |

This is a shared-record seam with many consumers. Changing positions, digit handling,
padding, encoding, key offsets, or filler preservation can affect batch, CICS, import,
export, and indexed access even when the two reader programs still compile.

## Sample-data observations

Commands executed locally at revision `59cc6c2` found 50 records in each EBCDIC sample:
the files are exactly 7,500 and 2,500 bytes, consistent with 150 and 50 bytes per record.
The ASCII card file has 50 lines of 150 visible characters. The ASCII cross-reference
file has 50 lines of only 36 visible characters: its 14-character filler is absent rather
than materialized as trailing spaces. A Java byte-exact oracle should therefore use the
fixed-size EBCDIC artifact or explicitly pad the ASCII xref fixture; it must not silently
treat the 36-character text line as already byte-equivalent to the 50-byte VSAM record.

## Assumptions, gaps, and migration risks

- **Encoding is unresolved.** EBCDIC sample data and binary-transfer guidance exist, but
  the concrete CCSID is not declared in the reviewed sources. ASCII fixtures are not an
  encoding oracle for production VSAM bytes.
- **Numeric semantics are bounded.** `PIC 9` proves numeric DISPLAY declarations. It does
  not, by itself, prove the desired Java response to spaces, non-digits, alternate digit
  encodings, or malformed bytes.
- **Date/status domains are incomplete.** The record copybook gives lengths only.
  `COCRDUPC` supplies partial UI behavior, not a complete cross-system invariant.
- **Filler is part of the byte contract.** Dropping or regenerating filler can break exact
  round trips even though business fields are unchanged.
- **No legacy execution oracle was run.** Mainframe compiler, VSAM, CICS, scheduler and
  `CEE3ABD` runtime are unavailable in this workspace. Claims stop at source-linked
  contract reconstruction.
- **No GUI is produced by this documentation stage.** Screenshot evidence is not
  applicable.

## Reproducibility log

Executed read-only commands included:

```text
git rev-parse HEAD
rg --files
rg -n -i 'CBACT02C|CVACT02Y|CBACT03C|CVACT03Y|CARDFILE|XREFFILE|CARDXREF|CARDDATA' app scripts samples README.md
nl -ba app/cpy/CVACT02Y.cpy
nl -ba app/cpy/CVACT03Y.cpy
nl -ba app/cbl/CBACT02C.cbl
nl -ba app/cbl/CBACT03C.cbl
nl -ba app/jcl/CARDFILE.jcl
nl -ba app/jcl/XREFFILE.jcl
nl -ba app/jcl/READCARD.jcl
nl -ba app/jcl/READXREF.jcl
awk '{print length($0)}' app/data/ASCII/carddata.txt | sort -nu
awk '{print length($0)}' app/data/ASCII/cardxref.txt | sort -nu
wc -c app/data/EBCDIC/AWS.M2.CARDDEMO.CARDDATA.PS app/data/EBCDIC/AWS.M2.CARDDEMO.CARDXREF.PS
```

The attempted `file` utility check was unavailable (`file: not found`); no encoding claim
was inferred from that failed check.
