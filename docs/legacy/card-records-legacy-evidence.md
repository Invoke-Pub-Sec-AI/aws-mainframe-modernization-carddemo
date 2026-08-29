# Card record legacy evidence

**Evidence scope.** This document was semantically reviewed against controlled
source revision `59cc6c2fd7ebd7ef7925cad552a01a4b8b6e4d5e`.  It describes two
fixed-width COBOL layouts and their observed consumers; it does **not** assert
end-to-end behavior equivalence for a Java replacement.

## Census and operational boundary

The repository contains 44 COBOL program files and 62 copybook files under
`app/` (inventory command: `rg --files app -g '*.cbl' -g '*.CBL'` and the
corresponding `cpy`/`CPY` query). `CVACT02Y` is copied by 10 source files and
`CVACT03Y` by 16. The dependency-graph adapter independently reported 106
nodes and 247 edges at the same revision
(`artifacts/native-modernization/dependency-graph/dependency-graph-v1/analysis/DEPENDENCY-GRAPH.md`).

The immediate batch readers are:

| Program | Job binding | Data set / access | Evidence |
|---|---|---|---|
| `CBACT02C` | `READCARD` | sequential reads from indexed `CARDFILE`; FD key is the first 16 bytes | `app/cbl/CBACT02C.cbl:26-45`; `app/jcl/READCARD.jcl:20-28` |
| `CBACT03C` | `READXREF` | sequential reads from indexed `XREFFILE`; FD key is the first 16 bytes | `app/cbl/CBACT03C.cbl:26-45`; `app/jcl/READXREF.jcl:20-28` |

IDCAMS defines `CARDDATA` as a 150-byte KSDS with primary key `(16,0)` and a
nonunique 11-byte account alternate index beginning at offset 16
(`app/jcl/CARDFILE.jcl:50-59,83-90`). It defines `CARDXREF` as a 50-byte KSDS
with primary key `(16,0)` and a nonunique 11-byte account alternate index at
offset 25 (`app/jcl/XREFFILE.jcl:39-48,72-80`). The README also lists the
physical source data as FB 150/50 and directs binary transfer of the EBCDIC
samples (`README.md:126-139`).

## Fixed-width contracts

Offsets below are inclusive: `COBOL` is one-based and `Java` is zero-based.
`PIC 9` is display numeric in these copybooks; the copybooks do not specify a
Java charset or malformed-byte policy.

### `CVACT02Y` / card record — 150 bytes

| COBOL / Java offsets | Field | COBOL declaration | Observed meaning / provenance |
|---|---|---|---|
| 1–16 / 0–15 | `CARD-NUM` | `PIC X(16)` | primary card key |
| 17–27 / 16–26 | `CARD-ACCT-ID` | `PIC 9(11)` | account alternate-index key |
| 28–30 / 27–29 | `CARD-CVV-CD` | `PIC 9(03)` | CVV code; no range rule found in reader |
| 31–80 / 30–79 | `CARD-EMBOSSED-NAME` | `PIC X(50)` | display/update field |
| 81–90 / 80–89 | `CARD-EXPIRAION-DATE` | `PIC X(10)` | canonical misspelling retained; online code slices it as `YYYY-MM-DD` |
| 91 / 90 | `CARD-ACTIVE-STATUS` | `PIC X(01)` | online update accepts Y/N |
| 92–150 / 91–149 | `FILLER` | `PIC X(59)` | physical reserved bytes; preserve for a byte-exact codec |

Source declaration: `app/cpy/CVACT02Y.cpy:2-11`. An ASCII sample line has 150
visible characters, while the physical EBCDIC fixture is the authoritative
binary-transfer candidate; neither establishes a conversion code page.

### `CVACT03Y` / card cross-reference record — 50 bytes

| COBOL / Java offsets | Field | COBOL declaration | Observed meaning / provenance |
|---|---|---|---|
| 1–16 / 0–15 | `XREF-CARD-NUM` | `PIC X(16)` | primary cross-reference key |
| 17–25 / 16–24 | `XREF-CUST-ID` | `PIC 9(09)` | customer identifier |
| 26–36 / 25–35 | `XREF-ACCT-ID` | `PIC 9(11)` | account alternate-index key |
| 37–50 / 36–49 | `FILLER` | `PIC X(14)` | physical reserved bytes; preserve for a byte-exact codec |

Source declaration: `app/cpy/CVACT03Y.cpy:2-8`. Text fixture
`app/data/ASCII/cardxref.txt` has 36 visible characters per line because the
trailing filler spaces are absent from its line representation; it is not
evidence that the VSAM record is 36 bytes.

## Observed behavior, field use, and validation boundary

`CBACT02C` opens input, reads into `CARD-RECORD`, displays each successful
record once, and closes the file (`app/cbl/CBACT02C.cbl:70-87,92-152`). Status
`00` is success; `10` is EOF; another read/open/close status is displayed and
then causes `CEE3ABD` with code 999 (`app/cbl/CBACT02C.cbl:94-115,154-174`).
It contains no field-content validation.

`CBACT03C` has the same status/abend pattern for `CARD-XREF-RECORD`
(`app/cbl/CBACT03C.cbl:70-174`). A successful xref is displayed in its read
routine and again by the main loop, so the source evidence indicates a
two-display output quirk per success; a new codec should not silently claim to
preserve that CLI behavior.

`CBIMPORT` maps exported type `X` to the three named xref fields and type `D`
to the six named card fields, after `INITIALIZE`, then writes the record
(`app/cbl/CBIMPORT.cbl:270-285,351-369,402-422`). Thus it supports named-field
provenance but is not an oracle for original filler bytes. `CBEXPORT` reads the
same layouts and maps their named fields to export records
(`app/cbl/CBEXPORT.cbl:495-551`). Online `COCRDUPC` formats expiry as
`YYYY-MM-DD`, rewrites a constructed card record, and detects concurrent
changes by comparing CVV, uppercased name, date slices, and status
(`app/cbl/COCRDUPC.cbl:1461-1518`).

The online update path separately rejects blank/non-Y/N status and validates
month numeric/range logic; this is UI update behavior, not ingestion validation
for the two batch readers (`app/cbl/COCRDUPC.cbl:845-945`).

## Modernization constraints, unknowns, and residual risks

- A Java fixed-width slice can support structural length checks, preservation
  of all raw slices (including filler), and byte-exact parse/serialize tests.
  Any decoding must declare a charset assumption; source did not prove whether
  IBM1047, CP037, or another EBCDIC mapping is used.
- Do not infer a card-number algorithm, CVV range, account/customer referential
  integrity, blank/zero policy, date calendar validation, duplicate policy, or
  malformed-byte handling. The readers establish none of these.
- Preserve the source spelling `EXPIRAION` in provenance/mapping documentation;
  a corrected Java name is a translation decision and must retain its mapping.
- Filler preservation is required for byte-exact behavior, but `CBIMPORT` can
  create initialized filler. No evidence establishes all historical filler
  values or whether downstream consumers inspect them.
- No new GUI is produced by this record-codec slice. Legacy CICS/BMS screens
  exist, but screenshots for a new GUI are **not applicable**.

## Evidence method and review

Commands reviewed: `git rev-parse HEAD`; `rg --files app`; targeted `rg -n`
for the four symbols; `nl -ba` source inspections; fixture-length checks; and
the revision-bound dependency graph. Two bounded independent source probes
(copybook census and program-flow trace) were personally reviewed and their
claims above were rechecked against the cited source. No runtime code, build
configuration, workflow, or commit was changed by this documentation stage.
