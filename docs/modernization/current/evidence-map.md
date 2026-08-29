# Current-system evidence map

This map is bound to documentation input commit
`532e0e29e7029bd4044f556a61f7b6001d2cfaf4`. Status terms follow the
documentation evidence policy.

| Claim | Status | Direct evidence |
|---|---|---|
| Java targets release 21 and packages an executable CLI | `semantically_reviewed` | `pom.xml:4-12` |
| Card layout is exactly 150 bytes | `semantically_reviewed` | `app/cpy/CVACT02Y.cpy:2-11`; `CardLayout.java:3-12`; `RecordContractTest.java:30-40` |
| Xref layout is exactly 50 bytes | `semantically_reviewed` | `app/cpy/CVACT03Y.cpy:2-8`; `XrefLayout.java:3-9`; `RecordContractTest.java:30-40` |
| Serialization preserves the owned input bytes | `semantically_reviewed` | `RawRecord.java:7-13`; `RecordContractTest.java:41-80` |
| Reader rejects a partial tail | `semantically_reviewed` | `FixedRecordReader.java:10-19`; `ReaderCliTest.java:20-27` |
| ASCII profile and optional digit policy are enforced | `semantically_reviewed` | `CardRecordsCli.java:23-62`; validator classes; negative tests in `ReaderCliTest.java:42-63` |
| Card emits once and xref emits twice, with LF after each image | `semantically_reviewed` | `CardRecordsCli.java:31-65`; `ReaderCliTest.java:29-41` |
| Multiplicity is reconstructed from source | `source_excerpt_checked` | `app/cbl/CBACT02C.cbl:74-79`; `app/cbl/CBACT03C.cbl:74-79,92-97` |
| COBOL `DISPLAY`/runtime equivalence | `unverified` | No mainframe oracle, production CCSID, or SYSOUT framing evidence exists |
| Error diagnostics avoid record-value disclosure | `semantically_reviewed` | `CardRecordsCli.java:37-42`; `ReaderCliTest.java:42-67` |
| Successful stdout is sensitive | `semantically_reviewed` | Full record emission in `CardRecordsCli.java:45-65`; card field spans in `CardLayout.java:4-11` |
| Exact-head Maven/PMD/SpotBugs passed locally | `semantically_reviewed` | Manager command observation: 11 tests; PMD passed; SpotBugs 0 bugs/errors |
| Exact-head Semgrep/Gitleaks passed locally | `semantically_reviewed` | Manager command observation: 60 rules/13 targets/0 findings; about 4.30 MB/no leaks |
| Dependency vulnerability status | `unverified` | No suitable dependency scanner was available or run |
| Modern-output adapter scanned modern Java | `contradicted` | Retained assessment reports zero modern roots/files and skipped modern PMD, SpotBugs, Semgrep |
| Least-privilege Java 21 PR CI is configured | `semantically_reviewed` | `.github/workflows/modernization-ci.yml:1-22` |
| Hosted exact-head check, review, and protection state | `unverified` | PR publication/host observations had not occurred at this stage |
| GUI/screenshots | `semantically_reviewed` as not applicable | The slice is CLI-only; no GUI was produced |
| Human acceptance | `unverified` and pending | No tool or agent result records human acceptance |

Supporting reviewed documents are
`docs/modernization/legacy/estate.md`,
`docs/modernization/architecture/target-architecture.md`,
`docs/modernization/plans/implementation-plan.md`,
`docs/modernization/build/implementation.md`,
`docs/modernization/build/verification.md`, and
`docs/modernization/review/independent-review.md`. They are contextual evidence;
current source and exact command observations remain authoritative.
