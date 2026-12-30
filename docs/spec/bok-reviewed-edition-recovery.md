# Reviewed Edition Recovery and Commons Inventory

Status: CD-COM-01 revision 2 accepted for isolated synthetic verification; connected deployment acceptance remains pending. This document separates the released package contract, local Commons prototype observations and proposed deployment requirements. The repository base is `092cb68d9099ab2c82dad3c87b2e79910c9f141f`.

## Edition and reopen contract

An accepted edition reference must identify the reviewed publication selection
and resolve through its durable owner to immutable reviewed inputs and the
configuration needed to reconstruct the same profile, source, dataset, source
version, generation and evidence. The Commons task-private prototype owns a local selection pointer and immutable edition files; the selected production owner, reference and configuration remain unconfirmed. Its generation binds manifest, glossary and private provenance digests, and the selection records the approved Information revision. A profile name or resident catalog alone cannot establish this identity. Commons and the owner must agree the deployed route at CD-COM-01.

On reopen, the responsible service must authorize the reader and resolve the
accepted reference, verify the reconstructed attribution against the pin, and
expose a complete committed generation only after all checks succeed. A later
draft must not change the accepted selection. Missing, incomplete, rejected or
mismatched inputs fail closed: retain the accepted durable selection and any
valid resident view; a cold runtime must report failure rather than select
latest. Preparing and failed candidates remain separate from the accepted
edition. These are requirements for CD-BOK-02, not observed recovery results.

Native authentication identifies the actor; community Authority determines
access at the relevant operation. Human review, publication selection, BoK
adoption and CNCF-backed Information admission are distinct decisions. A
successful reference projection does not itself establish formal Information
admission. Only reviewed, authorized projections may reach team Web; Commons
and the durable owner must identify and evidence each operation's enforcement.

## Joint inventory handoff

**State:** the revision 2 packet and its selected configuration were accepted
for isolated synthetic verification; production selection remains unconfirmed. The retained
`target/formal-car-release/public-check/textus-bok-0.1.1.car` has SHA-256
`22de306e2a54edf7ac922a12154cd3bf9c9f30b57e63469928fb508e5dfc978c`, matching
its retained checksum. Its component API descriptor identifies
`org.simplemodeling.textus.Bok` version `0.1.1`, with no provided component API
and an optional required federation API. Its packaged manual describes the
public retrieval operations below; the descriptor alone does not enumerate them.
Generation provenance identifies CNCF `0.5.11` and Cozy `0.3.9`. The retained
qualification reports 91 passing tests and a strict lint exit of 1 with no FAIL
findings; warnings remain. This is producer package evidence, not proof that
Commons consumed these exact bytes. It does not establish selected deployment
configuration or restart behavior.

