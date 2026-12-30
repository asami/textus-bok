package org.simplemodeling.textus.bok

import java.time.Instant
import org.goldenport.Consequence
import org.goldenport.cncf.cli.RunMode
import org.goldenport.cncf.component.{ComponentActivation, ComponentActivationCancellation, ComponentActivationContext, ComponentCreate, ComponentOrigin}
import org.goldenport.cncf.context.ExecutionContext
import org.goldenport.cncf.resource.{InMemoryTextusUrnResourceProvider, ResourceAccessTestProfile}
import org.goldenport.cncf.subsystem.Subsystem
import org.goldenport.cncf.testutil.RuntimeBindingAdmissionFixture
import org.goldenport.configuration.{Configuration, ConfigurationTrace, ConfigurationValue, ResolvedConfiguration}
import org.goldenport.record.Record
import org.scalatest.GivenWhenThen
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import org.simplemodeling.textus.bok.datatype.{BokDatasetId, BokEvidenceUri, BokResourceReference, BokSourceGeneration, BokSourceId, BokSourceVersion, BokObservedAt, BokFreshness}
import org.simplemodeling.textus.bok.impl.BokPrimaryComponent
import org.simplemodeling.textus.bok.value.{BokEvidence, BokKnowledgeSource}
import org.simplemodeling.textus.bok.runtime.*

/**
 * Executable specification for the private Phase 8 bootstrap selector,
 * replacement, and activation boundary. Managed runtime readiness and MCP
 * attribution are exercised by the bounded external P8-C acceptance probe,
 * not by a synthetic unit assertion.
 *
 * @since   Sep.  8, 2026
 * @version Dec. 30, 2026
 * @author  ASAMI, Tomoharu
 */
