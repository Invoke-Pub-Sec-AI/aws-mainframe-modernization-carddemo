# Card-record codec target architecture

## Scope and evidence

This proposed Java 21 architecture is bounded to lossless fixed-width codec
behavior for `CVACT02Y` cards and `CVACT03Y` card xrefs. It does not replace
VSAM, JCL, CICS, or console output. It was semantically reviewed at source
revision `59cc6c2fd7ebd7ef7925cad552a01a4b8b6e4d5e`.

The legacy readers select indexed `CARDFILE` and `XREFFILE`, read sequentially
into copybook records, and use status `00` for success and `10` for EOF
(`app/cbl/CBACT02C.cbl:26-45,70-115`; `app/cbl/CBACT03C.cbl:26-45,70-115`).
The layouts are authoritative (`app/cpy/CVACT02Y.cpy:2-11`;
`app/cpy/CVACT03Y.cpy:2-8`). Field widths and reader statuses are
`semantically_reviewed`; charset and domain rules are `unverified`.

## Target boundary

One Java 21 Maven module, `card-record-codec`, owns byte parsing,
validation, serialization, and field provenance. Packages are
`com.carddemo.codec` (codecs/layouts/records), `.validation` (immutable errors
and explicit validation profiles), and `.provenance` (source metadata).
No file access, persistence, UI, logging of field values, or VSAM emulation is
in scope. Raw byte slices, including filler, are canonical. A successful
`serialize(parse(input))` must be byte-exact to `input`.

| Record | Java range | Java field | Legacy field |
|---|---:|---|---|
| Card, 150 | `[0,16)` | `cardNumber` | `CARD-NUM PIC X(16)` |
| | `[16,27)` | `accountId` | `CARD-ACCT-ID PIC 9(11)` |
| | `[27,30)` | `cvvCode` | `CARD-CVV-CD PIC 9(03)` |
| | `[30,80)` | `embossedName` | `CARD-EMBOSSED-NAME PIC X(50)` |
| | `[80,90)` | `expiryDate` | `CARD-EXPIRAION-DATE PIC X(10)` |
| | `[90,91)` | `activeStatus` | `CARD-ACTIVE-STATUS PIC X` |
| | `[91,150)` | `filler` | `FILLER PIC X(59)` |
| Xref, 50 | `[0,16)` | `cardNumber` | `XREF-CARD-NUM PIC X(16)` |
| | `[16,25)` | `customerId` | `XREF-CUST-ID PIC 9(09)` |
| | `[25,36)` | `accountId` | `XREF-ACCT-ID PIC 9(11)` |
| | `[36,50)` | `filler` | `FILLER PIC X(14)` |

The table derives directly from `app/cpy/CVACT02Y.cpy:4-11` and
`app/cpy/CVACT03Y.cpy:4-8`. `expiryDate` is a translation decision; provenance
retains the source spelling `CARD-EXPIRAION-DATE`.

## Contracts and validation policy

`parse(byte[])` accepts only non-null arrays of exactly 150 or 50 bytes,
defensively copies them, and never trims, pads, or implicitly decodes them.
`validate(record)` is separate. Exact length is mandatory. An opt-in ASCII
profile may check that `PIC 9` slices are digits; that is target policy, not
legacy equivalence. No initial rule is imposed for card algorithm, CVV range,
blank/zero conventions, relationships, duplicates, expiry calendar validity,
status, or filler. The batch readers contain no field-content validation
(`app/cbl/CBACT02C.cbl:94-115`; `app/cbl/CBACT03C.cbl:94-115`).

The default parser selects no charset. A presentation adapter must receive an
explicit `Charset`, because source does not establish CP037, IBM1047, or ASCII.
Errors include record kind, field, range, rule ID, and provenance ID but never
record values.

## Compatibility boundary, ADRs, and acceptance

`CBACT02C` displays successful records once, whereas `CBACT03C` appears to
display them twice (`app/cbl/CBACT02C.cbl:74-80,96`;
`app/cbl/CBACT03C.cbl:74-80,92-97`). This codec deliberately excludes that
batch behavior. File errors lead to status reporting and `CEE3ABD` code 999;
the library returns deterministic argument/validation failures instead
(`app/cbl/CBACT02C.cbl:154-174`; `app/cbl/CBACT03C.cbl:154-174`).

ADR-001: raw bytes are canonical, with explicit charset required for display.
ADR-002: validation is layered and evidence-labelled. ADR-003: filler is
retained unchanged because the copybooks allocate it; importer initialization
does not prove historical filler contents (`app/cbl/CBIMPORT.cbl:270-285,402-422`).

The parent-level acceptance criterion is Java 21 Maven tests that create
nontrivial 150/50 inputs, parse, validate under a selected profile, serialize,
assert byte equality, and assert complete contiguous provenance mappings. It
does not prove end-to-end legacy behavior. Residual risks are encoding, filler
semantics, `PIC 9` acceptance, VSAM collation/restart, and production security
retention. No GUI is planned; screenshots are not applicable.
