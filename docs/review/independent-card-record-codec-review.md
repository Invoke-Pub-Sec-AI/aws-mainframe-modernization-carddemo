# Independent review: Java 21 card-record codec

## Review identity and scope

This is an independent, source-led review of commit
`8538a44baf0ed1c3b8e39f7878db585d5f672701`, whose merge base is the controlled
source `59cc6c2fd7ebd7ef7925cad552a01a4b8b6e4d5e`. It reviews only the added
in-memory Java 21 fixed-width codec slice for `CVACT02Y` and `CVACT03Y`; it
does not approve a replacement for VSAM, JCL, CICS, console output, or the
COBOL programs' abend/status behavior.

Evidence tiers used below: **executed** = command was run on this head;
**source-reviewed** = cited lines were inspected; **advisory** = review
judgement; **unknown** = source does not establish the fact.

## Acceptance assessment

| Criterion | Result | Evidence tier and basis |
|---|---|---|
| Java 21 Maven slice compiles and tests | met | **executed**: `mvn -B verify` on 2026-08-29, Java 21.0.12 / Maven 3.8.7; 7 tests, 0 failures/errors/skips. `pom.xml:10-36` selects release 21. |
| 150-byte `CVACT02Y` layout | met | **source-reviewed**: `CVACT02Y.cpy:5-11` widths total 150; Java ranges in `CardRecordLayout.java:8-16` are contiguous and total 150. |
| 50-byte `CVACT03Y` layout | met | **source-reviewed**: `CVACT03Y.cpy:5-8` widths total 50; Java ranges in `CardCrossReferenceLayout.java:8-13` are contiguous and total 50. |
| Lossless parse/serialize | met for in-memory bytes | **executed**: `CardRecordCodecTest.java:11-20` asserts byte equality for 150/50-byte values including filler, zero, and high-bit values. **Source-reviewed** cloning is at `AbstractFixedWidthRecord.java:18,22`. |
| Validation and provenance | met, limited | **source-reviewed/executed**: optional ASCII-only `PIC 9` policy is explicit at `CardRecordValidator.java:12-45` and provenance points to copybook paths/lines in both layouts. It is target policy, not a COBOL encoding claim. |
| Byte-exact legacy behavioral equivalence | not established | **unknown**: no executable COBOL comparator, VSAM fixture oracle, charset proof, or end-to-end behavior comparison was run. |
| Hosted CI and acceptance | not assessed here | `modernization-ci.yml:3-20` is correctly least-privilege and Java 21/Maven scoped, but this review has no PR-host terminal-check evidence. Human acceptance remains pending. |

## Findings

1. **Medium / unresolved review input — CT_CONSTRUCTOR_THROW.** SpotBugs reports
   `CT_CONSTRUCTOR_THROW` at `AbstractFixedWidthRecord.java:13`. The finding is
   not suppressed. Its exploitability appears low: the base type is
   package-private and sealed (`AbstractFixedWidthRecord.java:7,11`), and the
   only permitted types are final. This does not demonstrate a current
   vulnerability, but it remains a scanner finding pending a committed design
   change or documented suppression/waiver decision.
2. **Low / test gap — public negative contracts are not fully exercised.** The
   tests do not cover null xref parsing, either `serialize(null)`, `fieldBytes`
   extraction/defensive copy/unknown/null names, or validator null arguments.
   Contracts exist at `CardRecordCodec.java:6-11`,
   `CardCrossReferenceCodec.java:6-11`, `AbstractFixedWidthRecord.java:24-30`,
   and `CardRecordValidator.java:21-24`; the existing negative tests are
   `CardRecordCodecTest.java:27-32`. This is not a failing implementation
   observation, but it leaves declared edge behavior unexecuted.
3. **Informational — hosted static analysis is not enforced by Maven CI.**
   `pom.xml` has no PMD or SpotBugs plugin and the PR workflow runs only
   `mvn -B verify` (`.github/workflows/modernization-ci.yml:20`). Separate
   scanner evidence exists, but a hosted green Maven check alone will not
   enforce these analysis outcomes.

## Independent command record (raw outcomes)

```text
$ mvn -B verify
Tests run: 7, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS

$ pmd check -d src/main/java -R rulesets/java/quickstart.xml -f text
exit 0; no findings (only progress/incremental-analysis warnings)

$ spotbugs -textui -effort:max -low target/classes
M B CT: Exception thrown in class com.carddemo.codec.AbstractFixedWidthRecord
at new com.carddemo.codec.AbstractFixedWidthRecord(byte[], int, List) will
leave the constructor. ... At AbstractFixedWidthRecord.java:[line 13]
exit 0

$ semgrep --config auto --no-git-ignore src/main/java
Findings: 0 (0 blocking); Rules run: 165; Targets scanned: 12; exit 0

$ gitleaks detect --source . --no-git --redact --report-format json
no leaks found; exit 0
```

`trivy` and `osv-scanner` were unavailable in this environment and were not
represented as passing checks. Scanner commands are advisory quality/security
evidence, not proof of legacy equivalence or human acceptance.

## Anti-gaming and evidence-integrity review

No hardcoded golden output, hidden test bypass, mock implementation, or
runtime fixture dependency was observed in the 12 production Java files and
one JUnit test class. The codecs retain supplied bytes rather than construct
field data; this supports the narrowly claimed in-memory round-trip property.
The test inputs are generated in the test class, not used by production code.
The reports correctly avoid claiming EBCDIC decoding, COBOL runtime parity,
or GUI behavior.

## Residual risks and disposition

Retain the CT finding and incomplete negative-path tests as review inputs.
Charset/CCSID, `PIC 9` representation and acceptance, filler semantics,
domain/date/status rules, VSAM semantics, display-count asymmetry, production
security controls, hosted check result, reviews/protection, and human
acceptance are unverified or outside this slice. No GUI was produced, so new
GUI screenshots are not applicable. The implementation is suitable for root
PM repair/publication decisions, but this review is not human acceptance.

## Re-review addendum: repair commit `10c6e6f54fdde57e52cef7a9ba5209e6bdbaadab`

The repair was independently inspected and executed at the exact commit above.
It replaces the throwing base-class constructor with factory validation before
the private `RawFixedWidthRecord` constructor (`RawFixedWidthRecord.java:12-25`)
and delegates from the two final public record wrappers
(`CardRecord.java:4-12`, `CardCrossReferenceRecord.java:4-13`). SpotBugs at
`-effort:max -low` produced no output and exit 0. The prior
`CT_CONSTRUCTOR_THROW` finding is therefore **resolved at this revision**, not
merely waived.

The repair also adds direct tests for xref null parsing, both null
serialization contracts, field-slice extraction/copy/invalid-name handling,
and null record/profile validation (`CardRecordCodecTest.java:27-53`).
`mvn -B verify` executed 10 tests with 0 failures/errors/skips. This resolves
the previously reported negative-path coverage gap for those declared public
contracts.

```text
$ mvn -B verify                 -> exit 0; 10 tests, 0 failures/errors/skips
$ pmd check ...quickstart.xml   -> exit 0; no findings
$ spotbugs -textui -effort:max -low target/classes -> exit 0; no findings
$ semgrep --config auto --no-git-ignore src/main/java
  -> exit 0; 0 findings; 165 rules; 12 files
$ gitleaks detect --source . --no-git --redact -> exit 0; no leaks found
```

This changes no legacy-equivalence conclusion. Charset/CCSID, physical legacy
fixtures, filler and `PIC 9` conventions, business/VSAM/runtime behavior,
hosted checks, reviews/protection, and human acceptance remain unverified or
outside scope.
