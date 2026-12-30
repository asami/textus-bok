# Phase 11: Reviewed Edition Recovery for Commons

Phase 11 prepares the joint contract for Commons to read and reopen an authorized,
reviewed edition through BoK, then qualifies recovery and verifies the team Web.
The [owner delivery ledger](commons-demo-delivery-plan.md#owner-status-ledger)
is authoritative for CD-BOK task status; the [checklist](phase-11-checklist.md)
records the supporting evidence. The [recovery specification](../spec/bok-reviewed-edition-recovery.md)
contains the proposed contract and inventory. Phase status: OPEN.

## Scope and sequence

The Commons delivery subphase covers these ordered steps:

- **CD-BOK-01:** Prepare the release/consumer inventory and hand it to Commons
  for CD-COM-01 acceptance. Checklist: inventory and independent review.
- **CD-BOK-02:** After CD-COM-01 acceptance, qualify fresh-runtime recovery with
  synthetic reviewed data and implement only demonstrated BoK-owned support.
  Checklist: recovery qualification and review.
- **CD-BOK-03:** With the Commons team Web owner and CD-COM-03 evidence, verify
  authorized attributed reads and failure behavior across an actual restart.
  Checklist: team Web evidence and review.

A logical profile and resident state do not identify an immutable edition. The
Commons prototype uses a private selection pointer and digest-pinned inputs;
the deployed durable reference, owner and configuration remain unresolved.
Local prototype and MacBook Air restart evidence is recorded in the recovery
specification. Commons and BoK accepted the revision 2 inventory for isolated
synthetic verification, and the R6 rev3 run completed on the selected release.
The deployed owner and connected team Web verification remain open. Phase checks are `compile`
and `test`; each step retains `compile` and `test-admission`. Their results
must be recorded separately from release and consumer evidence.
