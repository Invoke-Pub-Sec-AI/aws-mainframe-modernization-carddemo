# Card and card cross-reference legacy estate

## Scope and evidence boundary

This document describes the source-controlled behavior at Git revision
`59cc6c2fd7ebd7ef7925cad552a01a4b8b6e4d5e`. It is deliberately bounded to
the 150-byte `CVACT02Y` card record and the 50-byte `CVACT03Y` card
cross-reference record, especially the sequential reader programs `CBACT02C`
and `CBACT03C`. Claims below are `semantically_reviewed` unless explicitly
marked otherwise.

No z/OS, VSAM, CICS, or COBOL runtime was available in this stage. The
repository includes EBCDIC and ASCII seed data, but there is no captured
legacy execution oracle for these programs. Therefore this is a source-level
contract and behavior map, not proof of runtime or end-to-end equivalence.

## Fixed-width contracts

Offsets are shown both as one-based inclusive positions (customary in record
documentation) and zero-based half-open byte ranges (convenient for Java
`substring`/byte slicing). All fields are COBOL display fields; `PIC 9` means
display digits in the record encoding, not packed decimal or binary.

### `CVACT02Y` — `CARD-RECORD` (150 bytes)

| Field | COBOL declaration | One-based positions | Zero-based range | Length | Source-level constraint |
| --- | --- | ---: | ---: | ---: | --- |
| `CARD-NUM` | `PIC X(16)` | 1–16 | `[0,16)` | 16 | 16 display characters; primary VSAM key |
| `CARD-ACCT-ID` | `PIC 9(11)` | 17–27 | `[16,27)` | 11 | 11 display digits; non-unique alternate key |
| `CARD-CVV-CD` | `PIC 9(03)` | 28–30 | `[27,30)` | 3 | 3 display digits |
| `CARD-EMBOSSED-NAME` | `PIC X(50)` | 31–80 | `[30,80)` | 50 | display characters, space padded by COBOL convention |
| `CARD-EXPIRAION-DATE` | `PIC X(10)` | 81–90 | `[80,90)` | 10 | character field; name is misspelled in the authoritative copybook |
| `CARD-ACTIVE-STATUS` | `PIC X(01)` | 91 | `[90,91)` | 1 | one display character; copybook declares no value set |
| `FILLER` | `PIC X(59)` | 92–150 | `[91,150)` | 59 | opaque bytes/characters that must be retained for byte round trips |

Evidence: `app/cpy/CVACT02Y.cpy:2-11`. The reader FD independently describes
the same 150 bytes as a 16-byte key plus 134 bytes of data
(`app/cbl/CBACT02C.cbl:29-40`). The VSAM definition fixes key length/offset at
`KEYS(16 0)`, record length at 150, and the account alternate index at
`KEYS(11 16)` (`app/jcl/CARDFILE.jcl:50-62,83-92`).

### `CVACT03Y` — `CARD-XREF-RECORD` (50 bytes)

| Field | COBOL declaration | One-based positions | Zero-based range | Length | Source-level constraint |
| --- | --- | ---: | ---: | ---: | --- |
| `XREF-CARD-NUM` | `PIC X(16)` | 1–16 | `[0,16)` | 16 | 16 display characters; primary VSAM key |
| `XREF-CUST-ID` | `PIC 9(09)` | 17–25 | `[16,25)` | 9 | 9 display digits |
| `XREF-ACCT-ID` | `PIC 9(11)` | 26–36 | `[25,36)` | 11 | 11 display digits; non-unique alternate key |
| `FILLER` | `PIC X(14)` | 37–50 | `[36,50)` | 14 | opaque bytes/characters that must be retained for byte round trips |

Evidence: `app/cpy/CVACT03Y.cpy:2-8`. The reader FD independently describes
the same 50 bytes as a 16-byte key plus 34 bytes of data
(`app/cbl/CBACT03C.cbl:29-40`). The VSAM definition fixes `KEYS(16 0)`, a
50-byte record, and the account alternate index at `KEYS(11,25)`
(`app/jcl/XREFFILE.jcl:39-51,72-82`).

## Reader behavior

