# Legacy card record contracts

## Card record (`CVACT02Y`, 150 bytes)

The copybook declares the total length and fields at `app/cpy/CVACT02Y.cpy:2-11`; JCL independently fixes the VSAM record size at 150 bytes (`app/jcl/CARDFILE.jcl:50-55`). Offsets below are zero-based and derived by summing display-field widths. No binary/packed fields occur in this copybook.

| Offset | Length | COBOL field | Picture | Evidence / semantic limit |
|---:|---:|---|---|---|
| 0 | 16 | `CARD-NUM` | `X(16)` | Primary KSDS key at offset 0; the copybook alone does not prove digit-only validation. |
| 16 | 11 | `CARD-ACCT-ID` | `9(11)` | Display numeric; also the alternate-index key (`app/jcl/CARDFILE.jcl:78-88`). |
| 27 | 3 | `CARD-CVV-CD` | `9(03)` | Display numeric. Repository publication of sample values means downstream docs/tests must avoid exposing live secrets; no live status is evidenced. |
| 30 | 50 | `CARD-EMBOSSED-NAME` | `X(50)` | Alphanumeric fixed-width field. |
| 80 | 10 | `CARD-EXPIRAION-DATE` | `X(10)` | The misspelling `EXPIRAION` is preserved as provenance. No date format or calendar validation is declared here. |
| 90 | 1 | `CARD-ACTIVE-STATUS` | `X(01)` | No allowed-value set appears in this copybook. |
| 91 | 59 | `FILLER` | `X(59)` | Opaque bytes; byte-exact round trips must retain them. |

`CBACT02C` copies this layout and reads `CARDFILE` sequentially into it (`app/cbl/CBACT02C.cbl:37-45,92-115`). Its directly evidenced behavior is read/display/error handling, not business validation.

## Card cross-reference (`CVACT03Y`, 50 bytes)

The copybook declares the total length and fields at `app/cpy/CVACT03Y.cpy:2-8`; JCL independently fixes the KSDS record size at 50 (`app/jcl/XREFFILE.jcl:39-44`).

| Offset | Length | COBOL field | Picture | Evidence / semantic limit |
|---:|---:|---|---|---|
| 0 | 16 | `XREF-CARD-NUM` | `X(16)` | Primary KSDS key (`app/cbl/CBACT03C.cbl:29-40`). No digit-only rule is declared by `PIC X`. |
| 16 | 9 | `XREF-CUST-ID` | `9(09)` | Display numeric. |
| 25 | 11 | `XREF-ACCT-ID` | `9(11)` | Display numeric; the alternate index uses 11 bytes at offset 25 (`app/jcl/XREFFILE.jcl:67-80`). |
| 36 | 14 | `FILLER` | `X(14)` | Opaque bytes; preserve when present. |

`CBACT03C` copies this layout and reads `XREFFILE` sequentially (`app/cbl/CBACT03C.cbl:37-45,92-115`). The checked-in ASCII `cardxref.txt` rows are 36 characters, omitting the declared 14-byte filler, while the production JCL contract remains 50 bytes. Those rows cannot prove byte-exact 50-byte behavior without an explicit padding policy.

## Validation and oracle boundary

COBOL `PIC 9` establishes display-numeric representation but these reader programs contain no field-level validation procedure. A Java parser may defensibly reject wrong total length and non-digit bytes in the `PIC 9` regions, but that is a target validation choice whose provenance is the picture clause—not observed `CBACT02C`/`CBACT03C` rejection behavior. `PIC X` and filler should remain lossless fixed-width data unless architecture explicitly narrows them.

No executable mainframe oracle, captured job output, or supported local VSAM/CICS harness was found. Behavior comparison is therefore limited to structural evidence and repository fixtures. EBCDIC production datasets and ASCII fixtures establish two encoding contexts; byte-exact serialization must operate on an explicitly selected single-byte encoding and must not silently transcode.

The checked-in EBCDIC datasets have structurally exact sizes: `CARDDATA.PS` is 7,500 bytes (50 records × 150) and `CARDXREF.PS` is 2,500 bytes (50 × 50). A local IBM-1047 decode yielded fields consistent with the copybooks and space filler, but the repository labels them only as EBCDIC (`README.md:126-144`) and does not declare a code page. IBM-1047 is therefore an informed fixture interpretation, not a proven production encoding contract.