final class BokStartupBootstrapSpec extends AnyWordSpec with Matchers with GivenWhenThen {
  "The private BoK startup bootstrap configuration" should {
    "remain disabled when the optional configuration is absent" in {
      Given("a resolved configuration with no textus.bok.bootstrap value")
      val configuration = ResolvedConfiguration(Configuration.empty, ConfigurationTrace.empty)

      When("the startup bootstrap configuration is decoded")
      val result = BokStartupBootstrapConfiguration.fromConfiguration(configuration)

      Then("decoding succeeds with no bootstrap selection rather than selecting official implicitly")
      result match {
        case Consequence.Success(value) => value shouldBe None
        case Consequence.Failure(conclusion) =>
          fail(s"Expected disabled bootstrap, got ${conclusion.display}")
      }
    }

    "decode official development and project selectors in declaration order" in {
      Given("a nested bootstrap object containing three exact logical profile selectors")
      val configuration = _nested_configuration(Vector(
        "official",
        "project:alpha",
        "development"
      ))

      When("the startup bootstrap configuration is decoded")
      val result = BokStartupBootstrapConfiguration.fromConfiguration(configuration)

      Then("the normalized registry keys retain the declared order and exact project identity")
      result match {
        case Consequence.Success(Some(value)) =>
          value.profiles.map(_.render) shouldBe Vector("official", "project:alpha", "development")
        case Consequence.Success(None) => fail("Expected an enabled bootstrap configuration")
        case Consequence.Failure(conclusion) =>
          fail(s"Expected valid bootstrap selectors, got ${conclusion.display}")
      }
    }

    "decode an independent reviewed pin and reject incomplete or duplicate declarations" in {
      Given("an ordered selector and its separately supplied complete reviewed attribution")
      val evidence = BokEvidence(BokEvidenceUri("urn:textus:bok:reviewed"), _source.sourceId,
        Some(BokSourceVersion(_source.generation.value)), None, None)
      val pin = Record.dataAuto(
        "selector" -> "official", "profile" -> "official", "sourceId" -> _source.sourceId.value,
        "datasetId" -> _source.datasetId.value, "generation" -> _source.generation.value,
        "sourceVersion" -> _source.generation.value, "evidence" -> evidence
      )
      val expected = ResolvedBokProfile("official", None, _source.datasetId, _source.sourceId,
        _source.generation, evidence)
      val valid = Record.dataAuto("profiles" -> Vector("official"), "reviewed" -> Vector(pin))
      val duplicate = Record.dataAuto("profiles" -> Vector("official"), "reviewed" -> Vector(pin, pin))
      val incomplete = Record.dataAuto("profiles" -> Vector("official"),
        "reviewed" -> Vector(Record.dataAuto("selector" -> "official")))

      When("the private configuration is decoded")
      val decoded = BokStartupBootstrapConfiguration.createC(valid)

      Then("the expected attribution remains independent and ambiguous or partial pins fail")
      decoded.TAKE.reviewed shouldBe Vector(BokProfileKey.official -> expected)
      BokStartupBootstrapConfiguration.createC(duplicate) should matchPattern { case Consequence.Failure(_) => }
      BokStartupBootstrapConfiguration.createC(incomplete) should matchPattern { case Consequence.Failure(_) => }
    }

    "reject blank unknown malformed and empty profile declarations structurally" in {
      Given("bootstrap objects with blank, unknown, non-string, missing-list, extra-field, or empty declarations")
      val invalidconfigurations = Vector(
        _configuration(ConfigurationValue.ObjectValue(Map(
          "profiles" -> ConfigurationValue.ListValue(List(ConfigurationValue.StringValue(" ")))
        ))),
        _configuration(ConfigurationValue.ObjectValue(Map(
          "profiles" -> ConfigurationValue.ListValue(List(ConfigurationValue.StringValue("preview")))
        ))),
        _configuration(ConfigurationValue.ObjectValue(Map(
          "profiles" -> ConfigurationValue.ListValue(List(ConfigurationValue.NumberValue(1)))
        ))),
        _configuration(ConfigurationValue.ObjectValue(Map.empty)),
        _configuration(ConfigurationValue.ObjectValue(Map(
          "profiles" -> ConfigurationValue.ListValue(Nil)
        ))),
        _configuration(ConfigurationValue.ObjectValue(Map(
          "profiles" -> ConfigurationValue.ListValue(List(ConfigurationValue.StringValue("official"))),
          "mode" -> ConfigurationValue.StringValue("server")
        ))),
        _configuration(ConfigurationValue.ObjectValue(Map(
          "profiles" -> ConfigurationValue.ListValue(List(ConfigurationValue.StringValue("official"))),
          "mode" -> ConfigurationValue.NullValue
        ))),
        _configuration(ConfigurationValue.ObjectValue(Map(
          "profiles" -> ConfigurationValue.ListValue(List(ConfigurationValue.StringValue("official"))),
          "mode" -> ConfigurationValue.ListValue(Nil)
        ))),
        _configuration(ConfigurationValue.ObjectValue(Map(
          "profiles" -> ConfigurationValue.ListValue(List(ConfigurationValue.StringValue("official"))),
          "mode" -> ConfigurationValue.ObjectValue(Map.empty)
        )))
      )

      When("each malformed declaration is decoded")
      val failures = invalidconfigurations.map(BokStartupBootstrapConfiguration.fromConfiguration)

      Then("every malformed shape is rejected with the existing invalid-selection appStatus")
      failures.map(_failure_projection) shouldBe Vector.fill(invalidconfigurations.size)(
        Some(BokProfileResolutionFailure.InvalidSelection -> Some(BokProfileResolutionFailure.InvalidSelection.code))
      )
    }

    "reject duplicate normalized keys and direct-nested ambiguity" in {
      Given("one duplicate ordered selector and one configuration represented at both supported paths")
      val duplicate = _configuration(ConfigurationValue.ObjectValue(Map(
        "profiles" -> ConfigurationValue.ListValue(List(
          ConfigurationValue.StringValue("project:alpha"),
          ConfigurationValue.StringValue("project:alpha")
        ))
      )))
      val direct = ConfigurationValue.ObjectValue(Map(
        "profiles" -> ConfigurationValue.ListValue(List(ConfigurationValue.StringValue("official")))
      ))
      val nested = _nested_configuration(Vector("development"))
      val ambiguous = ResolvedConfiguration(
        Configuration(Map(
          BokStartupBootstrapConfiguration.configurationKey -> direct,
          "textus" -> nested.configuration.values("textus")
        )),
        ConfigurationTrace.empty
      )

      When("both invalid configurations are decoded")
      val duplicateresult = BokStartupBootstrapConfiguration.fromConfiguration(duplicate)
      val ambiguousresult = BokStartupBootstrapConfiguration.fromConfiguration(ambiguous)

      Then("duplicates use ambiguous while dual path declarations use the same structured ambiguity taxonomy")
      _failure_projection(duplicateresult) shouldBe Some(
        BokProfileResolutionFailure.Ambiguous -> Some(BokProfileResolutionFailure.Ambiguous.code)
      )
      _failure_projection(ambiguousresult) shouldBe Some(
        BokProfileResolutionFailure.Ambiguous -> Some(BokProfileResolutionFailure.Ambiguous.code)
      )
    }

    "preserve the existing project identity failure for an unusable project selector" in {
      Given("a project selector with no usable projectId")
      val configuration = _configuration(ConfigurationValue.ObjectValue(Map(
        "profiles" -> ConfigurationValue.ListValue(List(ConfigurationValue.StringValue("project:")))
      )))

      When("the selector is normalized through BokProfileSelection")
      val result = BokStartupBootstrapConfiguration.fromConfiguration(configuration)

      Then("the decoder returns the existing project-identity-required structured failure")
      _failure_projection(result) shouldBe Some(
        BokProfileResolutionFailure.ProjectIdentityRequired ->
          Some(BokProfileResolutionFailure.ProjectIdentityRequired.code)
      )
    }
  }

