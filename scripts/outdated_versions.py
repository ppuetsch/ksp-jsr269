"""Lists the entries of gradle/libs.versions.toml, and the Gradle wrapper, for which a newer release exists.

Dependabot only updates the GitHub Actions: a Gradle update also has to rewrite the lockfiles and
gradle/verification-metadata.xml (see README). This script is the manual substitute for its version check.
A version that is itself a pre-release (such as a CR or milestone) is compared against pre-releases as well,
a final version only against final versions. The floor-* entries are skipped: they are the lowest versions without
known vulnerabilities on purpose, and scripts/vulnerable_locks.py tells when one has to rise.
"""

import io
import json
import re
import sys
import tomllib
import urllib.request
import xml.etree.ElementTree as ElementTree
from collections.abc import Callable
from dataclasses import dataclass
from pathlib import Path

MAVEN_CENTRAL = "https://repo1.maven.org/maven2/"
GRADLE_PLUGIN_PORTAL = "https://plugins.gradle.org/m2/"
GRADLE_CURRENT_RELEASE_URL = "https://services.gradle.org/versions/current"
VERSION_CATALOG = "gradle/libs.versions.toml"
SECURITY_FLOOR_PREFIX = "floor-"
WRAPPER_PROPERTIES = "gradle/wrapper/gradle-wrapper.properties"
WRAPPER_VERSION_PATTERN = re.compile(r"gradle-([\d.]+)-(?:bin|all)\.zip")
PRE_RELEASE_PATTERN = re.compile(r"(alpha|beta|rc|cr|m\d|milestone|snapshot|dev|eap|preview|-android)", re.IGNORECASE)
NUMBER_PATTERN = re.compile(r"\d+|[a-zA-Z]+")
VERSION_KEY_LENGTH = 10
END_OF_VERSION = (1, -1)
# versions the build script passes to a plugin directly, so that the catalog names no module for them
TOOL_COORDINATES = {
    "ktlint-engine": "com.pinterest.ktlint:ktlint-cli",
    "pitest-core": "org.pitest:pitest",
    "pitest-junit5": "org.pitest:pitest-junit5-plugin",
    "jacoco": "org.jacoco:org.jacoco.core",
}

type VersionRef = str
type Version = str
type Coordinate = str
type Catalog = dict[str, dict[str, object]]


@dataclass(frozen=True)
class CatalogEntry:
    version_ref: VersionRef
    current: Version
    coordinate: Coordinate
    repository: str

    def ist_vorabversion(self) -> bool:
        return is_pre_release(self.current)

    def ist_sicherheitsuntergrenze(self) -> bool:
        return self.version_ref.startswith(SECURITY_FLOOR_PREFIX)


@dataclass(frozen=True)
class Update:
    version_ref: VersionRef
    current: Version
    latest: Version


def main() -> None:
    if isinstance(sys.stdout, io.TextIOWrapper):
        sys.stdout.reconfigure(encoding="utf-8")
    project = Path(__file__).resolve().parent.parent
    updates = catalog_updates(project) + wrapper_update(project)
    report(updates)
    sys.exit(1 if updates else 0)


def catalog_updates(project: Path) -> list[Update]:
    updates = []
    for entry in catalog_entries(project):
        if entry.ist_sicherheitsuntergrenze():
            continue
        latest = latest_release(entry)
        if latest is not None and version_key(latest) > version_key(entry.current):
            updates.append(Update(entry.version_ref, entry.current, latest))
    return updates


def catalog_entries(project: Path) -> list[CatalogEntry]:
    catalog: Catalog = tomllib.loads((project / VERSION_CATALOG).read_text(encoding="utf-8"))
    versions = {name: str(value) for name, value in catalog["versions"].items()}
    entries: dict[VersionRef, CatalogEntry] = {}
    for library in catalog.get("libraries", {}).values():
        add_entry(entries, versions, library, coordinate_of_library, MAVEN_CENTRAL)
    for plugin in catalog.get("plugins", {}).values():
        add_entry(entries, versions, plugin, coordinate_of_plugin, GRADLE_PLUGIN_PORTAL)
    for version_ref, coordinate in TOOL_COORDINATES.items():
        entries[version_ref] = CatalogEntry(version_ref, versions[version_ref], coordinate, MAVEN_CENTRAL)
    return sorted(entries.values(), key=lambda entry: entry.version_ref)


def add_entry(
    entries: dict[VersionRef, CatalogEntry],
    versions: dict[VersionRef, Version],
    declaration: object,
    coordinate_of: Callable[[dict[str, object]], Coordinate],
    repository: str,
) -> None:
    has_version_ref = isinstance(declaration, dict) and "version" in declaration and "ref" in declaration["version"]
    if not has_version_ref:
        return
    assert isinstance(declaration, dict)
    version_ref = str(declaration["version"]["ref"])
    if version_ref not in entries:
        entries[version_ref] = CatalogEntry(version_ref, versions[version_ref], coordinate_of(declaration), repository)



def coordinate_of_library(declaration: dict[str, object]) -> Coordinate:
    return str(declaration["module"])


def coordinate_of_plugin(declaration: dict[str, object]) -> Coordinate:
    plugin_id = str(declaration["id"])
    return f"{plugin_id}:{plugin_id}.gradle.plugin"


def latest_release(entry: CatalogEntry) -> Version | None:
    candidates = [
        version
        for version in published_versions(entry.repository, entry.coordinate)
        if entry.ist_vorabversion() or not is_pre_release(version)
    ]
    return max(candidates, key=version_key, default=None)


def published_versions(repository: str, coordinate: Coordinate) -> list[Version]:
    group, artifact = coordinate.split(":")
    url = f"{repository}{group.replace('.', '/')}/{artifact}/maven-metadata.xml"
    with urllib.request.urlopen(url) as response:
        metadata = ElementTree.parse(response)
    return [element.text for element in metadata.iterfind("versioning/versions/version") if element.text]


def wrapper_update(project: Path) -> list[Update]:
    properties = (project / WRAPPER_PROPERTIES).read_text(encoding="utf-8")
    match = WRAPPER_VERSION_PATTERN.search(properties)
    if match is None:
        return []
    current = match.group(1)
    with urllib.request.urlopen(GRADLE_CURRENT_RELEASE_URL) as response:
        latest = str(json.load(response)["version"])
    is_newer = version_key(latest) > version_key(current)
    return [Update("gradle-wrapper", current, latest)] if is_newer else []


def is_pre_release(version: Version) -> bool:
    return PRE_RELEASE_PATTERN.search(version) is not None


def version_key(version: Version) -> tuple[tuple[int, int | str], ...]:
    """Numbers compare numerically; a qualifier sorts before the end of a version, so 8.0.0.CR2 comes before 8.0.0."""
    parts: list[tuple[int, int | str]] = [
        (1, int(part)) if part.isdigit() else (0, part.lower()) for part in NUMBER_PATTERN.findall(version)
    ]
    padding: list[tuple[int, int | str]] = [END_OF_VERSION] * (VERSION_KEY_LENGTH - len(parts))
    return tuple(parts + padding)


def report(updates: list[Update]) -> None:
    for update in updates:
        print(f"{update.version_ref:24} {update.current:>20}  ->  {update.latest}")
    print(f"{len(updates)} updates")


if __name__ == "__main__":
    main()
