# Independent modernization review at `d564378`

## Verdict

**Repair required.** The integrated Java 21 slice compiles, passes all 35 tests and
configured PMD/SpotBugs gates, and round-trips both complete repository fixtures
byte-for-byte. It does not yet satisfy the fixed-width editing contract because
edited filler values are not width checked. The review therefore does not issue
a pass and does not claim host, VSAM, or human acceptance.

Review target: `d5643780978278e3cccae25963f966825d93ee86`, descended from controlled
source `59cc6c2fd7ebd7ef7925cad552a01a4b8b6e4d5e`. Verification authority is the
independent review manager's direct source inspection and command execution,
supported by two bounded independent worker reviews.

## Material finding

### R1 — edited filler widths are not enforced

`CardRecord.withFiller` and `CardXrefRecord.withFiller` accept arbitrary byte
lengths, while `CardRecordCodec.serialize` and `CardXrefRecordCodec.serialize`
copy those arrays without enforcing the copybook widths of 59 and 14 bytes.
The relevant locations are:

- `modern/card-records/src/main/java/io/carddemo/records/card/CardRecord.java:44-46`
- `modern/card-records/src/main/java/io/carddemo/records/card/CardRecordCodec.java:31-38`
- `modern/card-records/src/main/java/io/carddemo/records/xref/CardXrefRecord.java:20-21`
- `modern/card-records/src/main/java/io/carddemo/records/xref/CardXrefRecordCodec.java:12-13`

The manager reproduced both outcomes against repository fixtures in JShell. A
one-byte card filler returned a 150-byte record whose later filler bytes were
zero, and a one-byte xref filler did the same in the 50-byte record. Fillers of
60 and 15 bytes respectively escaped as `ArrayIndexOutOfBoundsException`. This
silently changes fixed-width data for a short edit and fails outside the codec's
declared error model for a long edit.

Required repair: enforce exactly 59 and 14 filler bytes with a stable
`CodecException`, add short/long negative tests for both record types, and rerun
the full fixture/executable/scanner suite. Product code was not changed during
this review.

## Advisory findings and delivery risk

- `validate()` checks numeric content but not edited field byte width; serialization
  rejects wrong width later. Clarify that boundary or make validation consistent.
- `.github/workflows/modernization-ci.yml:3-7` filters pull requests to module and
  workflow paths. Because `d564378` is a documentation-only commit after runtime
  head `f612282`, a prior hosted result is not sufficient evidence of a terminal
  successful check associated with exact PR head `d564378`. Delivery must ensure
  a successful exact-head check, potentially by repairing the trigger scope.
- GitHub actions use mutable major tags rather than immutable commit SHAs. This is
  supply-chain hardening advice; permissions are least privilege (`contents: read`).
- Dependency vulnerability scanners remain unavailable as documented. Semgrep and
  Gitleaks are advisory, not exhaustive security assurance.

## Independently executed evidence

On Eclipse Temurin Java 21.0.12 and Maven 3.8.7:

```text
mvn --batch-mode --no-transfer-progress clean verify
BUILD SUCCESS
Tests run: 35, Failures: 0, Errors: 0, Skipped: 0
PMD 7.7.0: passed
SpotBugs 4.8.6.6: 0 bugs, 0 errors
```

The packaged JAR was invoked for all 50 IBM1047 card records (7,500 bytes) and
all 50 IBM1047 xref records (2,500 bytes). Both commands succeeded and `cmp`
returned zero. Input/output SHA-256 pairs were:

- card: `b5d968b6865bd48fb45928ef6cacce9b6aacdaec7b51cfcc9819b9fafcaed3e5`
- xref: `b07ab2e5fa2500501c1dcaffe478ee74c4562a290174020a093dfa6f0e6325d3`

Additional exact-head review commands:

```text
semgrep scan --config p/java --error --metrics=off modern/card-records/src
60 rules, 11 tracked Java targets, 0 findings; 4 ignored test files disclosed

gitleaks detect --source . --no-banner --redact --exit-code 1
13 commits, approximately 3.72 MB, no leaks
```

No production source references the golden fixture files; fixture paths occur
only in tests. Real-file tests cover the successful executable seam, while the
injected filesystem seam covers failure behavior. No skipped tests, runtime
golden-data dependency, mock-only compatibility claim, or sensitive diagnostic
leak was found. The test sentinel PAN/CVV values are confined to tests.

## Evidence tier and residual boundary

The strongest evidence is executed byte-exact compatibility with the two
repository fixture files, plus compile/test and configured static-analysis
evidence. COBOL runtime equivalence, production CCSID, VSAM semantics/order,
legacy file-status/abend behavior, and production deployment are not proven.
There is no GUI, so screenshots are not applicable. Human acceptance remains
pending.