  "The Phase 8 startup bootstrap acceptance" should {
    "opt the BoK component into activation while remaining inert outside Server mode" in {
      Given("a primary BoK component and a non-Server activation context containing invalid bootstrap configuration")
      val component = new BokPrimaryComponent()
      val context = ComponentActivationContext(
        new Subsystem("bok-bootstrap-non-server", configuration = _invalid_bootstrap_configuration),
        _invalid_bootstrap_configuration,
        RunMode.Command,
        Instant.now.plusSeconds(5),
        new ComponentActivationCancellation
      )

      When("the CNCF activation callback is invoked")
      val result = component.activateC(context)

      Then("the component is opted in and non-Server startup is effect-free")
      component shouldBe a[ComponentActivation]
      result should matchPattern { case Consequence.Success(_) => }
      component.startupBootstrapDiagnostics shouldBe Vector.empty
    }

    "reach the shared bootstrap boundary from the admitted Server callback without an ActionCall" in {
      Given("an admitted primary component with an explicit but unregistered Server bootstrap profile")
      val subsystem = RuntimeBindingAdmissionFixture.admit(
        new Subsystem("bok-bootstrap-server-callback", configuration = _server_bootstrap_configuration)
      )
      val component = new org.simplemodeling.textus.bok.impl.ComponentFactory()
        .create(ComponentCreate(subsystem, ComponentOrigin.Main))
        .primary
        .asInstanceOf[BokPrimaryComponent]
      subsystem.add(Vector(component))
      val context = ComponentActivationContext(
        subsystem,
        _server_bootstrap_configuration,
        RunMode.Server,
        Instant.now.plusSeconds(5),
        new ComponentActivationCancellation
      )

      When("the post-assembly Server callback obtains its component runtime context and starts bootstrap")
      val result = component.activateC(context)

      Then("the missing private binding is reported as one sanitized BoK diagnostic rather than an Action dispatch")
      result should matchPattern { case Consequence.Failure(_) => }
      component.startupBootstrapDiagnostics.map(_.profile) shouldBe Vector("official")
      component.startupBootstrapDiagnostics.map(_.category) shouldBe Vector("publication-failed")
    }

    "publish explicitly configured profiles in declaration order and remain default-off when absent" in {
      Given("one coordinator with a deterministic injected publication and an absent component bootstrap configuration")
      val component = new BokPrimaryComponent()
      val context = _context
      val configuration = ResolvedConfiguration(Configuration.empty, ConfigurationTrace.empty)
      val calls = scala.collection.mutable.ArrayBuffer.empty[String]
      val publication: (ExecutionContext, BokPrimaryComponent, BokProfileKey) => Consequence[BokKnowledgeSourceReplacementResult] =
        (_, _, key) => {
          calls += key.render
          Consequence.success(_result(key))
        }
      val coordinator = new BokStartupBootstrapCoordinator(
        new BokKnowledgeSourceReplacementService(new BokKnowledgeCatalog()),
        Some(publication)
      )

      When("the default-off callback and then an explicit ordered coordinator run")
      val defaultoff = component.activateC(ComponentActivationContext(
        new Subsystem("bok-bootstrap-default-off", configuration = configuration),
        configuration,
        RunMode.Server,
        Instant.now.plusSeconds(5),
        new ComponentActivationCancellation
      ))
      val configured = coordinator.runC(
        context,
        component,
        Vector(BokProfileKey.development, BokProfileKey.official),
        Instant.now.plusSeconds(5),
        new ComponentActivationCancellation
      )

      Then("no implicit profile is selected and configured replacement stays sequential")
      defaultoff should matchPattern { case Consequence.Success(_) => }
      configured should matchPattern { case Consequence.Success(_) => }
      calls.toVector shouldBe Vector("development", "official")
      coordinator.diagnostics.map(_.profile) shouldBe Vector("development", "official")
    }

    "stop after the first failed or non-complete configured publication" in {
      Given("one ordered coordinator whose first result is degraded")
      val component = new BokPrimaryComponent()
      val calls = scala.collection.mutable.ArrayBuffer.empty[String]
      val publication: (ExecutionContext, BokPrimaryComponent, BokProfileKey) => Consequence[BokKnowledgeSourceReplacementResult] =
        (_, _, key) => {
          calls += key.render
          Consequence.success(_result(key, state = "degraded"))
        }
      val coordinator = new BokStartupBootstrapCoordinator(
        new BokKnowledgeSourceReplacementService(new BokKnowledgeCatalog()),
        Some(publication)
      )
      val rejectedpublication: (ExecutionContext, BokPrimaryComponent, BokProfileKey) => Consequence[BokKnowledgeSourceReplacementResult] =
        (_, _, key) => Consequence.success(_result(key, admitted = Some(false)))
      val rejected = new BokStartupBootstrapCoordinator(
        new BokKnowledgeSourceReplacementService(new BokKnowledgeCatalog()),
        Some(rejectedpublication)
      )

      When("two required profiles are evaluated")
      val result = coordinator.runC(
        _context,
        component,
        Vector(BokProfileKey.official, BokProfileKey.development),
        Instant.now.plusSeconds(5),
        new ComponentActivationCancellation
      )
      val rejectedresult = rejected.runC(
        _context,
        component,
        Vector(BokProfileKey.official),
        Instant.now.plusSeconds(5),
        new ComponentActivationCancellation
      )

      Then("the structured failure prevents the later profile from starting")
      result should matchPattern { case Consequence.Failure(_) => }
      rejectedresult should matchPattern { case Consequence.Failure(_) => }
      calls.toVector shouldBe Vector("official")
      coordinator.diagnostics.map(_.category) shouldBe Vector("publication-not-complete")
      rejected.diagnostics.map(_.category) shouldBe Vector("admission-rejected")
    }

    "reject missing registry bindings and deadline or cancellation before later publication" in {
      Given("an unconfigured primary component plus terminal deadline and cancellation coordinators")
      val component = new BokPrimaryComponent()
      val service = new BokKnowledgeSourceReplacementService(new BokKnowledgeCatalog())
      val cancellation = new ComponentActivationCancellation
      cancellation.cancel()
      val cancelledcalls = scala.collection.mutable.ArrayBuffer.empty[String]
      val cancelledpublication: (ExecutionContext, BokPrimaryComponent, BokProfileKey) => Consequence[BokKnowledgeSourceReplacementResult] =
        (_, _, key) => {
          cancelledcalls += key.render
          Consequence.success(_result(key))
        }
      val expiredcalls = scala.collection.mutable.ArrayBuffer.empty[String]
      val expiredpublication: (ExecutionContext, BokPrimaryComponent, BokProfileKey) => Consequence[BokKnowledgeSourceReplacementResult] =
        (_, _, key) => {
          expiredcalls += key.render
          Consequence.success(_result(key))
        }
      val postpublicationcancellation = new ComponentActivationCancellation
      val postpublicationcalls = scala.collection.mutable.ArrayBuffer.empty[String]
      val postpublicationfunction: (ExecutionContext, BokPrimaryComponent, BokProfileKey) => Consequence[BokKnowledgeSourceReplacementResult] =
        (_, _, key) => {
          postpublicationcalls += key.render
          postpublicationcancellation.cancel()
          Consequence.success(_result(key))
        }
      val cancelledcoordinator = new BokStartupBootstrapCoordinator(
        service,
        Some(cancelledpublication)
      )
      val expiredcoordinator = new BokStartupBootstrapCoordinator(
        service,
        Some(expiredpublication)
      )
      val postpublicationcoordinator = new BokStartupBootstrapCoordinator(
        service,
        Some(postpublicationfunction)
      )

      When("startup attempts use an absent registry or terminal activation state")
      val missing = service.replaceBootstrap(component, _context, BokProfileKey.official)
      val cancelled = cancelledcoordinator.runC(
        _context,
        component,
        Vector(BokProfileKey.official, BokProfileKey.development),
        Instant.now.plusSeconds(5),
        cancellation
      )
      val expired = expiredcoordinator.runC(
        _context,
        component,
        Vector(BokProfileKey.official, BokProfileKey.development),
        Instant.now.minusSeconds(1),
        new ComponentActivationCancellation
      )
      val postpublication = postpublicationcoordinator.runC(
        _context,
        component,
        Vector(BokProfileKey.official, BokProfileKey.development),
        Instant.now.plusSeconds(5),
        postpublicationcancellation
      )

      Then("each condition is a safe failure before a later profile can start")
      missing should matchPattern { case Consequence.Failure(_) => }
      cancelled should matchPattern { case Consequence.Failure(_) => }
      expired should matchPattern { case Consequence.Failure(_) => }
      postpublication should matchPattern { case Consequence.Failure(_) => }
      cancelledcalls.toVector shouldBe Vector.empty
      expiredcalls.toVector shouldBe Vector.empty
      postpublicationcalls.toVector shouldBe Vector("official")
    }

    "retain bounded safe diagnostics for deterministic repeated replacement" in {
      Given("two identical complete publication outcomes backed by a private-looking source locator")
      val component = new BokPrimaryComponent()
      val calls = scala.collection.mutable.ArrayBuffer.empty[String]
      val publication: (ExecutionContext, BokPrimaryComponent, BokProfileKey) => Consequence[BokKnowledgeSourceReplacementResult] =
        (_, _, key) => {
          calls += key.render
          Consequence.success(_result(key))
        }
      val coordinator = new BokStartupBootstrapCoordinator(
        new BokKnowledgeSourceReplacementService(new BokKnowledgeCatalog()),
        Some(publication)
      )

      When("the same configured key is replaced twice")
      val first = coordinator.runC(
        _context,
        component,
        Vector(BokProfileKey.official),
        Instant.now.plusSeconds(5),
        new ComponentActivationCancellation
      )
      val second = coordinator.runC(
        _context,
        component,
        Vector(BokProfileKey.official),
        Instant.now.plusSeconds(5),
        new ComponentActivationCancellation
      )

      Then("both outcomes are complete and diagnostics contain identities and counts but not the locator")
      first should matchPattern { case Consequence.Success(_) => }
      second should matchPattern { case Consequence.Success(_) => }
      calls.toVector shouldBe Vector("official", "official")
      coordinator.diagnostics.foreach { diagnostic =>
        diagnostic.status shouldBe "complete"
        diagnostic.datasetId shouldBe Some("bootstrap-dataset")
        diagnostic.sourceId shouldBe Some("bootstrap-source")
        diagnostic.generation shouldBe Some("bootstrap-generation")
        diagnostic.toString should not include "private-resource"
        diagnostic.toString should not include "credential"
      }
    }

    "activate a fresh component with the configured reviewed pin" in {
      Given("a fresh component, configured binding, reviewed pin and isolated source resources")
      val evidence = BokEvidence(BokEvidenceUri("urn:textus:bok:reviewed"), _source.sourceId,
        Some(BokSourceVersion(_source.generation.value)), None, None)
      val binding = BokProfileBinding.official(_source, evidence).TAKE
      val catalog = new BokKnowledgeCatalog()
      val context = _context_with(_resources_with_draft)
      val component = new BokPrimaryComponent(catalog, None, Some(context))
      component.configureProfileRegistry(Some(BokProfileRegistryConfiguration(Vector(binding)))).TAKE
      val expected = ResolvedBokProfile("official", None, _source.datasetId, _source.sourceId,
        _source.generation, evidence)
      val configuration = _reviewed_configuration(_source.generation.value)
      val activation = ComponentActivationContext(new Subsystem("reviewed-activation", configuration = configuration),
        configuration, RunMode.Server, Instant.now.plusSeconds(5), new ComponentActivationCancellation)
      val draft = _source.copy(generation = BokSourceGeneration("draft-generation"),
        resource = BokResourceReference("urn:textus:bok:draft-resource"))

      When("the normal Server activation callback decodes and reopens the selected source")
      val result = component.activateC(activation)

      Then("the registry and attributed catalog expose the same reconstructed edition")
      result should matchPattern { case Consequence.Success(_) => }
      component.resolveProfile(BokProfileSelection.official, BokProfileCompatibilityFilter(),
        BokProfileAuthorization.allow(BokProfileKey.official)).TAKE shouldBe expected
      catalog.explainTerm(expected, "Bootstrap").result should not be empty
      catalog.residentAttribution(_source.sourceId.value, _source.datasetId.value) shouldBe Some(expected)

      When("a later draft is independently loaded without changing the reviewed selection")
      val draftsource = BokSourceReader.read(context, draft).TAKE

      Then("the draft exists but is not part of the selected view")
      draftsource.terms.map(_.title.value) should contain ("Draft")
      catalog.explainTerm(expected, "Draft").result shouldBe empty
      catalog.explainTerm(expected, "Bootstrap").result should not be empty

      When("a later activation supplies a different expected generation")
      val mismatch = _reviewed_configuration("other-generation")
      val refused = component.activateC(ComponentActivationContext(
        new Subsystem("reviewed-mismatch", configuration = mismatch), mismatch, RunMode.Server,
        Instant.now.plusSeconds(5), new ComponentActivationCancellation))

      Then("the warm registry and catalog remain on the accepted edition")
      refused should matchPattern { case Consequence.Failure(_) => }
      component.resolveProfile(BokProfileSelection.official, BokProfileCompatibilityFilter(),
        BokProfileAuthorization.allow(BokProfileKey.official)).TAKE shouldBe expected
      catalog.explainTerm(expected, "Bootstrap").result should not be empty

      When("a fresh component activates with the same pin but no source resource")
      val emptycontext = _context_with(Map.empty)
      val coldcatalog = new BokKnowledgeCatalog()
      val cold = new BokPrimaryComponent(coldcatalog, None, Some(emptycontext))
      cold.configureProfileRegistry(Some(BokProfileRegistryConfiguration(Vector(binding)))).TAKE
      val missing = cold.activateC(ComponentActivationContext(
        new Subsystem("reviewed-missing", configuration = configuration), configuration, RunMode.Server,
        Instant.now.plusSeconds(5), new ComponentActivationCancellation))

      Then("the cold failure exposes no registry or catalog selection")
      missing should matchPattern { case Consequence.Failure(_) => }
      coldcatalog.residentScopes shouldBe empty
      cold.resolveProfile(BokProfileSelection.official, BokProfileCompatibilityFilter(),
        BokProfileAuthorization.allow(BokProfileKey.official)) should matchPattern { case Consequence.Failure(_) => }
    }

    "reject independently mismatched reviewed pins before publication" in {
      Given("a configured binding, reconstructed source, and independently supplied reviewed selection")
      val evidence = BokEvidence(BokEvidenceUri("urn:textus:bok:reviewed"), _source.sourceId,
        Some(BokSourceVersion(_source.generation.value)), None, None)
      val binding = BokProfileBinding.official(_source, evidence).TAKE
      val catalog = new BokKnowledgeCatalog()
      val component = new BokPrimaryComponent(catalog)
      component.configureProfileRegistry(Some(BokProfileRegistryConfiguration(Vector(binding)))).TAKE
      val expected = ResolvedBokProfile("official", None, _source.datasetId, _source.sourceId,
        _source.generation, evidence)
      val variants = Vector(
        expected.copy(resolvedProfile = "development"),
        expected.copy(projectId = Some("other")),
        expected.copy(sourceId = BokSourceId("other")),
        expected.copy(datasetId = BokDatasetId("other")),
        expected.copy(generation = BokSourceGeneration("other")),
        expected.copy(evidence = evidence.copy(sourceVersion = Some(BokSourceVersion("other")))),
        expected.copy(evidence = evidence.copy(uri = BokEvidenceUri("urn:textus:bok:other"))),
        expected.copy(evidence = evidence.copy(sourceId = BokSourceId("other"))),
        expected.copy(evidence = evidence.copy(observedAt = Some(BokObservedAt("2026-01-01T00:00:00Z")))),
        expected.copy(evidence = evidence.copy(freshness = Some(BokFreshness("other"))))
      )
      val service = new BokKnowledgeSourceReplacementService(catalog)

      When("each independent pin field is changed before a bootstrap replacement")
      val rejected = variants.map(x => service.replaceBootstrap(component, _context, BokProfileKey.official, Some(x)))

      Then("each candidate fails without publishing either view")
      rejected.foreach(_ should matchPattern { case Consequence.Failure(_) => })
      catalog.residentScopes shouldBe empty
      component.resolveProfile(BokProfileSelection.official, BokProfileCompatibilityFilter(),
        BokProfileAuthorization.allow(BokProfileKey.official)) should matchPattern { case Consequence.Failure(_) => }

      When("the original pin is used")
      val accepted = service.replaceBootstrap(component, _context, BokProfileKey.official, Some(expected))

      Then("the registry and catalog agree on the reviewed attribution")
      accepted should matchPattern { case Consequence.Success(_) => }
      component.resolveProfile(BokProfileSelection.official, BokProfileCompatibilityFilter(),
        BokProfileAuthorization.allow(BokProfileKey.official)).TAKE shouldBe expected
      catalog.residentAttribution(_source.sourceId.value, _source.datasetId.value) shouldBe Some(expected)
    }

    "preserve both component views when the catalog refuses prepared data" in {
      Given("an accepted reviewed view and a prepared replacement for the same source")
      val evidence = BokEvidence(BokEvidenceUri("urn:textus:bok:reviewed"), _source.sourceId,
        Some(BokSourceVersion(_source.generation.value)), None, None)
      val binding = BokProfileBinding.official(_source, evidence).TAKE
      val catalog = new BokKnowledgeCatalog()
      val component = new BokPrimaryComponent(catalog)
      component.configureProfileRegistry(Some(BokProfileRegistryConfiguration(Vector(binding)))).TAKE
      val expected = ResolvedBokProfile("official", None, _source.datasetId, _source.sourceId,
        _source.generation, evidence)
      val service = new BokKnowledgeSourceReplacementService(catalog)
      service.replaceBootstrap(component, _context, BokProfileKey.official, Some(expected)).TAKE
      val before = catalog.explainTerm(expected, "Bootstrap")
      val normalized = BokSourceReader.read(_context, _source).TAKE
      val prepared = component.prepareReplacement(Some(BokProfileKey.official), normalized, Some(expected)).TAKE
      val publication = BokFederationPublication("complete", Record.empty)
      val conflicting = normalized.copy(source = normalized.source.copy(generation = BokSourceGeneration("other")))

      When("the catalog checks data inconsistent with the prepared attribution")
      val rejected = component.commitReplacement(prepared, publication, conflicting)

      Then("the original registry and catalog remain unchanged")
      rejected should matchPattern { case Consequence.Failure(_) => }
      component.resolveProfile(BokProfileSelection.official, BokProfileCompatibilityFilter(),
        BokProfileAuthorization.allow(BokProfileKey.official)).TAKE shouldBe expected
      catalog.explainTerm(expected, "Bootstrap") shouldBe before
      catalog.residentAttribution(_source.sourceId.value, _source.datasetId.value) shouldBe Some(expected)

      When("the same prepared attribution is committed with its matching data")
      val accepted = component.commitReplacement(prepared, publication, normalized)

      Then("both views continue to agree")
      accepted.TAKE.attribution shouldBe Some(expected)
      component.resolveProfile(BokProfileSelection.official, BokProfileCompatibilityFilter(),
        BokProfileAuthorization.allow(BokProfileKey.official)).TAKE shouldBe expected
      catalog.explainTerm(expected, "Bootstrap") shouldBe before
    }

    "preserve the registry on refused and stale prepared replacements" in {
      Given("a prepared reviewed candidate and a registry with no accepted generation")
      val evidence = BokEvidence(BokEvidenceUri("urn:textus:bok:reviewed"), _source.sourceId,
        Some(BokSourceVersion(_source.generation.value)), None, None)
      val registry = BokProfileRegistry.create(BokProfileRegistryConfiguration(Vector(
        BokProfileBinding.official(_source, evidence).TAKE
      ))).TAKE
      val normalized = BokSourceReader.read(_context, _source).TAKE
      val expected = ResolvedBokProfile("official", None, _source.datasetId, _source.sourceId,
        _source.generation, evidence)
      val publication = BokFederationPublication("complete", Record.empty)
      val first = registry.prepareAdmission(BokProfileKey.official, normalized, Some(expected)).TAKE
      val stale = registry.prepareAdmission(BokProfileKey.official, normalized, Some(expected)).TAKE

      When("the catalog callback refuses the first prepared candidate")
      val refusal = registry.commitPrepared(first, publication)(false)

      Then("the profile remains unavailable")
      refusal should matchPattern { case Consequence.Failure(_) => }
      registry.resolve(BokProfileSelection.official, BokProfileCompatibilityFilter(),
        BokProfileAuthorization.allow(BokProfileKey.official)) should matchPattern { case Consequence.Failure(_) => }

      When("a valid callback commits and an older candidate tries to replace it")
      registry.commitPrepared(first, publication)(true) should matchPattern { case Consequence.Success(_) => }
      var called = false
      val rejected = registry.commitPrepared(stale, publication) { called = true; true }

      Then("the stale callback is not run and the accepted attribution remains")
      rejected should matchPattern { case Consequence.Failure(_) => }
      called shouldBe false
      registry.resolve(BokProfileSelection.official, BokProfileCompatibilityFilter(),
        BokProfileAuthorization.allow(BokProfileKey.official)).TAKE shouldBe expected

      When("a fresh prepared replacement is incomplete or its catalog callback refuses")
      val warm = registry.prepareAdmission(BokProfileKey.official, normalized, Some(expected)).TAKE
      val incomplete = registry.commitPrepared(warm, BokFederationPublication("failed", Record.empty))(true)
      val warmrefusal = registry.commitPrepared(warm, publication)(false)

      Then("neither changes the accepted registry selection")
      incomplete.TAKE.admitted shouldBe false
      warmrefusal should matchPattern { case Consequence.Failure(_) => }
      registry.resolve(BokProfileSelection.official, BokProfileCompatibilityFilter(),
        BokProfileAuthorization.allow(BokProfileKey.official)).TAKE shouldBe expected
    }

    "reconstruct attributable reads in a fresh catalog from the reviewed source" in {
      Given("a reviewed source and an independently retained profile attribution")
      val selection = ResolvedBokProfile(
        "official", None, _source.datasetId, _source.sourceId, _source.generation,
        BokEvidence(BokEvidenceUri("urn:textus:bok:selection:reviewed"), _source.sourceId, None, None, None)
      )
      val publication = BokFederationPublication("complete", Record.empty)
      val admission = BokProfileAdmission(admitted = true, attribution = Some(selection))
      val baseline = new BokKnowledgeCatalog()
      val first = BokSourceReader.read(_context, _source).TAKE
      new BokKnowledgeSourceReplacementService(baseline).commitIfAdmitted(admission, publication, first) shouldBe true
      val before = baseline.explainTerm(selection, "Bootstrap")
      val fresh = new BokKnowledgeCatalog()

      When("the same source is read again into an initially empty catalog")
      fresh.selectedTopology(_source.sourceId.value, _source.datasetId.value) shouldBe None
      val rebuilt = BokSourceReader.read(_context, _source).TAKE
      val committed = new BokKnowledgeSourceReplacementService(fresh).commitIfAdmitted(admission, publication, rebuilt)
      val after = fresh.explainTerm(selection, "Bootstrap")

      Then("the reconstructed result retains selection and source evidence")
      committed shouldBe true
      after shouldBe before
      after.status.value shouldBe "matched"
      after.result.get.term.evidence.sourceId shouldBe _source.sourceId
      fresh.residentAttribution(_source.sourceId.value, _source.datasetId.value) shouldBe Some(selection)
    }

    "keep warm and cold catalogs unchanged when reconstruction cannot read its source" in {
      Given("a complete reviewed resident and a fresh catalog")
      val selection = ResolvedBokProfile(
        "official", None, _source.datasetId, _source.sourceId, _source.generation,
        BokEvidence(BokEvidenceUri("urn:textus:bok:selection:reviewed"), _source.sourceId, None, None, None)
      )
      val warm = new BokKnowledgeCatalog()
      val cold = new BokKnowledgeCatalog()
      val source = BokSourceReader.read(_context, _source).TAKE
      new BokKnowledgeSourceReplacementService(warm).commitIfAdmitted(
        BokProfileAdmission(true, Some(selection)), BokFederationPublication("complete", Record.empty), source
      ) shouldBe true
      val before = warm.explainTerm(selection, "Bootstrap")
      val emptyprovider = new InMemoryTextusUrnResourceProvider("bok", Map.empty[String, String])
      val resources = ResourceAccessTestProfile(textusUrnProviders = Vector(emptyprovider)).resourceAccess
      val context = ExecutionContext.withResourceAccess(ExecutionContext.create(), resources)

      When("the reviewed source is missing on reopen")
      val result = BokSourceReader.read(context, _source)

      Then("the failure does not replace the warm view or populate the cold catalog")
      result should matchPattern { case Consequence.Failure(_) => }
      warm.explainTerm(selection, "Bootstrap") shouldBe before
      cold.selectedTopology(_source.sourceId.value, _source.datasetId.value) shouldBe None
    }

    "exclude protected mutation from the MCP-ready operation set" in {
      Given("the activated primary component")
      val component = new BokPrimaryComponent()

      When("its MCP operation inventory is projected")
      val operations = component.mcpReadyOperations

      Then("bootstrap has not added replaceKnowledgeSource to MCP")
      operations should not contain "BokRetrieval.replaceKnowledgeSource"
      operations should contain ("BokRetrieval.searchTerms")
    }

  }

