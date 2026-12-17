// Publishing shared by all artifacts: the POM fields Maven Central requires, signing and the target repository.
// Each project creates its publication and sets name, description and licenses itself. All artifacts go to one local
// Maven repository; scripts/publish_to_central.py uploads it to Maven Central as a single deployment.

apply(plugin = "maven-publish")
apply(plugin = "signing")

val repositoryUrl = "https://github.com/ppuetsch/ksp-jsr269"

configure<PublishingExtension> {
    publications.withType<MavenPublication>().configureEach {
        pom {
            url.set(repositoryUrl)
            developers {
                developer {
                    id.set("ppuetsch")
                    name.set("Philip Puetsch")
                    url.set("https://github.com/ppuetsch")
                }
            }
            scm {
                url.set(repositoryUrl)
                connection.set("scm:git:$repositoryUrl.git")
                developerConnection.set("scm:git:ssh://git@github.com/ppuetsch/ksp-jsr269.git")
            }
        }
    }
    repositories {
        maven {
            name = "CentralBundle"
            url = uri(rootProject.layout.buildDirectory.dir("central-bundle"))
        }
        // where the Gradle plugin's functional tests find the bridge
        maven {
            name = "PluginTest"
            url = uri(rootProject.layout.buildDirectory.dir("plugin-test-repository"))
        }
    }
}

configure<SigningExtension> {
    val signingKey = providers.environmentVariable("SIGNING_KEY").orNull?.takeIf(String::isNotBlank)
    val signingPassword = providers.environmentVariable("SIGNING_PASSWORD").orNull
    isRequired = false
    if (signingKey != null) {
        useInMemoryPgpKeys(signingKey, signingPassword)
        sign(the<PublishingExtension>().publications)
    }
}
