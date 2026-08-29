# Independent review of the Java 21 card-record slice

## Review identity and verdict

- Immutable source: `59cc6c2fd7ebd7ef7925cad552a01a4b8b6e4d5e`.
- Independently assessed integrated implementation head: `f075794ebf4f1c9cd4997b9c92c463c533f55006`.
- Branch: `codex/run_2ac7fbf4518f456895168530/java21-card-records`.
- Review date/environment: 2026-08-29 UTC; Temurin OpenJDK 21.0.12; Maven 3.8.7.
- Evidence tier: executed compile/test and repository-fixture byte identity plus advisory static analysis.
- Verdict: no blocking implementation finding within the bounded slice; residual gaps below remain open.

This review does not establish mainframe behavior, VSAM semantics, the production EBCDIC code page, operational
cutover readiness, or human acceptance. No GUI was produced, so screenshot evidence is not applicable. Human
acceptance remains pending.

## Independent source and test review

The offsets and widths in `CardRecordCodec` and `CardCrossReferenceRecordCodec` agree with
`app/cpy/CVACT02Y.cpy:4-11` and `app/cpy/CVACT03Y.cpy:4-8`. Both codecs expose field-level source provenance.
Opaque filler is copied without decoding and model constructors/accessors defensively copy it. `CodecSupport`
uses strict encoders/decoders and verifies decode/re-encode byte identity; this prevents a nominally single-byte
charset alias from silently changing record bytes. Numeric fields are checked against the selected charset's
encoded digits.

The 36-byte ASCII xref fixture shape is isolated behind the explicit `xref-ascii` command path and never
broadens the canonical 50-byte codec. The CLI rejects normalized same paths and existing filesystem aliases,
uses `CREATE_NEW`, and emits only category/index diagnostics. Tests contain no mocks, disabled cases, runtime
golden-data return path, or production dependency on repository fixtures. The integration tests directly read
50 ASCII records and the two 50-record EBCDIC fixture files.

## Independently executed checks

Commands were run from the repository root against `f075794ebf4f1c9cd4997b9c92c463c533f55006`:

```text
mvn -B clean verify
semgrep scan --config p/java --config p/security-audit --error --metrics=off src/main/java src/test/java
gitleaks git --no-banner --redact --log-opts='59cc6c2fd7ebd7ef7925cad552a01a4b8b6e4d5e..HEAD'
java -jar target/card-record-modernization-1.0.0-SNAPSHOT.jar round-trip --type card --charset IBM1047 --input app/data/EBCDIC/AWS.M2.CARDDEMO.CARDDATA.PS --output TEMP/card.out
cmp -s app/data/EBCDIC/AWS.M2.CARDDEMO.CARDDATA.PS TEMP/card.out
java -jar target/card-record-modernization-1.0.0-SNAPSHOT.jar round-trip --type xref --charset IBM1047 --input app/data/EBCDIC/AWS.M2.CARDDEMO.CARDXREF.PS --output TEMP/xref.out
cmp -s app/data/EBCDIC/AWS.M2.CARDDEMO.CARDXREF.PS TEMP/xref.out
java -jar target/card-record-modernization-1.0.0-SNAPSHOT.jar round-trip --type xref-ascii --charset US-ASCII --input app/data/ASCII/cardxref.txt --output TEMP/xref-ascii.out
```

`mvn -B clean verify` exited 0: 28 tests, zero failures/errors/skips; PMD 7.14.0 produced an empty report under
the configured error-prone/security rulesets; SpotBugs 4.9.4 reported zero bugs, errors, or missing classes.
JaCoCo observed 267/315 lines and 94/152 branches; no coverage threshold is configured. Semgrep 1.165.0 ran 88
applicable community rules over 10 tracked Java files and reported zero findings. Gitleaks 8.30.1 scanned the
eight modernization commits in the specified range with redaction enabled and found no leaks. Both canonical
EBCDIC fixture outputs compared byte-identically; the isolated ASCII xref importer emitted 2,500 bytes.

An attempted `semgrep scan --config auto --error --metrics=off ...` could not create the registry auto
configuration because metrics were disabled. It is a tool/configuration failure, not a finding or pass; the
explicit `p/java` and `p/security-audit` scan above is the accepted rerun. PMD's empty report is limited to its
configured rulesets and all static-analysis results remain advisory.

The revision-bound runner assessment `modern-f075794-v1` is bound to the same implementation head. Its retained
quality JSON has SHA-256 `a82dcc9f33dc95a375b8b2d93053835e08351439d799cdba79ac15ca5eb7d475` and its Markdown
report has SHA-256 `1645208e4224964f2c4a7c54fcf40297dfc6db154434885ee4c6a9da5415b9fb`.
The adapter recorded acceptance as `not_determined`; report contents were not retrievable through the manager
interface. This review therefore does not invent or suppress runner findings and relies only on the direct
reruns above for finding disposition.

## Residual findings and limitations

1. Low operational risk: `round-trip` writes incrementally to a new file. A later invalid record can leave a
   partial output; callers must use a temporary path, delete on failure, and rename only after exit 0.
2. Low test gap: literal same-path rejection is tested, while the `Files.isSameFile` symlink/hardlink branch was
   source-reviewed but is not directly tested.
3. Low repeatability gap: direct dependencies and Maven plugins are version-pinned, but there is no Maven
   wrapper, Enforcer/toolchain rule, or dependency checksum lock.
4. Advisory coverage gap: PMD uses only error-prone/security rulesets, and JaCoCo has no enforced threshold.
5. Needs human/oracle: IBM1047 fixture identity is an explicit, unconfirmed interpretation. Production code
   page, approved records, mainframe output/error behavior, VSAM ordering/index/collation, extraction/cutover,
   reconciliation, rollback, and acceptance remain unverified.

Subagent decision: two bounded read-only investigations were used, one for implementation assurance and one
for documentation completeness. The manager independently inspected their cited sources and reran the
consequential checks before incorporating the findings.
