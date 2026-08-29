# Build and verification evidence

## Environment and commands

Observed environment: Eclipse Temurin OpenJDK `21.0.12`, Maven `3.8.7`, Semgrep
`1.165.0`, and Gitleaks `8.30.1` on Linux. Verification was manager-run after direct
source review and an independent challenge/re-review.

| Command | Observed result |
|---|---|
| `mvn --batch-mode --no-transfer-progress clean verify` | success; 11 tests, 0 failures/errors/skips; PMD 7.7.0 passed; SpotBugs 0 bugs/errors |
| `mvn --batch-mode --no-transfer-progress pmd:check` | success; PMD 7.7.0, no violations |
| `mvn --batch-mode --no-transfer-progress spotbugs:check` | success; 0 bugs/errors |
| packaged-JAR card smoke with one 150-byte derived fixture | exit 0; input 150 bytes; stdout 151 bytes including newline; `records=1 outputImages=1` |
| packaged-JAR xref smoke with one explicitly padded 50-byte fixture | exit 0; input 50 bytes; stdout 102 bytes including two newlines; `records=1 outputImages=2` |
| packaged-JAR one-byte partial card smoke | exit 3; safe expected/actual-length diagnostic |
| `semgrep scan --config p/java --error --metrics=off src pom.xml` | success; 60 rules, 13 Java targets, 0 findings |
| `gitleaks dir . --no-banner --redact --exit-code 1` | success; approximately 4.29 MB scanned, no leaks |
| `git diff --check` | success |

An initial `semgrep scan --config auto --error --metrics=off src pom.xml` attempt exited
2 because Semgrep disallows auto configuration when metrics are disabled. The explicit
`p/java` ruleset was then used successfully; this failed attempt is not represented as a
passing scan.

The independent challenger found early selector-order and stdout-failure mapping defects,
plus missing boundary/digest coverage. The manager repaired them, expanded all field span
and failure-path tests, added ASCII-profile enforcement and safe count reporting, and
obtained a final independent `clean verify` with no critical or high findings. A low
fixture-digest gap from the re-review was subsequently closed with deterministic SHA-256
assertions and manager verification.

## CI and evidence limitations

`.github/workflows/modernization-ci.yml` triggers only on `pull_request`, grants only
`contents: read`, installs Java 21, and runs Maven clean verification. Local success does
not establish repository-hosted check success; exact-head PR/check evidence must be
observed separately after draft PR publication.

PMD, SpotBugs, Semgrep, and Gitleaks report no findings in this bounded slice. This is not
proof of absence of defects. No dependency vulnerability scanner was installed or run in
this build stage; repository-wide retained assessment and later exact-revision modern
output assessment remain separate evidence. No mainframe oracle was available. GUI
verification is not applicable. Human acceptance remains pending.
