import org.goldenport.cozy.CozyPlugin.autoImport._
import org.goldenport.cozy.CozyProjectIdentityEvidence
import sbt.Keys.*

lazy val projectIdentityEvidence = settingKey[CozyProjectIdentityEvidence]("Admitted project.yaml component identity evidence")
lazy val testAdmission = taskKey[Unit]("Run the BoK catalog admission checks")
lazy val admissionEventCollector = settingKey[AdmissionEventReport.Collector]("Collect admission test results")

lazy val cncfSourceRoot = sys.env.get("TEXTUS_BOK_CNCF_SOURCE_ROOT").map { value =>
  val directory = file(value)
  require(value.nonEmpty && directory.isAbsolute && (directory / "build.sbt").isFile,
    "TEXTUS_BOK_CNCF_SOURCE_ROOT must name an absolute CNCF checkout containing build.sbt")
  directory.getCanonicalFile
}

lazy val root = {
  val bok = Project("root", file("."))
  .in(file("."))
  .enablePlugins(org.goldenport.cozy.CozyPlugin)
  .settings(
    projectIdentityEvidence := ProjectYamlBuild.admitted(cozyProjectMetadata.value, scalaBinaryVersion.value),
    organization := ProjectYamlBuild.organization(projectIdentityEvidence.value),
    moduleName := ProjectYamlBuild.moduleName(projectIdentityEvidence.value),
    name := moduleName.value,
    version := ProjectYamlBuild.version(projectIdentityEvidence.value),
    scalaVersion := ProjectYamlBuild.requiredValue(cozyProjectMetadata.value, "build.scalaVersion"),
    useCoursier := false,
    Test / parallelExecution := false,
    admissionEventCollector := new AdmissionEventReport.Collector,
    Test / testOnly / testOptions += Tests.Listeners(Seq(admissionEventCollector.value)),
    testAdmission := Def.taskDyn {
      val selections = Vector(
        "org.simplemodeling.textus.bok.BokKnowledgeCatalogSpec" -> Vector(
          "BoK knowledge catalog should selected map projection which project complete selected topology with resolved-generation attribution",
          "BoK knowledge catalog should resident source-qualified scopes which retain independent attributed generations and replace only one scope"
        ),
        "org.simplemodeling.textus.bok.BokProfileRegistrySpec" -> Vector(
          "The private BoK profile registry should load configured sources and admit complete generations which resolve every configured catalog member atomically in deterministic source scope order"
        )
      )
      val selected = selections.flatMap { case (suite, tests) => tests.map(suite -> _) }
      val collector = admissionEventCollector.value
      val log = streams.value.log
      val runs = selections.map { case (suite, tests) =>
        val selectors = tests.map(name => " -t \"" + name + "\"").mkString
        (Test / testOnly).toTask(s" $suite --$selectors")
      }
      collector.begin()
      val report = Def.task { collector.complete(selected, log) }
      Def.sequential(runs :+ report).andFinally(collector.reset())
    }.value,

    resolvers += Resolver.defaultLocal,
    resolvers += Resolver.file("Local Ivy", file(Path.userHome.absolutePath + "/.ivy2/local"))(Resolver.ivyStylePatterns),
    resolvers += "Local Maven Repository" at ("file://" + Path.userHome.absolutePath + "/.m2/repository"),
    resolvers += "SimpleModeling.org" at "https://www.simplemodeling.org/repository/maven",
    libraryDependencies ++= ProjectYamlBuild.dependencies(cozyProjectMetadata.value),
    dependencyOverrides +=
      "org.goldenport" %% "goldenport-cncf" %
        ProjectYamlBuild.dependencyVersion(
          cozyProjectMetadata.value,
          "org.goldenport",
          "goldenport-cncf"
        ),

    cozyGeneratorBackend := "cozy",
    cozyTargetDir := (Compile / sourceManaged).value / "scala",
    cozyCarDependencies ++= Seq(
      CarDependency("org.simplemodeling.textus", "SemanticIntegrationEngine", "0.2.0"),
      CarDependency("org.simplemodeling.textus", "Scraper", "0.1.4")
    ),
    Test / unmanagedJars ++= {
      val runtimeJars = cozyResolvedCarRuntimeJars.value
      // The federation fixture implements the Scraper binding used by SIE.
      val scraperApi = runtimeJars.filter(_.getName == "main.jar")
        .map(_.getParentFile.getParentFile / "spi" / "textus-scraper-api.jar")
        .find(_.isFile)
        .getOrElse(sys.error("The published Scraper CAR is missing its component API JAR"))
      (runtimeJars :+ scraperApi).map(Attributed.blank)
    },
    cozyDelegateProjectDir := None,
    cozyDelegateCommand := Seq(
      "cozy",
      "--runtime",
      ProjectYamlBuild.requiredValue(cozyProjectMetadata.value, "build.cozyVersion")
    ),
    cozyGenerationVersionOverrides += "generation.versions.cncf" -> ProjectYamlBuild.dependencyVersion(
      cozyProjectMetadata.value,
      "org.goldenport",
      "goldenport-cncf"
    ),
    cozyCarName := ProjectYamlBuild.carBaseName(projectIdentityEvidence.value),
    cozyManifestMetadata ++=
      cozyProjectMetadata.value.mapUnder("packaging.car.manifest_metadata") ++
        ProjectYamlBuild.manifestMetadata(projectIdentityEvidence.value)
  )

  cncfSourceRoot match {
    case None => bok
    case Some(sourceroot) =>
      val cncf = RootProject(sourceroot.toURI)
      bok.dependsOn(cncf % "compile->compile;test->compile").settings(
        cncf / Compile / exportJars := true,
        // Keep SemanticDB metadata under the target for this external source root.
        cncf / Compile / scalacOptions ++= Seq("-sourceroot", sourceroot.getAbsolutePath),
        libraryDependencies ~= (_.filterNot(module =>
          module.organization == "org.goldenport" &&
            Set("goldenport-cncf", "goldenport-cncf_3").contains(module.name)
        ).map(_.exclude("org.goldenport", "goldenport-cncf_3"))),
        dependencyOverrides ~= (_.filterNot(module =>
          module.organization == "org.goldenport" &&
            Set("goldenport-cncf", "goldenport-cncf_3").contains(module.name)
        )),
        // Cozy reads the runtime descriptor from update.allFiles, not the
        // inter-project classpath. Supply the actual source-built artifact.
        Compile / update := {
          val report = (Compile / update).value
          val jar = (cncf / Compile / packageBin).value
          val producedartifact = (cncf / Compile / packageBin / artifact).value
          val module = (cncf / projectID).value
            .withName("goldenport-cncf_" + (cncf / scalaBinaryVersion).value)
            .withCrossVersion(CrossVersion.disabled)
          val contribution = sbt.librarymanagement.ModuleReport(module, Vector(producedartifact -> jar), Vector.empty)
          report.withConfigurations(report.configurations.map { configuration =>
            if (configuration.configuration.name == "compile")
              configuration.withModules(configuration.modules :+ contribution)
            else configuration
          })
        }
      )
  }
}
