# Dependency evidence for the card slice

## Source-linked edges

| From | Dependency | Evidence | Confidence |
|---|---|---|---|
| `CBACT02C` | `CVACT02Y` | `COPY CVACT02Y` at `app/cbl/CBACT02C.cbl:45` | semantically reviewed |
| `CBACT02C` | `CARDFILE` VSAM KSDS | select/key at `app/cbl/CBACT02C.cbl:29-40`; dataset creation at `app/jcl/CARDFILE.jcl:45-75` | semantically reviewed |
| `CBACT03C` | `CVACT03Y` | `COPY CVACT03Y` at `app/cbl/CBACT03C.cbl:45` | semantically reviewed |
| `CBACT03C` | `XREFFILE` VSAM KSDS | select/key at `app/cbl/CBACT03C.cbl:29-40`; dataset creation at `app/jcl/XREFFILE.jcl:34-64` | semantically reviewed |
| `READCARD.jcl` | `CBACT02C`, `CARDDATA.VSAM.KSDS` | `app/jcl/READCARD.jcl:20-28` | source excerpt checked |
| `READXREF.jcl` | `CBACT03C`, `CARDXREF.VSAM.KSDS` | `app/jcl/READXREF.jcl:20-28` | source excerpt checked |
| online/batch consumers | `CVACT02Y` / `CVACT03Y` | `rg -n 'COPY CVACT02Y|COPY CVACT03Y' app/cbl` identifies card maintenance/listing and transaction programs | navigation evidence; consumers require workflow-specific review |

The runner-generated graph for `dependency-59cc6c2-v1` is digest-bound in Project Memory. Its JSON digest is `054938eca29d0525e3a04ddfad2f2c72bb84f03925b8a57dd8d674205fea3cc3`; its Markdown digest is `776f105abca4534c01cfe8b9619ef64a766a74deba245a52be705aec1f0fc3c3`. Graph edges are useful for scope discovery but do not supersede the manually checked contracts above.

## Migration ordering implications

1. Freeze layout/encoding/validation decisions before implementing serializers.
2. Implement the two record codecs before reader/CLI behavior.
3. Test 150- and 50-byte round trips including non-space filler.
4. Treat the 36-character xref sample as an import/padding case, not a canonical serialized record.
5. Preserve the option to compare reader output against a future mainframe oracle; duplicate xref display behavior must be an explicit decision.

Unresolved dependencies include the runtime mapping from DD names to datasets, mainframe code-page selection, VSAM ordering/collation, and `CEE3ABD` error semantics. These are residual integration questions, not properties proved by the repository scan.