The [Commons binding record](../../../../Project2026/nict-knowledgehub-commons/docs/design/phase-1-contract-bindings.md#selected-bok-reference-editions)
documents prototype observations. Its synthetic joined probe used retained BoK,
SIE and Scraper CARs with CNCF `0.5.6-SNAPSHOT`, an in-memory BoK backend and a
probe-owned edition file; the record does not identify those BoK bytes as the
0.1.1 package above. The [tracking register](../../../../Project2026/nict-knowledgehub-commons/docs/strategy/related-project-tracking.md)
keeps CD-COM-01 owner agreement and acceptance pending. The
[responsibility specification](../../../../Project2026/nict-knowledgehub-commons/docs/spec/knowledge-responsibilities-and-formation-routes.md)
distinguishes BoK reference from managed Information and adoption.

Operation contracts below are evidenced by the released package manual and
base [map contract](bok-knowledge-map-contract.md); route mappings and actual
consumer use have the separately stated evidence and gaps. Operation names use
`org.simplemodeling.textus.Bok.BokRetrieval`.

| Commons route | Candidate operation and request | Base-source response and limitation | Consumer comparison and evidence needed |
| --- | --- | --- | --- |
| List | `getKnowledgeMap`: profile selection, optional source/dataset assertions for direct selection, category, termType, focus and node/relationship bounds | Bounded factual topology with selection and source/dataset/generation summaries, nodes, relationships, warnings and truncation. It is not an unbounded list or formal Information store. | Commons local adapter lists reviewed Term/Topic content and checks the selected edition and evidence; its exact mapping to this release and handling of bounds remain to be confirmed. |
| Search | `searchTerms`: query, optional category and limit plus profile selection | Attributable term results; candidate results are inferred and require explicit selection. | Commons local adapter searches reviewed fields without AI; equivalence to this released operation and its limit/attribution semantics remains unconfirmed. |
| Detail | `explainTerm`: required term plus profile selection | Exact identity or title resolution with evidence and matched, ambiguous, conflict, insufficient-evidence or no-match outcomes. | Commons local adapter validates selected generation and evidence before detail; the exact BoK operation and released configuration for that route remain to be confirmed. |
| Existing Term matching | `explainTerm` for exact identity/title; `searchTerms` for discovery | Exact matches require evidence; candidate discovery is not a silent exact match. | Commons documents `explainTerm` lexical comparison, checks project/dataset/source/generation and evidence, and preserves unresolved outcomes; confirm the retained prototype CAR matches this release. |

Direct selection uses official (default), development or exact project profile;
project requires `projectId`. Its result identifies resolved profile, optional
project, dataset, source, generation and generation evidence. Catalog selection
requires `profile=catalog` and `catalogId`; it resolves configured members and
returns member attribution, not a synthetic top-level source tuple. A catalog
request conflicts with project, dataset or source assertions. For direct map
reads source and dataset are assertions, not selectors; neither they nor a
profile alone pin an immutable generation. Record result-level evidence as well
as selection attribution. A separate source version is not established by the
supplied response description; its representation and provenance require
producer confirmation for every route.

### Open handoff gaps

| Gap and responsible party | Impact and evidence needed |
| --- | --- |
| BoK and Commons: actual selected release and configuration | The retained package contract is identified above, but the consumer’s exact selected CAR and runtime are not bound to its digest. Supply a selected-artifact receipt, configuration and per-route evidence. |
| Commons: prototype/release comparison | Local matching and Web observations exist, but do not prove compatibility with the retained 0.1.1 package. Supply sanitized per-route request/result comparisons, source-version provenance, bounds handling and any missing capabilities. |
| Commons and deployed durable owner | The local prototype owns a POSIX selection pointer and digest-pinned edition inputs; production ownership, immutable input identities, configuration and reproducibility remain to be agreed and evidenced. |
| Commons and authorization owners | Supply operation-specific authentication, Authority, review, publication selection, adoption and admission decisions and enforcement evidence. |
| Commons and independent reviewer | Revision 2 was accepted and reviewed for isolated synthetic verification as recorded below. Connected configuration and deployment acceptance remain open. |

Track only synthetic examples and sanitized logical evidence locators in Git.
Carry the accepted identity and configuration unchanged into CD-BOK-02 synthetic
qualification and CD-BOK-03 team Web comparison. Local compile/test results
cannot substitute for producer, consumer, owner or restart evidence.

## Accepted isolated scope and qualification

Commons and BoK agreed the independently reviewed CD-COM-01 revision 2 packet
for isolated synthetic verification. Its manifest SHA-256 is
`3a2c9dae4c3e7e58eae2b2e2292c0f05ed6e64f5aaf2ce6c916e414ad5fe0e3e`;
the attributable joint decisions are retained at
`target/sm-workflow/tasks/phase-11-01a2c067/commons-isolated-agreement/joint-owner-agreement-r2.json`.
Commons owns the synthetic selection and immutable fixture inputs. The packet
binds BoK 0.1.1, SIE 0.2.0, Scraper 0.1.4 and CNCF 0.5.11; source version
for result evidence is generation-derived because the released selection shape
has no independent source-version field. This decision does not select a
production owner or authorize a production cutover.

The R6 rev3 manifest SHA-256
`1dbf8f151dfb4e6a36ef3b26727269e124280869a7e98023376da6e987294a95`
was independently reviewed before both owners approved one isolated execution.
The retained decisions and termination are in
`target/sm-workflow/tasks/phase-11-01a2c067/commons-isolated-agreement/runner-r6-joint-run-approval.json`
and `target/sm-workflow/tasks/phase-11-01a2c067/commons-isolated-agreement/runner-r6-qualification-outcome.json`.
The one execution exited 0. The sanitized observations at
`target/sm-workflow/tasks/phase-11-01a2c067/isolated-runner-r6-rev3/runs/qualification/observations.json`
record baseline, fresh cold and later-draft reads with the same project, source,
dataset, generation and selection evidence. The warm-failed case retained that
view. Wrong generation initialized and activated but its three reads were
refused as stale; missing source failed publication and its reads were refused
as unavailable. Four unauthorized requests per case were denied before
dispatch. The run used the unchanged public CARs, an isolated synthetic native
authentication provider and task-local runner support, with no production
change. Earlier R3–R5 attempts failed and remain retained separately.

This is evidence for the exercised synthetic cases, not a proof of every pin
field or deployed recovery. Local changes introduce an optional independent
reviewed pin at startup and prepare registry admission before publication.
A catalog refusal or stale prepared candidate is intended to leave the previous
registry view unchanged; attributed reads require the complete resident
attribution. Authored specifications cover configured activation, pin field
variation, a component-level catalog refusal followed by a matching commit,
stale admission, cold missing-resource activation, a separately readable draft,
and direct and catalog-member read filters. For candidate tree
`51fd7609d82a8db0ec2ada0d223d47b8bb37c45b`, `compile` and `test-admission`
passed, as recorded by
`539e4cf3b5ecd640de93b16b857717dd:ordered-validation:169:validation`.
Admission ran three cases across two suites; it did not establish execution of
the new startup recovery and attribution cases. Focused execution of
`BokStartupBootstrapSpec` and `BokKnowledgeCatalogSpec` and independent Step
review remain pending. The local activation fixture injects isolated resource access;
it does not establish connected runtime behavior. In particular, the
local changes do not establish connected team Web behavior, formal Information
admission or production authorization.

## Local recovery and deployment evidence

Commons reports local synthetic fresh-runtime reopening of the selected generation,
including refusal of a mismatched pin and isolation from a later draft. Its local
selection probe rechecks approvals and revisions before updating a private POSIX
pointer; damaged inputs fail to load. Its team reference adapter checks native
identity and community membership before BoK, validates selected attribution and
evidence, and limits output to approved display fields. These are local prototype
observations, not evidence that the same route runs with the retained 0.1.1 CAR.

The [Commons Phase 1.1 checklist](../../../../Project2026/nict-knowledgehub-commons/docs/phase/phase-1.1-checklist.md#december-6-readiness)
records a MacBook Air installation check: it reopened the same approved edition
after a clean restart, denied anonymous and non-member reads and member writes,
and excluded private native identifiers. Deployed Mac mini assembly, team HTTPS
access, actual roster and a restart at that origin remain unchecked. CD-BOK-03
requires the applicable joint team Web evidence; neither the Air check nor local
synthetic checks establish deployed acceptance.
