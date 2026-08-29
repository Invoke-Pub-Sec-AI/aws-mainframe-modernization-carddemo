# Current-system evidence map

This map is the compact claim index for the bounded Java 21 card-record slice.
Line references identify inspected source excerpts; Git revisions make the
historical verification boundary explicit.

| Claim | Direct evidence | Strength or limit |
| --- | --- | --- |
| Record layouts are 150 and 50 bytes with the documented ranges | `app/cpy/CVACT02Y.cpy:2-11`; `app/cpy/CVACT03Y.cpy:2-8`; `app/cbl/CBACT02C.cbl:29-40,93`; `app/cbl/CBACT03C.cbl:29-40,93` | Semantically reviewed source declarations; no runtime CCSID claim |
| Codecs parse, validate, and byte-serialize both layouts | `modern/card-records/src/main/java/io/carddemo/records/card/CardRecordCodec.java:11-41`; `modern/card-records/src/main/java/io/carddemo/records/xref/CardXrefRecordCodec.java:7-15` | Semantically reviewed at material head `082eb6d` |
| Edited filler is exact-width and defensively copied | `modern/card-records/src/main/java/io/carddemo/records/card/CardRecord.java:47-49`; `modern/card-records/src/main/java/io/carddemo/records/xref/CardXrefRecord.java:20-22`; `modern/card-records/src/main/java/io/carddemo/records/codec/FixedWidth.java:19-23` | Repair introduced by `35e165b`; negative/copy tests at `CardRecordCodecTest.java:64-73` and `CardXrefRecordCodecTest.java:25-29` |
| CLI is strict and uses stable redacted exit categories | `modern/card-records/src/main/java/io/carddemo/records/cli/CardRecordsCli.java:42-214`; `ExitCode.java:4-20` | Source plus 21 CLI tests; not a host file-status mapping |
| Repository fixtures round-trip byte-exactly | `modern/card-records/src/test/java/io/carddemo/records/FixtureRoundTripTest.java:13-22`; `CardRecordsCliTest.java:47-73` | 50 card and 50 xref records; packaged CLI hashes recorded in `card-record-build-evidence.md` |
| Java 21, PMD, SpotBugs, and executable JAR are Maven contracts | `modern/card-records/pom.xml:8-42` | Direct `mvn clean verify` at `df1273c`: 38/38 tests, PMD pass, SpotBugs 0; local evidence only |
| Pull-request CI is least privilege and runs the Maven gates | `.github/workflows/modernization-ci.yml:1-29` | Configuration reviewed; no hosted execution result claimed by this corpus |
| Independent repaired-head review passed with gaps | `docs/modernization/review/independent-rereview-d12ff54.md` at evidence commit `df1273c` | Technical review of `d12ff54`; not human acceptance |
| Legacy-to-Java behavior differences are explicit | `card-record-provenance.md`; `../legacy/card-record-estate.md`; `../architecture/card-record-java21.md` | Source-linked design boundary; no legacy oracle |
| Scanner coverage and unavailable tools are disclosed | `card-record-build-evidence.md`; `../review/independent-rereview-d12ff54.md` | Semgrep and Gitleaks bounded successes; no Trivy, Grype, OSV-Scanner, or standalone OWASP result |
| GUI evidence is inapplicable | `CardRecordsCli.java` and Maven JAR main-class configuration; no GUI/web module in `modern/card-records` | CLI-only implementation; screenshots not applicable |

## Evidence-head rules

The immutable source is
`59cc6c2fd7ebd7ef7925cad552a01a4b8b6e4d5e`; the last material code/workflow
head is `082eb6dd979353ce1a8533e97b640b6cac703497`; independent re-review covers
integration head `d12ff54a8b4a59e0b03a82c3d83971d7ff0c8e59`; and the pre-corpus evidence
head is `df1273ca4e5ff8bcccdc519ad1edba605031246d`. The focused commit containing
this map is necessarily later and changes documentation only.

The committed corpus does not contain a digest/reference for a revision-bound
modern-output assessment adapter run, nor repository-host observations for a
draft PR, exact-head hosted check, reviews, or base protection. Those are
delivery-stage gaps, not inferred successes. Human acceptance remains pending.
