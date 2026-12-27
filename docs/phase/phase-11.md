# Phase 11: Term Idea Handover to SIE

status=planned
planned_at=2026-12-25
strategy=[Textus BoK Development Strategy](../strategy/textus-bok-development-strategy.md)
checklist=[Phase 11 Checklist](phase-11-checklist.md)
notes=[Ideas for BoK Terms](../notes/term-ideas.md)
depends_on=CNCF Phase 114 Stage 3 (planned in [goldenport-cncf PR 8](https://github.com/asami/goldenport-cncf/pull/8)), SIE Phase 8

## Stage Status

- Current status: PLANNED
- Owner: Textus BoK maintainers
- Update rule: Update this Phase and its checklist only from accepted
  specifications, executable evidence, review evidence, or an explicit scope
  decision.
- Entry rule: P11-A may be prepared together with CNCF P114-11 and SIE P8-A.
  P11-B starts only after the owner accepts the specification and SIE provides
  an operation that receives Ideas.

## Goal

Make an Idea for every term in an admitted BoK generation and pass the Ideas,
with their declared relationships, versions and evidence, to Textus SIE.

## Scope

- Projection of a term and its declared relationships into the common Idea form.
- Handover of a complete generation, an update and a withdrawal.
- Status that compares the generation in BoK with the version SIE received.
- Behavior when SIE is absent or refuses the handover.

## Non-Goals

- Changing the default `memory` backend, the ten MCP reads or the resident
  catalog.
- Making SIE a condition for BoK reads.
- Matching terms with Entities or Information, inference, Facts and rules.
- Ideas for knowledge that another component owns.
- Editing terms. The BoK source stays authoritative.
- Work of the [Commons delivery plan](commons-demo-delivery-plan.md), which
  needs no new federation infrastructure.

## Relation to Existing Plans

- Phase 7.5 stays PLANNED with its own dependencies. It receives knowledge from
  other components; this Phase passes on BoK terms. Neither waits for the other.
  P11-A records the boundary between them, in agreement with CNCF P114-11, which
  decides how the CNCF Phase 73 contribution relates to the handover of Ideas.
- Phases 1 to 10.1, except 7.5, are closed and are not reopened. The deferred
  release work also stays as it is.
- SIE Phase 8 receives and joins the Ideas. CNCF P114-13 owns the common form.

## Work Groups

### P11-A: Specification

Settle the content of an Idea for a term, the separation from backend selection,
component references, profiles and contributed knowledge.

### P11-B: Projection and Handover

Make the Ideas from the normalized generation and pass them through the SIE
component API.

### P11-C: Closure

Verify the route with SIE, run the BoK executable specifications and CAR
validation, and complete an independent review.

## Completion Conditions

Phase 11 closes only when every checklist item is checked. Planning starts no
implementation.
