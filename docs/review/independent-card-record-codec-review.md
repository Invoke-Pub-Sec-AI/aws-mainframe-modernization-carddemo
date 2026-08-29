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