Both programs are batch COBOL readers over indexed VSAM files using sequential
access. They open the file, read into the corresponding copybook record until
file status `10`, close it, and return with `GOBACK`. Status `00` maps to
application result 0, EOF maps to 16, and other open/read/close statuses map to
12, cause a formatted status display, and call Language Environment routine
`CEE3ABD` with abend code 999 and timing zero. See
`app/cbl/CBACT02C.cbl:69-87,92-174` and
`app/cbl/CBACT03C.cbl:69-150` (the latter continues with the same error helpers).

`CBACT02C` displays each successfully read record once, in its main loop
(`app/cbl/CBACT02C.cbl:74-80`); the display inside its read routine is
commented out (`app/cbl/CBACT02C.cbl:92-97`). `CBACT03C` displays each
successful record inside the read routine and again in the main loop, so the
checked-in source would emit every successful cross-reference record twice
(`app/cbl/CBACT03C.cbl:74-79,92-97`). This duplicate-display behavior is a
source-observed fact, not a recommendation for a modern record codec.

Neither reader performs field-level validation. It relies on VSAM record size,
key organization, and COBOL data declarations. A modern validator that rejects
non-digits in `PIC 9` fields or a record of the wrong byte length is a faithful
enforcement of the declared record contract, but is stricter behavior than
these read-and-display programs demonstrably implement. Date syntax, calendar
validity, card-number checksums, allowed status codes, cross-file referential
integrity, and uniqueness beyond configured VSAM keys remain unproven.

The online card updater provides context-specific business-edit evidence. It
requires a supplied, numeric card number; a supplied alphabetic/space embossed
name; status `Y` or `N`; expiry month 1–12; and expiry year in its declared valid
range (`app/cbl/COCRDUPC.cbl:762-943`). It reads and rewrites the same
`CARD-RECORD`, constructing an apparent `YYYY-MM-DD` value and applying an
optimistic comparison before update (`app/cbl/COCRDUPC.cbl:1343-1518`). These
rules belong to that online update path, not to `CVACT02Y` itself: the import
path can populate the record without those edits, and the updater does not
validate expiry day in the inspected edit sequence. They must not be promoted
to universal legacy constraints without a target-policy decision.

## Jobs and data flow

`READCARD.jcl` runs `CBACT02C` from `AWS.M2.CARDDEMO.LOADLIB` and binds DD
`CARDFILE` to `AWS.M2.CARDDEMO.CARDDATA.VSAM.KSDS`
(`app/jcl/READCARD.jcl:19-28`). `READXREF.jcl` analogously runs `CBACT03C` and
binds `XREFFILE` to `AWS.M2.CARDDEMO.CARDXREF.VSAM.KSDS`
(`app/jcl/READXREF.jcl:19-28`).

The file-creation jobs define the clusters and populate them with IDCAMS
`REPRO` from `AWS.M2.CARDDEMO.CARDDATA.PS` and
`AWS.M2.CARDDEMO.CARDXREF.PS` respectively
(`app/jcl/CARDFILE.jcl:45-75`; `app/jcl/XREFFILE.jcl:35-64`). Both also create
non-unique account-ID alternate indexes. Thus the bounded flow is:

```text
fixed-record PS seed -> IDCAMS REPRO -> keyed VSAM KSDS -> sequential COBOL read -> DISPLAY/SYSOUT
```

Repository fixtures corroborate, but do not replace, the declarations. The
EBCDIC card seed is 7,500 bytes (50 × 150) and the EBCDIC xref seed is 2,500
bytes (50 × 50). The ASCII card fixture has 50 newline-delimited 150-character
records. The ASCII xref fixture has 50 newline-delimited 36-character records:
it omits the declared 14-character filler and therefore is not itself a
byte-exact 50-byte-record oracle. These measurements were obtained with
`wc -c` and `awk length` over `app/data/{ASCII,EBCDIC}` without treating fixture
content as documentation output.

## Dependency surface

The revision-bound dependency artifact confirms the direct COPY edges
`CBACT02C -> CVACT02Y` and `CBACT03C -> CVACT03Y`. It also identifies broader
consumers: card records are copied by authorization, transaction-list, export,
import, transaction, view/list/update programs; xref records are copied by
authorization, transaction, billing, statement, export/import, account,
card-view/list/update, and transaction programs. See the digest-backed baseline
artifact `analysis/DEPENDENCY-GRAPH.md`, especially lines 120-292, under
execution `baseline-59cc6c2-v1`.

This broader surface means the two codecs are shared data contracts, not merely
private structures of the reader programs. Examples checked directly include:

