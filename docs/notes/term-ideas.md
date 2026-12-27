# Ideas for BoK Terms

Status: working note, not a contract\
Date: 2026-12-25\
Plan: [Phase 11](../phase/phase-11.md)\
Rationale: [Why Textus BoK makes the Ideas for terms](../journal/2026/12/2026-12-25-term-idea-handover.md)

An Idea is the common abstraction over a BoK term, an Entity and an Information
record. Textus BoK makes the Ideas for terms and passes them to Textus SIE,
which joins them with the others into the IdeaSpace. Ideas are the middle of three stages:
people confirm Information in `textus-knowledge-workbench`, and `textus-fact-lens` provides
Facts made from the joined Ideas. This note describes the
BoK side. Statements marked *proposal* or *open* are not decided.

## Responsibilities

| Component | Responsibility |
| --- | --- |
| BoK source | Authoritative definition of a term. A correction is made here |
| Textus BoK | Interprets the source, makes the Ideas for terms, and passes them to SIE |
| CNCF | Makes the Ideas for Information and for declared Entities |
| `textus-knowledge-workbench` | Is where people confirm and register Information. It does not edit BoK terms |
| Textus SIE | Joins the Ideas, matches them across sources, and searches them |
| `textus-fact-lens` | Makes Facts from the joined Ideas, and provides a FactScene for a user context |

The dependency stays `textus-bok -> SIE component API`. SIE does not read
Textus BoK, and Textus BoK does not decide whether a term and an Entity are the
same thing.

## What an Idea for a term carries

Proposal, using what the normalized source already holds:

- the term identity, title, definition, category and term type;
- the source, dataset and generation, with the evidence;
- the profile it was selected from: `official`, `development` or `project`;
- the relationships that the source declares explicitly.

A semantic candidate or a relationship inferred from similarity is not included.
This follows the Knowledge Map rule that only a declared relationship is factual.

Its form is the CNCF Knowledge model, whose extension belongs to CNCF P114-13.
Textus BoK adds no second graph model.

## Starting point

From reading the source at `4cbe674`; nothing was run.

| Need | Present state | Gap |
| --- | --- | --- |
| Handover to SIE | `BokFederationPublisher` calls `replaceDataset` with one document and one definition assertion per term | Relationships between terms are not passed |
| Relationships | The normalized topology holds the declared relationships for the Knowledge Map | They are not used in the handover |
| When it happens | Only when the `sie` backend is selected explicitly. `memory` is the default and needs no SIE | The handover is tied to the choice of the read backend |
| Versions | A complete generation per source and dataset | Withdrawal and update of an Idea are not specified |

## Separate the handover from the read backend

Proposal: treat the handover as an output of an admitted generation, separate
from the backend that serves BoK reads. Then the resident catalog can stay the
default for reads while the same generation is passed to SIE. Installations
without SIE keep working, and a failed handover does not remove the generation
from BoK reads.

This needs a decision, because the present contract makes the `sie` selection
one structured outcome and never falls back.

## Open questions

| Question | Settled by |
| --- | --- |
| Whether the handover is separate from backend selection | Phase 11 |
| Whether a component reference, which only states that a CAR or SAR exists, also becomes an Idea. The decision names terms only | Phase 11 |
| How the same term from two profiles or sources is passed. Proposal: as separate Ideas that SIE can match | Phase 11, SIE Phase 8 |
| Whether knowledge contributed by another component (Phase 7.5) is excluded. Proposal: yes, because its owner makes its Ideas; otherwise one book arrives twice | Phase 11, after Phase 7.5 |
| Operation, form and versioning of the handover | CNCF P114-11, SIE Phase 8 |

The CNCF items are in
[goldenport-cncf PR 8](https://github.com/asami/goldenport-cncf/pull/8).
