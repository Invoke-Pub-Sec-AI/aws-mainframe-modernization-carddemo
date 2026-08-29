# Build-stage verification evidence

## Revisions and environment

- Immutable source: `59cc6c2fd7ebd7ef7925cad552a01a4b8b6e4d5e`.
- Accepted architecture/prepared base: `bb93405f81ab0a1c21e8a7df60effa4274747783`.
- Implementation head before this evidence document: `0f20958e46136b078b4d41588f26f9f7dabc6e2a`.
- Branch: `codex/run_2ac7fbf4518f456895168530/java21-card-records`.
- Java: Eclipse Temurin OpenJDK `21.0.12`; Maven `3.8.7`.

## Deterministic checks observed on 2026-08-29 UTC

| Check | Result |
|---|---|
| `mvn -B clean verify` | Exit 0; 28 tests, zero failures/errors/skips; JaCoCo report generated; PMD 7.14.0 zero violations; SpotBugs zero bugs/errors. |
| executable `validate`, EBCDIC card fixture, explicit `IBM1047` | Exit 0. |
| executable `round-trip`, EBCDIC xref fixture, explicit `IBM1047`, followed by `cmp -s` | Both exit 0; output byte-identical. |
| executable `round-trip --type xref-ascii`, ASCII xref fixture | Exit 0; 50 records produced as 2,500 canonical bytes. |
| `semgrep scan --config auto --error --json src/main` | Exit 0; 165 rules over 10 Java files; zero findings. |
| `gitleaks detect --source . --no-git --redact --report-format json` | Exit 0; approximately 5.34 MB scanned; zero findings. |

A broader `semgrep scan --config auto --error --json .` exited 1 with 33 blocking findings, all in generated,
untracked `target/site/jacoco` HTML/JavaScript reports (plaintext report links and bundled prettify JavaScript),
not in `src/main`. The finding set is retained as a scanner limitation/input rather than reported as a clean
repository-wide pass. Semgrep also reported nine ignored files and registry/community-rule limitations.

Run-specific generated artifact digests observed after the first successful build:

| Generated artifact | SHA-256 |
|---|---|
| executable JAR | `38f2c54516f18b6786b066c81698526c195857403a30f1cc3ef41223aa4c0a9f` |
| JaCoCo XML | `04cf2b09b95b97f6e9d7db3981dae8c95005d06ffba03d086f229bb834ba3268` |
| PMD XML | `ea7b81b8fb99df19cb01610a48fbbb6a1a6ef67242dba64e3477250fa6620213` |
| SpotBugs XML | `d535fba5efd68e254bd25a64c0cded7a95972c70bf6a87c88c619343650b3add` |

These generated files were not accepted by the stage-artifact publisher because binary/XML file types are
unsupported, and subsequent clean builds may include timestamps or ordering that change their bytes. The
digests above identify that observed run only; they are not a claim that Maven reproduces identical artifact
digests. The two Markdown stage artifacts that carry this evidence are separately digest-bound by the runner.

These checks establish codec/build behavior against reviewed layouts and fixtures only. They do not establish
VSAM behavior, production encoding, mainframe display/error equivalence, or human acceptance. No GUI exists;
screenshot evidence is not applicable.

## Independent review rerun

At exact integrated implementation head `f075794ebf4f1c9cd4997b9c92c463c533f55006`, the independent review
manager reran `mvn -B clean verify` on 2026-08-29 UTC: exit 0, 28 tests with zero failures/errors/skips, empty
PMD 7.14.0 output under the configured rulesets, and SpotBugs 4.9.4 with zero bugs/errors/missing classes. The
manager also ran explicit Semgrep Java/security-audit community configurations (88 applicable rules over 10
tracked Java files, zero findings), Gitleaks over the eight modernization commits (zero leaks), and executable
byte comparisons for both IBM1047 EBCDIC fixtures (identical). Full commands, scanner-scope limitations, and
residual findings are in `docs/modernization/independent-review.md`.
