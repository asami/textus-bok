# BoK Resource Read Defaults

The BoK CAR supplies a resource read default of 128 MiB (`134217728` bytes)
in its packaged assembly, maintained in
`src/main/car/assembly-descriptor.yaml`. The development assembly in
`conf/cncf/assembly-standalone.yaml` declares the same default.
This is a limit for each resource read,
including a terminology JSON index; it is not a total catalog size limit or
a memory allocation made at startup. The default provides room for growth
beyond the current small source libraries.

The normal CNCF selected-CAR resource-default mechanism carries this setting
into the global runtime's resource reader. An explicit
`textus.resource.read.max-bytes` setting, or an existing supported alias,
takes precedence. Explicit invalid values remain errors. The configured
limit remains finite and subject to CNCF's supported parameter range.

This default supplies no file roots, network grants, resource writes, or
additional operation authorization. Existing root and symbolic-link
restrictions continue to apply. An assembly that selects a SAR rather than
the BoK CAR supplies its own runtime resource policy under the existing
CNCF selection rules.

Verification builds the real BoK CAR, confirms its packaged assembly value,
and selects that CAR with the two existing local source libraries and no
explicit byte-limit setting. MCP term retrieval must succeed for both
libraries. CNCF's existing `SelectedCarResourceDefaultsSpec` covers normal
resource enforcement, explicit overrides, invalid input, and selected-CAR
provenance.