  private def _context: ExecutionContext = _context_with(_resources)

  private def _context_with(values: Map[String, String]): ExecutionContext = {
    val provider = new InMemoryTextusUrnResourceProvider("bok", values)
    val resources = ResourceAccessTestProfile(textusUrnProviders = Vector(provider)).resourceAccess
    ExecutionContext.withResourceAccess(ExecutionContext.create(), resources)
  }

  private def _result(
    key: BokProfileKey,
    state: String = "complete",
    admitted: Option[Boolean] = None
  ): BokKnowledgeSourceReplacementResult = {
    val normalized = BokSourceReader.read(_context, _source).TAKE
    BokKnowledgeSourceReplacementResult(
      Some(key),
      normalized,
      BokFederationPublication(state, Record.empty),
      BokProfileAdmission(admitted = admitted.getOrElse(state == "complete"), attribution = None)
    )
  }

  private def _source: BokKnowledgeSource =
    BokKnowledgeSource(
      BokSourceId("bootstrap-source"),
      BokDatasetId("bootstrap-dataset"),
      BokSourceGeneration("bootstrap-generation"),
      BokResourceReference("urn:textus:bok:private-resource")
    )

  private val _resources = Map(
    "private-resource/metadata/cncf/knowledge-source.json" ->
      """{"schemaVersion":"cncf.knowledge-source.v1","resources":[{"kind":"glossary-terms","href":"metadata/glossary/terms.json"}]}""",
    "private-resource/metadata/glossary/terms.json" ->
      """{"terms":[{"id":"bootstrap:term","title":"Bootstrap","definition_text":"Bounded startup term.","term_type":"concept"}]}"""
  )

