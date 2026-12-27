# CNCF Source Build Contract

## Selection

Without `TEXTUS_BOK_CNCF_SOURCE_ROOT`, BoK resolves the CNCF dependency and
override declared by `project.yaml` through the existing Ivy/Maven resolvers.
With the variable set, its value must be an absolute CNCF checkout directory
containing `build.sbt`. Empty, relative or missing inputs fail build loading;
they never fall back to a repository artifact.

The selected checkout, not a Git branch name or a published SNAPSHOT, supplies
CNCF. The caller is responsible for selecting the checkout's branch. Changing
the environment requires a new SBT process; selecting another branch requires
reloading the build.

The selected checkout must produce the declared CNCF compile coordinate and
use the declared `build.scalaVersion`. BoK generation uses `build.cozyVersion`.
The current baseline is CNCF `0.5.11-SNAPSHOT`, Scala `3.3.8`, and Cozy `0.3.6`,
as declared in [project.yaml](../../project.yaml).

## Build Design

Connect the selected build's root through SBT `RootProject` and `dependsOn`.
BoK compile and test configurations consume CNCF's Compile configuration.
Export CNCF's Compile product as a JAR, including its resources, so the existing
runtime-classpath and CAR tooling can observe the source-built product.
Bind CNCF's Compile source root to the canonical selected checkout so SemanticDB
generation remains contained in CNCF's target output.
Cozy's generator extracts the runtime descriptor from `Compile / update`'s
`allFiles`, which does not include inter-project products by itself. Augment
that task's Compile configuration with the actual source-built JAR and its
producer's module/artifact metadata. Preserve the other configuration reports.
This is a source-product adapter, not repository publication or a fabricated
validation receipt.

In source mode, remove only BoK's CNCF library dependency and override, and
exclude `org.goldenport:goldenport-cncf_3` from its remaining library dependency
edges. Other libraries retain their coordinates, configurations and resolvers.
Do not publish or overwrite any Ivy/Maven artifact. `project.yaml` stays the
normal published dependency contract and generation version input.

CAR packaging policy is unchanged: CNCF remains a runtime-provided framework,
and SIE remains a separate component. The switch changes build/test classpaths;
it neither deploys a runtime nor makes an existing managed server use the
selected checkout. Development launches must use the newly exported runtime
classpath. Public publication and component-contributed knowledge integration
are outside this switch.

## Verification

Given no selection, when SBT loads the build, then the configured CNCF module
dependency and override remain present.

Given an explicit checkout, when SBT compiles and tests BoK, then its classpath
contains the checkout's exported Compile JAR and no resolved CNCF Ivy/Maven
JAR. Both the exported runtime classpath and packaged CAR must retain their
existing dependency boundaries.

Given BoK's separate working directory, when source-mode compilation generates
SemanticDB metadata, then the metadata is below CNCF's target directory and no
`.semanticdb` files are emitted alongside source files.

Given an invalid selection, when SBT loads the build, then it fails with a
selection error rather than silently using the default CNCF artifact.
