# Java 21 card-record build evidence

## Scope and revision

This evidence covers the bounded `modern/card-records` implementation on the
run-owned branch `codex/run_74f8a5d0942c449d9c98f9cd/card-record-java21`.
The implementation and CI/provenance head tested below was
`38bd04a096e8bfa83e49c2038da01c1e69cf893a`; its focused implementation
commits are `2148406` (lossless codecs), `830866d` (strict CLI), and `38bd04a`
(CI and provenance). The controlled legacy source remains
`59cc6c2fd7ebd7ef7925cad552a01a4b8b6e4d5e`.

The verification authority is the build-stage manager's direct source review
and commands recorded here. Passing fixture checks prove compatibility with
the repository data, not host runtime or production CCSID equivalence. Human
acceptance remains pending.

Final verification and independent re-review were performed at integrated head
`f612282a6d5cabd951c7bb1db626b715e93b5b77`. The later evidence-publication
commit, if any, changes documentation only and does not broaden the reviewed
runtime claim.

## Build and test result

Environment observed on 2026-08-29 UTC: Eclipse Temurin OpenJDK `21.0.12` and
Apache Maven `3.8.7`.

From `modern/card-records`:

```text
mvn --batch-mode --no-transfer-progress clean verify
BUILD SUCCESS
Tests run: 35, Failures: 0, Errors: 0, Skipped: 0
PMD 7.7.0 via maven-pmd-plugin 3.26.0: check passed
SpotBugs via spotbugs-maven-plugin 4.8.6.6: 0 bugs, 0 errors
```

The tests include all declared field boundaries, wrong lengths, leading
zeroes, defensive copies, strict encodability, validation findings, redacted
rendering/errors, output overwrite/alias/symlink/temp/permission behavior,
truncated and invalid records, cleanup and atomic-move failures, and both full
IBM1047 fixture files through the executable seam. The repository fixtures are
50 150-byte card records (7,500 bytes) and 50 50-byte xref records (2,500
bytes). Codec parsing permits lossless structurally valid `PIC 9` violations;
the strict executable rejects them with `INVALID_RECORD` and publishes no
output.

An independent review of implementation head `38bd04a` found that full PAN
accessors (and the card CVV accessor) were public despite the approved
redaction boundary, and that injected stream-failure/temp-creation tests were
missing. The repair restricts full PAN/CVV access to codec-package internals,
adds explicit last-four accessors and public-API tests, and adds input-read,
output-write, and exclusive sibling-temp seam tests. A fresh independent review
passed at `f612282`; the earlier review was not used as the verdict for the
repair.

The packaged executable was also invoked directly from the repository root:

```text
java -jar modern/card-records/target/card-records-1.0.0-SNAPSHOT.jar roundtrip --type card --charset IBM1047 --input app/data/EBCDIC/AWS.M2.CARDDEMO.CARDDATA.PS --output <private-temp>/card.out
java -jar modern/card-records/target/card-records-1.0.0-SNAPSHOT.jar roundtrip --type xref --charset IBM1047 --input app/data/EBCDIC/AWS.M2.CARDDEMO.CARDXREF.PS --output <private-temp>/xref.out
cmp <card-input> <card-output>
cmp <xref-input> <xref-output>
```

Both commands returned `SUCCESS`, both `cmp` checks returned zero, and sizes
were 7,500 and 2,500 bytes. Input/output SHA-256 pairs were respectively
`b5d968b6865bd48fb45928ef6cacce9b6aacdaec7b51cfcc9819b9fafcaed3e5`
and `b07ab2e5fa2500501c1dcaffe478ee74c4562a290174020a093dfa6f0e6325d3`.

## Security and quality scans

- `semgrep scan --config p/java --error --metrics=off modern/card-records/src`
  with Semgrep `1.165.0`: 60 Java rules, 11 tracked source targets, 0 findings.
  Four files matching Semgrep ignore behavior were skipped; this was a bounded
  Java ruleset, not a claim of complete repository security coverage.
- `gitleaks detect --source . --no-banner --redact --exit-code 1` with Gitleaks
  `8.30.1`: the final rerun scanned 12 commits and approximately 3.72 MB, with
  no leaks found.
- An initial `semgrep --config auto --metrics=off` attempt was unavailable
  because that Semgrep mode requires metrics; the explicit `p/java` scan above
  was used instead.
- Trivy, Grype, OSV-Scanner, and the standalone OWASP Dependency-Check command
  were not installed. No result is claimed for them. Maven resolved the pinned
  build/test plugins and JUnit dependency, but no separate dependency
  vulnerability database assessment was available in this stage.

## Residual gaps and operational boundary

Production CCSID, host VSAM access/order, file-status mapping, `CEE3ABD`, and a
legacy execution oracle remain unavailable. IBM1047 is an explicit selectable
transport, not an inferred production CCSID. Atomic publication is dependent
on the output filesystem and fails closed when unsupported. POSIX output is
created mode `0600`; non-POSIX provider-default ACLs remain a deployment risk.
Java heap copies cannot be reliably zeroized. The CLI deliberately suppresses
legacy full-record display to avoid exposing PAN, CVV, and embossed name.

No GUI is produced, so screenshot evidence is not applicable. Repository-host
checks, reviews, and base-branch protection are delivery-stage evidence and
are not asserted by this local build record.
