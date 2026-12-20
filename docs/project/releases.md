# Releases and verification

ksp-jsr269 is published to Maven Central as `io.github.ppuetsch:ksp-jsr269`, with the Gradle plugin
`io.github.ppuetsch.ksp-jsr269` (artifact `ksp-jsr269-gradle-plugin` and its plugin marker), which the Gradle Plugin
Portal resolves from Central.

The [GitHub releases](https://github.com/ppuetsch/ksp-jsr269/releases) list the changes of each version.

## Dependencies

The bridge has one runtime dependency, `org.jetbrains:annotations`, which KSP puts on the processor classpath with it.
It does not reach the project's compile or runtime classpath. KSP itself and the Kotlin standard library are provided
by KSP at run time.

## Verifying a release

Each release carries the jars, their PGP signatures, a CycloneDX SBOM and the public key `signing-key.asc`
(fingerprint `722B D94C 9020 23D6 9FB4 E3F3 241E B0F2 28BB B454`), plus a GitHub build provenance attestation:

```bash
gpg --import signing-key.asc
gpg --verify ksp-jsr269-0.5.0.jar.asc ksp-jsr269-0.5.0.jar
gh attestation verify ksp-jsr269-0.5.0.jar --repo ppuetsch/ksp-jsr269
```

## How a release is made

The version is set in `build.gradle.kts` and merged; a tag `v<version>` then starts the release workflow, which builds
and tests, signs the artifacts, uploads them to Maven Central and creates the GitHub release. Central publishes only
after a maintainer confirms the validated deployment, because a version on Central can never be changed or removed.

## Supply chain

- Every dependency of the build is locked (`*.lockfile`) and checked against its SHA-256 in
  `gradle/verification-metadata.xml`.
- GitHub Actions are pinned to commit SHAs; the documentation build's Python packages to hashes.
- CI runs CodeQL, OpenSSF Scorecard, the OWASP dependency check and SonarCloud; findings go to GitHub code scanning.