  private val _resources_with_draft = _resources ++ Map(
    "draft-resource/metadata/cncf/knowledge-source.json" ->
      """{"schemaVersion":"cncf.knowledge-source.v1","resources":[{"kind":"glossary-terms","href":"metadata/glossary/terms.json"}]}""",
    "draft-resource/metadata/glossary/terms.json" ->
      """{"terms":[{"id":"draft:term","title":"Draft","definition_text":"Unreviewed draft.","term_type":"concept"}]}"""
  )

  private val _invalid_bootstrap_configuration: ResolvedConfiguration =
    _configuration(ConfigurationValue.StringValue("not-an-object"))

  private val _server_bootstrap_configuration: ResolvedConfiguration = {
    val bootstrap = ConfigurationValue.ObjectValue(Map(
      "profiles" -> ConfigurationValue.ListValue(List(ConfigurationValue.StringValue("official")))
    ))
    val bok = ConfigurationValue.ObjectValue(Map(
      "bootstrap" -> bootstrap
    ))
    ResolvedConfiguration(
      Configuration(Map("textus" -> ConfigurationValue.ObjectValue(Map("bok" -> bok)))),
      ConfigurationTrace.empty
    )
  }

  private def _reviewed_configuration(generation: String): ResolvedConfiguration = {
    val evidence = ConfigurationValue.ObjectValue(Map(
      "uri" -> ConfigurationValue.StringValue("urn:textus:bok:reviewed"),
      "sourceId" -> ConfigurationValue.StringValue(_source.sourceId.value),
      "sourceVersion" -> ConfigurationValue.StringValue(generation)
    ))
    val pin = ConfigurationValue.ObjectValue(Map(
      "selector" -> ConfigurationValue.StringValue("official"),
      "profile" -> ConfigurationValue.StringValue("official"),
      "sourceId" -> ConfigurationValue.StringValue(_source.sourceId.value),
      "datasetId" -> ConfigurationValue.StringValue(_source.datasetId.value),
      "generation" -> ConfigurationValue.StringValue(generation),
      "sourceVersion" -> ConfigurationValue.StringValue(generation),
      "evidence" -> evidence
    ))
    _configuration(ConfigurationValue.ObjectValue(Map(
      "profiles" -> ConfigurationValue.ListValue(List(ConfigurationValue.StringValue("official"))),
      "reviewed" -> ConfigurationValue.ListValue(List(pin))
    )))
  }

  private def _configuration(value: ConfigurationValue): ResolvedConfiguration =
    ResolvedConfiguration(
      Configuration(Map(BokStartupBootstrapConfiguration.configurationKey -> value)),
      ConfigurationTrace.empty
    )

  private def _nested_configuration(selectors: Vector[String]): ResolvedConfiguration = {
    val bootstrap = ConfigurationValue.ObjectValue(Map(
      "profiles" -> ConfigurationValue.ListValue(selectors.toList.map(ConfigurationValue.StringValue.apply))
    ))
    val textus = ConfigurationValue.ObjectValue(Map(
      "bok" -> ConfigurationValue.ObjectValue(Map("bootstrap" -> bootstrap))
    ))
    ResolvedConfiguration(Configuration(Map("textus" -> textus)), ConfigurationTrace.empty)
  }

  private def _failure_projection(
    result: Consequence[?]
  ): Option[(BokProfileResolutionFailure, Option[String])] =
    result match {
      case Consequence.Failure(conclusion) =>
        BokProfileResolutionFailure.from(conclusion).map(_ -> conclusion.status.appStatus)
      case Consequence.Success(_) => None
    }
}