- `CBEXPORT` copies both layouts and maps their fields to export records
  (`app/cbl/CBEXPORT.cbl:81-87,415-417,535-540`).
- `CBIMPORT` maps imported fields back into both records
  (`app/cbl/CBIMPORT.cbl:358-359,409-412`).
- the authorization path uses the xref card number as a CICS RID/key, then uses
  account and customer IDs for further lookups
  (`app/app-authorization-ims-db2-mq/cbl/COPAUA0C.cbl:475-528,571-619`).

The dependency graph is static COPY-edge evidence. It does not prove that every
listed program builds, deploys, or executes in the controlled environment.

## Baseline and quality evidence

The runner-owned assessment `baseline-59cc6c2-v1` is bound by its
`TOOL-RESULT.json` to source revision
`59cc6c2fd7ebd7ef7925cad552a01a4b8b6e4d5e`. Its artifact digests include:

| Artifact | SHA-256 |
| --- | --- |
| `analysis/DEPENDENCY-GRAPH.json` | `bbbc1678e06a852d6aea060c62c7c5739a9619fa0065494ac4cc80757007de5e` |
| `analysis/DEPENDENCY-GRAPH.md` | `776f105abca4534c01cfe8b9619ef64a766a74deba245a52be705aec1f0fc3c3` |
| `analysis/CODE-QUALITY-REPORT.md` | `fd0c90f78e4bd733b18148b7f176fe995028f81765c2a35916f55dd66690126b` |
| `analysis/REPOSITORY-SCAN.md` | `d3bfa75d9eaed44cf92652cf006717d8fd4ead122764d2a88024005de8e4bba5` |

The advisory baseline reports two legacy findings: unsupported-language scope
for its Python/JavaScript-oriented static profile and a medium maintainability
finding for 13 oversized COBOL files. Gitleaks completed with zero findings.
This is not a clean bill of quality or security for COBOL; the report explicitly
has no modern-output scope at this revision. Neither bounded reader is named as
the oversized-file example.

## Modernization implications, assumptions, and gaps

- Preserve exact declared widths and all filler bytes when parsing and
  serializing. Trimming strings would break byte-exact round trips.
- Keep the copybook spelling `EXPIRAION` in provenance even if the Java API uses
  the correctly spelled `expiration`.
- Treat record encoding as an explicit boundary. Source fixtures demonstrate
  both EBCDIC flat bytes and ASCII text, but this stage does not establish the
  production CCSID. A Java codec must not equate character count with byte count
  under an arbitrary multibyte charset.
- The `PIC 9` declarations establish digit-shaped display storage. They do not
  establish whether leading zeros may be discarded in a domain object; fixed
  width serialization must preserve or restore all 9/11 digits.
- `CARD-EXPIRAION-DATE` is ten characters. Consumer code slices positions as
  year, month, and day (`app/cbl/COCRDUPC.cbl:1361-1365`), but the reader and
  copybook do not validate separators or dates. Calendar validation therefore
  requires an explicit target decision and tests, not an equivalence claim.
- The authoritative allowed values and semantics for
  `CARD-ACTIVE-STATUS` are unresolved at the copybook level. The online update
  path accepts `Y`/`N`, but that does not prove every producer follows it.
- `CBACT02C` displays the full record, including CVV. That is source evidence of
  potential sensitive-data exposure in spool output, not behavior the modern
  slice should reproduce without an explicit security decision.
- The repository fixtures are useful deterministic test inputs, but without a
  captured host run they cannot prove `DISPLAY` encoding, file-status behavior,
  VSAM ordering, alternate-index semantics, or `CEE3ABD` equivalence.
- The scoped Java record slice has no GUI; screenshots are not applicable to
  this legacy documentation stage.

## Provenance and verification authority

Manager review used direct source excerpts, targeted `rg` discovery, fixture
length measurements, Git revision checks, and runner-owned baseline artifacts.
Two native workers independently probed the card and xref source areas; their
findings were reviewed against the cited files before inclusion. The manager is
the verification authority for this provisional documentation. Tool completion
and this handoff are not human acceptance.

Project Memory context used:
`project-memory://context-packs/03e9d131e205f00bc3bfa7da46557dde08fd7fb6dff63fe9b7effe73a8bb2620`
(digest `03e9d131e205f00bc3bfa7da46557dde08fd7fb6dff63fe9b7effe73a8bb2620`).
