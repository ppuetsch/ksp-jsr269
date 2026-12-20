#!/usr/bin/env bash
# Builds the documentation on Read the Docs: the MkDocs site from docs/, with the Javadoc below api/. Its build images
# have no Java, so a fixed Temurin JDK is downloaded and verified against its checksum before it is unpacked; the
# Python packages are installed only with the hashes in docs/requirements.txt.
set -euo pipefail

readonly JDK_URL="https://github.com/adoptium/temurin25-binaries/releases/download/jdk-25.0.5%2B8/OpenJDK25U-jdk_x64_linux_hotspot_25.0.5_8.tar.gz"
readonly JDK_SHA256="68982529869257d0ee6b824ec5aa270ff8b118bb438670da0b97ebdab178d7fb"
readonly JDK_DIRECTORY="$HOME/jdk"
readonly JAVADOC_OUTPUT="build/docs/javadoc"
readonly JAVADOC_IN_SITE="docs/api"
readonly PYTHON_ENVIRONMENT="$HOME/docs-venv"

main() {
    install_verified_jdk
    build_javadoc
    install_mkdocs
    build_site
}

install_verified_jdk() {
    local archive
    archive="$(mktemp)"
    curl --fail --silent --show-error --location "$JDK_URL" --output "$archive"
    echo "$JDK_SHA256  $archive" | sha256sum --check --quiet -
    mkdir -p "$JDK_DIRECTORY"
    tar --extract --gzip --file "$archive" --directory "$JDK_DIRECTORY" --strip-components=1
    export JAVA_HOME="$JDK_DIRECTORY"
}

build_javadoc() {
    ./gradlew --no-daemon --console=plain javadoc
    rm -rf "$JAVADOC_IN_SITE"
    cp -r "$JAVADOC_OUTPUT" "$JAVADOC_IN_SITE"
}

install_mkdocs() {
    python3 -m venv "$PYTHON_ENVIRONMENT"
    "$PYTHON_ENVIRONMENT/bin/pip" install --quiet --disable-pip-version-check --require-hashes --only-binary=:all: \
        -r docs/requirements.txt
}

# --strict fails on broken links and pages missing from the navigation
build_site() {
    "$PYTHON_ENVIRONMENT/bin/mkdocs" build --strict --site-dir "$READTHEDOCS_OUTPUT/html"
}

main "$@"
