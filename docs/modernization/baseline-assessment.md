# Immutable baseline assessment

## Scope and verification

- Source revision: `59cc6c2fd7ebd7ef7925cad552a01a4b8b6e4d5e`.
- Repository: `Invoke-Pub-Sec-AI/aws-mainframe-modernization-carddemo`.
- Verification status: `semantically_reviewed` for the source excerpts cited below. Runner artifacts are independently recorded and digest-bound; runner completion is not acceptance.
- Baseline runner execution: `baseline-59cc6c2-v1`; it produced repository scan, quality, and dependency graph JSON/Markdown artifacts.
- Dedicated graph execution: `dependency-59cc6c2-v1`.

## Estate and execution boundary

The repository is a mainframe sample rather than a locally self-contained application. `README.md:40-60` identifies COBOL, CICS, VSAM KSDS, JCL, RACF and assembler, with optional Db2, IMS, and MQ variants; `README.md:94-99` requires a mainframe environment. At this revision there is no tracked Maven/Gradle build, Java source, PMD/SpotBugs/Semgrep/Gitleaks configuration, or CI workflow. The inventory includes 44 COBOL programs, 62 copybooks, 46 JCL files, 21 BMS maps, 12 PS datasets, and scheduler definitions for Control-M and CA7.

`CBACT02C` and `CBACT03C` are sequential readers over indexed VSAM datasets. Their file declarations use the first 16 bytes as the record key (`app/cbl/CBACT02C.cbl:29-45`, `app/cbl/CBACT03C.cbl:29-45`). Each opens, reads until status `10`, displays records, and closes; status `00` is success and other statuses lead to `CEE3ABD` (`app/cbl/CBACT02C.cbl:71-158`, `app/cbl/CBACT03C.cbl:71-158`). `CBACT03C` displays a successful record in both the read paragraph and its caller (`app/cbl/CBACT03C.cbl:76-78,92-96`), so duplicate output is an observed legacy detail, not yet a target requirement.

`CARDFILE.jcl` defines a 150-byte KSDS with `KEYS(16 0)` and an 11-byte account alternate index beginning at offset 16 (`app/jcl/CARDFILE.jcl:45-88`). `XREFFILE.jcl` defines a 50-byte KSDS with `KEYS(16 0)` and an 11-byte account alternate index beginning at offset 25 (`app/jcl/XREFFILE.jcl:34-80`). The jobs REPRO flat datasets into these clusters (`app/jcl/CARDFILE.jcl:65-75`, `app/jcl/XREFFILE.jcl:54-64`).

## Bounded tool observations

Commands below were run against the exact revision on 2026-08-29 UTC.

| Check | Command / coverage | Result |
|---|---|---|
| Runner repository assessment | adapter execution `baseline-59cc6c2-v1` | Completed with acceptance explicitly `not_determined`; six digest-backed artifacts recorded. |
| Runner dependency graph | adapter execution `dependency-59cc6c2-v1` | Completed with acceptance explicitly `not_determined`; JSON and Markdown graph artifacts recorded. |
| Gitleaks  | `gitleaks detect --source . --no-git --redact --report-format json` | Exit 0; scanned about 3.92 MB; zero findings (`[]`). This checks the working tree, not Git history. |
| Semgrep | `semgrep scan --config auto --error --json .` | Exit 0; 51 community rules, 329 tracked targets, 0 findings. Coverage was primarily multilang and shell; it is not semantic COBOL analysis. |
| PMD | Installed, but no applicable baseline Java source or repository ruleset | Not run; inapplicable before Java implementation. |
| SpotBugs | Installed, but no baseline JVM bytecode or tracked build | Not run; inapplicable before Java implementation. |
| Maven | Installed, but no baseline `pom.xml` | Not run; no Maven project exists at the immutable baseline. |
| GnuCOBOL | Installed | Not used as an equivalence oracle: the target readers depend on VSAM semantics and `CEE3ABD`, and no supported local build contract was found. |

The absence of findings is bounded by those coverages and is not a claim that the estate is vulnerability-free. Demo credentials are intentionally published in `README.md:203-204` and appear in JCL such as `app/jcl/DUSRSECJ.jcl:35-44`; they still require deployment-time isolation. FTP-enabled JCL and argument-interpolating maintenance scripts (for example `app/jcl/FTPJCL.JCL:22-40` and `scripts/remote_compile.sh:13-43`) remain operational/security review surfaces.

## Evidence gaps and residual risk

- No mainframe was invoked, and no executable COBOL behavior oracle or captured production record set is available.
- Production datasets are EBCDIC while repository `app/data/ASCII` fixtures are text. The target encoding boundary must be explicit.
- The scanner rule set has weak COBOL awareness; manual source review remains necessary.
- No claim of legacy equivalence is supported by these baseline scans.
- The dependency adapter output should be used as navigation evidence; source excerpts remain authoritative for record semantics.

Subagent use: two bounded probes independently inspected record/runtime evidence and quality/security surfaces; the manager re-opened consequential sources and integrated only corroborated findings.
