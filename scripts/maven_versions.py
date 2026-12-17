"""Published versions of Maven artifacts, their release dates, and their order."""

import email.utils
import re
import urllib.request
import xml.etree.ElementTree as ElementTree
from concurrent.futures import ThreadPoolExecutor
from datetime import date

MAVEN_CENTRAL = "https://repo1.maven.org/maven2/"
GRADLE_PLUGIN_PORTAL = "https://plugins.gradle.org/m2/"
PRE_RELEASE_PATTERN = re.compile(r"(alpha|beta|rc|cr|m\d|milestone|snapshot|dev|eap|preview|-android)", re.IGNORECASE)
NUMBER_PATTERN = re.compile(r"\d+|[a-zA-Z]+")
VERSION_KEY_LENGTH = 10
END_OF_VERSION = (1, -1)
PARALLEL_REQUESTS = 16

type Version = str
type Coordinate = str
type VersionKey = tuple[tuple[int, int | str], ...]


def published_versions(coordinate: Coordinate, repository: str = MAVEN_CENTRAL) -> list[Version]:
    with urllib.request.urlopen(artifact_directory(coordinate, repository) + "maven-metadata.xml") as response:
        metadata = ElementTree.parse(response)
    return [element.text for element in metadata.iterfind("versioning/versions/version") if element.text]


def release_dates(coordinate: Coordinate, versions: list[Version]) -> dict[Version, date]:
    """Maven Central keeps no release date in its metadata; the Last-Modified time of the POM is the upload time."""
    with ThreadPoolExecutor(PARALLEL_REQUESTS) as executor:
        dates = executor.map(lambda version: release_date(coordinate, version), versions)
        return dict(zip(versions, dates))


def release_date(coordinate: Coordinate, version: Version) -> date:
    artifact = coordinate.split(":")[1]
    url = f"{artifact_directory(coordinate, MAVEN_CENTRAL)}{version}/{artifact}-{version}.pom"
    with urllib.request.urlopen(urllib.request.Request(url, method="HEAD")) as response:
        return email.utils.parsedate_to_datetime(response.headers["Last-Modified"]).date()


def artifact_directory(coordinate: Coordinate, repository: str) -> str:
    group, artifact = coordinate.split(":")
    return f"{repository}{group.replace('.', '/')}/{artifact}/"


def is_pre_release(version: Version) -> bool:
    return PRE_RELEASE_PATTERN.search(version) is not None


def version_key(version: Version) -> VersionKey:
    """Numbers compare numerically; a qualifier sorts before the end of a version, so 8.0.0.CR2 comes before 8.0.0."""
    parts: list[tuple[int, int | str]] = [
        (1, int(part)) if part.isdigit() else (0, part.lower()) for part in NUMBER_PATTERN.findall(version)
    ]
    padding: list[tuple[int, int | str]] = [END_OF_VERSION] * (VERSION_KEY_LENGTH - len(parts))
    return tuple(parts + padding)
