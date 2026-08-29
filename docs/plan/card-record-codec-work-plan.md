# Dependency-aware work plan: card-record codec

## Basis and delivery constraint

Implement only the Java 21 Maven slice in
`docs/architecture/card-record-codec-target-architecture.md`. The direct
legacy authority is `CVACT02Y`/`CVACT03Y`; readers establish I/O status but not
domain validation (`app/cpy/CVACT02Y.cpy:2-11`; `app/cpy/CVACT03Y.cpy:2-8`;
`app/cbl/CBACT02C.cbl:70-115`; `app/cbl/CBACT03C.cbl:70-116`). Start from a
run-scoped branch at `59cc6c2fd7ebd7ef7925cad552a01a4b8b6e4d5e`; each wave is
an atomic commit included in the eventual draft PR head.

| Wave | Dependencies | Allowed roots | Deliverable and acceptance | Check |
|---|---|---|---|---|
| 0: delivery scaffold | clean run branch | `pom.xml`, `src/**`, `.github/workflows/modernization-ci.yml` | Java 21 Maven project; `pull_request` CI with only `contents: read` | local `mvn -B verify`, workflow review |
| 1: layouts/provenance | 0 | `src/main/java/**` | exact 150/50 constants and immutable source mapping | mappings are contiguous/non-overlapping/end at record length |
| 2: lossless codecs | 1 | `src/main/java/**` | defensive parse and exact serialization, filler retained | byte-exact round trips and wrong-length rejection |
| 3: validation | 2 | `src/main/java/**`, `src/test/**` | structural checks plus opt-in ASCII `PIC 9` profile | field/range/rule errors and valid/invalid digit tests |
| 4: proof/docs | 1-3 | `src/test/**`, `docs/**` | non-text bytes, filler, defensive copies, provenance coverage | `mvn -B verify` |
| 5: assurance | 0-4 | scanner config/docs only if necessary | PMD, SpotBugs, Semgrep, Gitleaks attempted and outcome recorded | revision-bound assessment and independent review |
| 6: publication | 5 | no changes unless repair | clean exact head, draft PR, terminal hosted check at exact head | workspace head = PR head = check SHA |

If a repair creates a commit, repeat assurance and publication on the new head.
No wave authorizes merge, main-branch modification, credential exposure, or a
claim of end-to-end equivalence.

## Slice test and CI specification

Use `com.carddemo.codec`, `.validation`, and `.provenance`. Required ranges are
card `0-16`, `16-27`, `27-30`, `30-80`, `80-90`, `90-91`, `91-150`; xref
`0-16`, `16-25`, `25-36`, `36-50`. Tests must cover card/xref byte-exact
round trips, null/wrong lengths without padding, defensive input/output copies,
all-field provenance, and selected ASCII-profile digit behavior. They must not
assert reproduction of VSAM, `CEE3ABD`, display count, UI validation, or any
EBCDIC charset.

The repository-owned workflow must run on pull requests to `main`, use
`permissions: { contents: read }`, provision Java 21, and run `mvn -B verify`.
The delivery manager must observe a terminal successful hosted check on the
exact PR SHA; local success is insufficient.

## Quality, risks, and gates

Run Maven, PMD, SpotBugs, Semgrep, and Gitleaks after code is committed.
Record each as passed, finding, failed, or unavailable with reason and retain
reports. Findings are review inputs, not grounds to hide scans. Rerun the
post-build modern-output assessment against the retained baseline.

Encoding, filler meaning, `PIC 9` acceptance, card/CVV/date/status domain
rules, xref display asymmetry, VSAM indexes/restart, host protection, and human
acceptance remain explicit gaps. UI is not produced, so screenshot work is not
applicable. Human acceptance and absent reviews/protection remain pending/not
observed until direct host evidence says otherwise.
