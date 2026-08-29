# Java 21 card-record slice

## Scope and evidence boundary

This bounded implementation is based on immutable source
`59cc6c2fd7ebd7ef7925cad552a01a4b8b6e4d5e` and the reviewed design at
`4d50c0800caea1ab3b39b0fe3b5d529855f808e7`. The implementation commit is
`74f2d66` and the CI commit is `0d35d76`. It does not change any legacy source or data.

The slice implements only the 150-byte `CVACT02Y` card record, the 50-byte
`CVACT03Y` cross-reference record, and the sequential display multiplicity reconstructed
from `CBACT02C` (once) and `CBACT03C` (twice). It does not prove mainframe runtime
equivalence, VSAM behavior, or EBCDIC text semantics.

## Implemented behavior

- Java release 21 Maven executable: `java -jar target/card-records-1.0.0-SNAPSHOT.jar
  <card|xref> <path> --profile ascii [--validate]`.
- Exact-length parsers reject null, short, and long images. Models retain a defensive
  copy of the complete image, including filler, and serialization returns a new exact
  copy.
- Named-field text views use `US_ASCII` without trimming or normalization. The required
  ASCII CLI profile rejects high-bit bytes in named display fields. Filler stays opaque;
  the profile is not a printable-ASCII guarantee and does not interpret filler or assign
  it a character encoding.
- The separate optional digit policy checks only copybook `PIC 9` slices and returns
  structured field/offset/rule violations. Parsing remains lossless when validation is
  not requested.
- The reader streams exact 150/50-byte chunks, rejects a partial tail, reports aggregate
  record/output-image counts without record values, and never modifies input.
- CLI exits are 0 success, 2 usage/selector, 3 malformed/profile/validation failure, and
  4 I/O failure. Diagnostics exclude full record images, PAN, CVV, and names.

The CLI writes raw record images to stdout because that is the bounded legacy display
shape. Those bytes can contain sensitive card data and must be redirected and protected
by operators.

## Field and behavior provenance

Offsets and widths come from `app/cpy/CVACT02Y.cpy:5-11` and
`app/cpy/CVACT03Y.cpy:4-7`; key offsets are corroborated by
`app/jcl/CARDFILE.jcl` and `app/jcl/XREFFILE.jcl`. Single card output is reconstructed
from `app/cbl/CBACT02C.cbl:74-80,92-103`; duplicate xref output comes from
`app/cbl/CBACT03C.cbl:74-80,92-103`, where a successful record is displayed inside the
read routine and again by the outer loop.

Tests derive a 150-byte card image from the first line of
`app/data/ASCII/carddata.txt` (SHA-256
`d8dd6879893c006f735347a6e6cd8f43bd1dd0f8eb0b2e0bfd78d4747d334323`) and explicitly
space-pad the first 36-character `app/data/ASCII/cardxref.txt` line to 50 bytes (SHA-256
`4ff3eb62da5b8a9e231510aec342e22e650ad0c117a3adeae428e0fd43eae48d`). The original
xref text line is not treated as a byte-equivalent VSAM record.

The EBCDIC-labelled repository files are 7,500 and 2,500 bytes with SHA-256
`b5d968b6865bd48fb45928ef6cacce9b6aacdaec7b51cfcc9819b9fafcaed3e5` and
`b07ab2e5fa2500501c1dcaffe478ee74c4562a290174020a093dfa6f0e6325d3` respectively.
Their first exact chunks are used only as opaque round-trip oracles; no CCSID or decoded
field claim is made.

## Residual gaps

Production CCSID, authoritative PAN/date/status rules, a trusted COBOL/VSAM runtime
oracle, and behavior of other shared-copybook consumers remain unavailable. Portable
exit codes intentionally replace `CEE3ABD 999`. No GUI was designed or produced, so
screenshots are not applicable. Human acceptance remains pending.
