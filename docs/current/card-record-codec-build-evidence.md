# Java 21 card-record codec build evidence

## Delivered slice

Commit `36d6fab` added a Java 21 Maven module for lossless in-memory handling
of two fixed-width copybook records. Commit `6882454` made the PMD-style
repairs identified during the first quality pass. The implementation is
limited to parse, explicit validation, and serialization; it does not emulate
VSAM, JCL, CICS, display behavior, or `CEE3ABD`.

| Java type | Copybook authority | Record width | Provenance fields |
|---|---|---:|---:|
| `CardRecord` | `app/cpy/CVACT02Y.cpy:4-11` | 150 | 7 |
| `CardCrossReferenceRecord` | `app/cpy/CVACT03Y.cpy:4-8` | 50 | 4 |

`CardRecordLayout` deliberately retains the source spelling
`CARD-EXPIRAION-DATE`; Java calls this range `expiryDate`. Raw byte arrays,
including filler and non-text values, are copied at parse and returned only as
defensive copies. No default charset is selected. The opt-in
`ASCII_PIC_9` profile checks only the PIC 9 byte ranges and is target policy,
not an assertion of legacy encoding or behavior.

## Test evidence

At build-manager review time (Java `21.0.12`, Maven `3.8.7`):

```
mvn -B verify
```

passed with 7 tests, 0 failures, 0 errors, and 0 skips. Tests cover byte-exact
150/50 round trips, filler and non-text bytes, null/short/long rejection,
input/output defensive copies, ASCII profile valid/invalid cases, and complete
contiguous provenance. The initial baseline attempt was correctly unavailable:
the exact legacy checkout had no `pom.xml`; that is superseded by the added
Maven slice and is not reported as a regression.

The repository-owned PR workflow
`.github/workflows/modernization-ci.yml` triggers only on pull requests to
`main`, grants only `contents: read`, provisions Temurin 21, and runs the same
Maven verification. Hosted execution remains a delivery-stage gate.

## Local quality/security commands

| Tool | Command | Outcome |
|---|---|---|
| PMD 7.0.0 | `pmd check -d src/main/java -R rulesets/java/quickstart.xml -f text` | exit 0 after brace repairs; no findings |
| SpotBugs 4.10.2 | `spotbugs -textui -effort:max -low target/classes` | exit 0; one low-priority `CT_CONSTRUCTOR_THROW` report on the internal sealed base constructor |
| Semgrep 1.165.0 | `semgrep scan --config p/default src` | exit 0; 0 findings (165 rules, 12 tracked files) |
| Gitleaks 8.30.1 | `gitleaks detect --no-git --source .` | exit 0; no leaks found |

SpotBugs' report is not suppressed or treated as a pass/fail equivalence claim:
the base type is package-private and sealed, and both permitted concrete record
types are final, but independent review should decide whether to refactor it.
The root-level revision-bound assessment remains required after all integrated
commits.

## Known scope limits and residual risks

- Charset (including CP037 versus IBM1047), historical filler meaning, and
  malformed-byte acceptance are unverified.
- PIC 9 enforcement, card/CVV/date/status values, duplicate/referential rules,
  VSAM collation/restart, and reader display asymmetry are outside this slice.
- The source readers establish read status handling, not these domain rules
  (`app/cbl/CBACT02C.cbl:70-115`; `app/cbl/CBACT03C.cbl:70-116`).
- No GUI was produced; screenshots are not applicable.
- A green local build and local scans do not establish end-to-end legacy
  equivalence, hosted-check success, review approval, branch protection, or
  human acceptance.

Subagent decision: a bounded worker independently checked the two copybooks,
reader behavior, and the test matrix; its findings were incorporated before
the final manager review.
