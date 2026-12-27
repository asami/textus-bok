# Why Textus BoK makes the Ideas for terms

Date: 2026-12-25\
Status: design rationale, not a contract\
Related: [Ideas for BoK terms](../../../notes/term-ideas.md), [Phase 11](../../../phase/phase-11.md)

## Problem

Prompts and rules should use the terms defined in a BoK together with business
Entities and Information. This needs one abstraction over the three, named Idea,
and a rule for who converts each source into it.

## Alternatives

| Alternative | Result | Reason |
| --- | --- | --- |
| SIE reads terms from Textus BoK | Considered first, then replaced | It reverses the dependency that Phase 6 of SIE established, and moves BoK interpretation back into a domain-neutral component |
| CNCF reads the BoK and passes the result to SIE | Not adopted | It places a second reader of BoK sources in CNCF |
| Textus BoK makes the Ideas and passes them to SIE | Adopted on 2026-12-25 | The owner of the source knows its meaning, versions and evidence, and the existing dependency direction stays valid |

The same rule applies to the other sources: CNCF makes the Ideas for Information
and Entities. Each authoritative source stays in place, and an Idea is a
projection that can be made again.

## Consequences

- Textus BoK already normalizes terms, evidence and declared relationships, so
  the new work is the projection and the handover, not another reader.
- The resident catalog does not depend on SIE, and that independence was the
  point of Phase 10. Making SIE necessary for reads would undo it. The handover
  is therefore proposed as a separate output.
- Matching terms with Entities needs all sources. It belongs to SIE, which sees
  the joined Ideas, not to Textus BoK, which sees only its own.
- Phase 7.5 brings knowledge from another component into BoK reads. If BoK also
  passed that knowledge on as Ideas, one book could reach SIE through two routes
  with different versions. The proposal is to pass only what BoK owns.
