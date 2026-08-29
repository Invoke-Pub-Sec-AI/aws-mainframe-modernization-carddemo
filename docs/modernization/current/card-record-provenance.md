# Card-record field and behavior provenance

## Scope and evidence boundary

This document traces the bounded Java 21 card-record slice to the controlled
CardDemo source revision `59cc6c2fd7ebd7ef7925cad552a01a4b8b6e4d5e`.
The working copies of both copybooks have the same SHA-256 digests as the files
at that revision (`CVACT02Y.cpy`:
`9f1c62ef31b9d541712f1ed28f79e011ea7338611f5e0f30f2e1cbf624181223`;
`CVACT03Y.cpy`:
`ffc6079e09b28739e154bf6c1e1c36d408209faa91f6cf7008078dc596a1c370`).

Offsets below are zero-based, half-open byte ranges calculated cumulatively
from the copybook `PIC` widths. They establish fixed-width layout provenance,
not host-runtime equivalence. The source and architecture do not establish the
production CCSID, VSAM byte transport, host collation, malformed-data behavior,
or business validity beyond declared display-numeric fields. No host execution
oracle was available, so byte-exact Java round trips demonstrate fixture/codec
preservation only. Human acceptance remains pending.

## `CVACT02Y` card record (150 bytes)

| Byte range | Width | COBOL field | Declaration | Java contract |
|---|---:|---|---|---|
| `[0,16)` | 16 | `CARD-NUM` | `PIC X(16)` | Preserve exactly; do not infer numeric or Luhn semantics. |
| `[16,27)` | 11 | `CARD-ACCT-ID` | `PIC 9(11)` | Preserve leading zeroes; validation checks display digits without numeric conversion. |
| `[27,30)` | 3 | `CARD-CVV-CD` | `PIC 9(03)` | Preserve and validate display digits; never expose in diagnostics. |
| `[30,80)` | 50 | `CARD-EMBOSSED-NAME` | `PIC X(50)` | Preserve padding and bytes; do not trim or normalize. |
| `[80,90)` | 10 | `CARD-EXPIRAION-DATE` | `PIC X(10)` | Preserve as declared text; spelling follows source and no date rule is inferred. |
| `[90,91)` | 1 | `CARD-ACTIVE-STATUS` | `PIC X(01)` | Preserve as declared text; no value set is proved by this copybook. |
| `[91,150)` | 59 | `FILLER` | `PIC X(59)` | Retain so unchanged records can serialize byte-for-byte. |

Primary evidence: `app/cpy/CVACT02Y.cpy:2-11`. Independent size evidence:
`app/cbl/CBACT02C.cbl:38-40` divides the FD into a 16-byte key and 134 bytes of
data. The program declares indexed organization, sequential access, and that
key at lines 30-33; `READ CARDFILE-FILE INTO CARD-RECORD` at line 93 links the
FD to the copybook layout.

## `CVACT03Y` card cross-reference record (50 bytes)

| Byte range | Width | COBOL field | Declaration | Java contract |
|---|---:|---|---|---|
| `[0,16)` | 16 | `XREF-CARD-NUM` | `PIC X(16)` | Preserve exactly; it corresponds by name to the card key, but referential integrity is not proved here. |
| `[16,25)` | 9 | `XREF-CUST-ID` | `PIC 9(09)` | Preserve leading zeroes; validation checks display digits without numeric conversion. |
| `[25,36)` | 11 | `XREF-ACCT-ID` | `PIC 9(11)` | Preserve leading zeroes; validation checks display digits without numeric conversion. |
| `[36,50)` | 14 | `FILLER` | `PIC X(14)` | Retain so unchanged records can serialize byte-for-byte. |

Primary evidence: `app/cpy/CVACT03Y.cpy:2-8`. Independent size evidence:
`app/cbl/CBACT03C.cbl:38-40` divides the FD into a 16-byte key and 34 bytes of
data. The program declares indexed organization, sequential access, and that
key at lines 30-33; `READ XREFFILE-FILE INTO CARD-XREF-RECORD` at line 93 links
the FD to the copybook layout.

## Preserved and deliberately changed behavior

The source proves sequential reads, status `00` success, status `10` EOF, and
an error/abend path for other statuses (`CBACT02C.cbl:68-115` and
`CBACT03C.cbl:68-116`). The Java slice preserves record order and fixed widths
through an exported-file seam. It does not emulate VSAM keyed access, COBOL
file-status values, or `CEE3ABD`; those operational behaviors require a host
adapter or mapping outside this codec slice.

The legacy programs display entire records (`CBACT02C.cbl:78` and
`CBACT03C.cbl:78,96`). The Java architecture deliberately does not reproduce
that behavior because card data includes PAN, CVV, and embossed name. Its
diagnostics may identify record ordinal, type, field, byte range, and error
category, but not record payloads. This is a documented security change, not a
claim of display-output equivalence.

The implementation contract is explicit single-byte charset decoding and
encoding with failures reported rather than replacement. Because neither
copybook names a CCSID, ASCII and IBM1047 support are selectable transport
choices and must not be described as the production encoding. Parsing,
validation, and serialization remain separate: structurally valid records can
round-trip unchanged even when a `PIC 9` field yields a validation finding.

## Delivery and residual evidence

The pull-request workflow at `.github/workflows/modernization-ci.yml` runs on
Java 21 and executes `mvn --batch-mode --no-transfer-progress verify` in
`modern/card-records`. PMD and SpotBugs evidence depends on those plugins being
bound to Maven's `verify` lifecycle in that module; the workflow does not claim
success until the repository host reports the exact-head check terminal and
successful. Semgrep, Gitleaks, repository-host review, and branch-protection
observations are separate evidence and are not implied by Maven verification.

No GUI is produced by this bounded command-line codec slice, so screenshots are
not applicable.
