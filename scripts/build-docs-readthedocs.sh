#!/usr/bin/env bash
# Builds the documentation on Read the Docs. Its build images have no Java, so a fixed Temurin JDK is downloaded
# and verified against its checksum before it is unpacked.
set -euo pipefail

readonly JDK_URL="https://github.com/adoptium/temurin25-binaries/releases/download/jdk-25.0.5%2B8/OpenJDK25U-jdk_x64_linux_hotspot_25.0.5_8.tar.gz"
readonly JDK_SHA256="68982529869257d0ee6b824ec5aa270ff8b118bb438670da0b97ebdab178d7fb"
readonly JDK_DIRECTORY="$HOME/jdk"
readonly JAVADOC_OUTPUT="build/docs/javadoc"

main() {
    install_verified_jdk
    build_documentation
    publish_to_read_the_docs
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

build_documentation() {
    ./gradlew --no-daemon --console=plain javadoc
}

publish_to_read_the_docs() {
    mkdir -p "$READTHEDOCS_OUTPUT/html"
    cp -r "$JAVADOC_OUTPUT/." "$READTHEDOCS_OUTPUT/html/"
}

main "$@"
