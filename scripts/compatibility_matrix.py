"""Plans the compatibility runs: which Kotlin, KSP and annotation processor versions the integration tests run against.

Every Kotlin release since OLDEST_KOTLIN is combined with
- every KSP release of the last RELEASE_WINDOW, each running all integration test suites, and
- every MapStruct and Hibernate release of the last RELEASE_WINDOW, each under the newest KSP that accepts that Kotlin.

KSP releases up to 2.2.x carry the Kotlin version they were built for ("2.2.20-2.0.4") and only run with that one;
from 2.3.0 on, KSP works with any Kotlin from a minimum version on, which only the KSP Gradle plugin knows: the runner
tries the next KSP when it refuses. For the processors, the newest final release is taken even if older than the
window (MapStruct has only published betas recently), and pre-releases only if no final release of them exists yet.

Writes the plan to the given file and prints the GitHub Actions matrix of its jobs, one per Kotlin version and axis.
"""

import argparse
import io
import json
import re
import sys
from collections.abc import Iterable
from dataclasses import asdict, dataclass, field
from datetime import date, timedelta
from pathlib import Path

from maven_versions import Coordinate, Version, is_pre_release, published_versions, release_dates, version_key

KOTLIN_COORDINATE = "org.jetbrains.kotlin:kotlin-gradle-plugin"
KSP_COORDINATE = "com.google.devtools.ksp:symbol-processing-gradle-plugin"
MAPSTRUCT_COORDINATE = "org.mapstruct:mapstruct-processor"
HIBERNATE_COORDINATE = "org.hibernate.orm:hibernate-processor"
OLDEST_KOTLIN = "2.2.0"
RELEASE_WINDOW = timedelta(days=548)
VERSIONS_TO_DATE = 250
KOTLIN_BOUND_KSP_PATTERN = re.compile(r"^(?P<kotlin>\d+\.\d+\.\d+)-\d+\.\d+\.\d+$")
SUITES = ["hibernate", "mapstruct", "immutables"]
HIBERNATE_LINE_PATTERN = re.compile(r"^\d+\.\d+")

type Axis = str
type VersionRef = str


@dataclass(frozen=True)
class Run:
    """One build of one integration test suite; ksp_candidates are tried in order until one accepts the Kotlin."""

    suite: str
    kotlin: Version
    ksp_candidates: list[Version]
    processor_overrides: dict[VersionRef, Version] = field(default_factory=dict)


@dataclass(frozen=True)
class Job:
    kotlin: Version
    axis: Axis
    runs: list[Run]


@dataclass(frozen=True)
class KspRelease:
    version: Version

    def bound_kotlin(self) -> Version | None:
        match = KOTLIN_BOUND_KSP_PATTERN.match(self.version)
        return match.group("kotlin") if match else None

    def laeuft_mit(self, kotlin: Version) -> bool:
        bound = self.bound_kotlin()
        return bound is None or bound == kotlin


def main() -> None:
    if isinstance(sys.stdout, io.TextIOWrapper):
        sys.stdout.reconfigure(encoding="utf-8")
    arguments = parse_arguments()
    window_start = date.today() - RELEASE_WINDOW
    jobs = plan_jobs(window_start)
    write_plan(jobs, arguments.plan)
    print(json.dumps({"include": [{"kotlin": job.kotlin, "axis": job.axis} for job in jobs]}))


def parse_arguments() -> argparse.Namespace:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--plan", type=Path, required=True, help="where to write the plan of all runs")
    return parser.parse_args()


def plan_jobs(window_start: date) -> list[Job]:
    kotlin_versions = kotlin_releases()
    ksp_releases = [KspRelease(version) for version in releases_since(KSP_COORDINATE, window_start)]
    mapstruct_versions = processor_releases(MAPSTRUCT_COORDINATE, window_start)
    hibernate_versions = processor_releases(HIBERNATE_COORDINATE, window_start)
    jobs = []
    for kotlin in kotlin_versions:
        usable_ksp = newest_first([release for release in ksp_releases if release.laeuft_mit(kotlin)])
        jobs.append(ksp_job(kotlin, usable_ksp))
        jobs.append(processor_job(kotlin, usable_ksp, "MapStruct", "mapstruct", mapstruct_versions))
        for line, versions in by_release_line(hibernate_versions).items():
            jobs.append(processor_job(kotlin, usable_ksp, f"Hibernate {line}", "hibernate", versions))
    return jobs


def ksp_job(kotlin: Version, usable_ksp: list[KspRelease]) -> Job:
    runs = [Run(suite, kotlin, [release.version]) for release in usable_ksp for suite in SUITES]
    return Job(kotlin, "KSP", runs)


def processor_job(
    kotlin: Version, usable_ksp: list[KspRelease], axis: Axis, suite: str, versions: list[Version]
) -> Job:
    ksp_candidates = [release.version for release in usable_ksp]
    runs = [Run(suite, kotlin, ksp_candidates, {suite: version}) for version in versions]
    return Job(kotlin, axis, runs)


def kotlin_releases() -> list[Version]:
    oldest = version_key(OLDEST_KOTLIN)
    return sorted(
        (
            version
            for version in published_versions(KOTLIN_COORDINATE)
            if not is_pre_release(version) and version_key(version) >= oldest
        ),
        key=version_key,
    )


def releases_since(coordinate: Coordinate, window_start: date) -> list[Version]:
    finals = [version for version in published_versions(coordinate) if not is_pre_release(version)]
    recent = sorted(finals, key=version_key)[-VERSIONS_TO_DATE:]
    return [version for version, released in release_dates(coordinate, recent).items() if released >= window_start]


def processor_releases(coordinate: Coordinate, window_start: date) -> list[Version]:
    published = sorted(published_versions(coordinate), key=version_key)
    finals = [version for version in published if not is_pre_release(version)]
    newest_final = finals[-1]
    upcoming = [version for version in published if is_pre_release(version) and is_newer(version, newest_final)]
    candidates = sorted(set(finals[-VERSIONS_TO_DATE:] + upcoming), key=version_key)
    dates = release_dates(coordinate, candidates)
    in_window = [version for version in candidates if dates[version] >= window_start]
    return sorted(set(in_window) | {newest_final} | set(upcoming), key=version_key)


def is_newer(version: Version, other: Version) -> bool:
    return version_key(version) > version_key(other)


def newest_first(releases: Iterable[KspRelease]) -> list[KspRelease]:
    return sorted(releases, key=lambda release: version_key(release.version), reverse=True)


def by_release_line(versions: list[Version]) -> dict[str, list[Version]]:
    lines: dict[str, list[Version]] = {}
    for version in versions:
        match = HIBERNATE_LINE_PATTERN.match(version)
        line = match.group(0) if match else version
        lines.setdefault(line, []).append(version)
    return lines


def write_plan(jobs: list[Job], plan: Path) -> None:
    plan.parent.mkdir(parents=True, exist_ok=True)
    plan.write_text(json.dumps([asdict(job) for job in jobs], indent=1), encoding="utf-8")


if __name__ == "__main__":
    main()
