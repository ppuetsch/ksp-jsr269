"""Plans the compatibility runs: which Kotlin, KSP and annotation processor versions the integration tests run against.

Every Kotlin release since OLDEST_KOTLIN is combined with
- every KSP release of the last RELEASE_WINDOW, each running all integration test suites, and
- every release of the last RELEASE_WINDOW of each processor in PROCESSOR_AXES, each under the newest KSP that accepts
  that Kotlin.

KSP releases up to 2.2.x carry the Kotlin version they were built for ("2.2.20-2.0.4") and only run with that one;
from 2.3.0 on, KSP works with any Kotlin from a minimum version on, which only the KSP Gradle plugin knows: the runner
tries the next KSP when it refuses. For the processors, the newest final release is taken even if older than the
window (MapStruct has only published betas recently), and pre-releases only if no final release of them exists yet.

Writes the plan to the given file and prints the GitHub Actions matrix of its jobs, one per Kotlin version and axis.
The KSP axis has a job per suite, and processors with many releases a job per release line, so that no job runs long.
"""

import argparse
import io
import json
import re
import sys
from collections.abc import Callable, Iterable
from dataclasses import asdict, dataclass, field
from datetime import date, timedelta
from pathlib import Path

from maven_versions import Coordinate, Version, is_pre_release, published_versions, release_dates, version_key

KOTLIN_COORDINATE = "org.jetbrains.kotlin:kotlin-gradle-plugin"
KSP_COORDINATE = "com.google.devtools.ksp:symbol-processing-gradle-plugin"
OLDEST_KOTLIN = "2.2.0"
RELEASE_WINDOW = timedelta(days=548)
VERSIONS_TO_DATE = 250
KOTLIN_BOUND_KSP_PATTERN = re.compile(r"^(?P<kotlin>\d+\.\d+\.\d+)-\d+\.\d+\.\d+$")
SUITES = [
    "hibernate",
    "mapstruct",
    "immutables",
    "spring-boot",
    "querydsl",
    "picocli",
    "auto-factory",
    "eventbus",
    "jooby",
    "toothpick",
    "dsl-json",
    "tikxml",
    "quarkus-extension",
]
KSP_AXIS = "KSP"
GITHUB_MATRIX_LIMIT = 256
RUNS_PER_MATRIX_ENTRY = 42
RELEASE_LINE_PATTERN = re.compile(r"^\d+\.\d+")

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


@dataclass
class MatrixEntry:
    """One GitHub Actions job: it builds the plan jobs of one Kotlin release one after another, because GitHub refuses
    a matrix of more than 256 jobs, and runs no job at all then."""

    kotlin: Version
    jobs: list[Job]

    def runs(self) -> int:
        return sum(len(job.runs) for job in self.jobs)

    def hat_platz_fuer(self, job: Job) -> bool:
        return self.runs() + len(job.runs) <= RUNS_PER_MATRIX_ENTRY

    def as_matrix_include(self) -> dict[str, object]:
        axes = [job.axis for job in self.jobs]
        return {"kotlin": self.kotlin, "title": ", ".join(axes), "axes": axes}


@dataclass(frozen=True)
class ProcessorAxis:
    """oldest_line excludes release lines the suite cannot build, such as QueryDSL 5, whose JPA processor still reads
    javax.persistence. unresolvable excludes releases whose dependencies Maven Central lacks, such as Tikxml 0.8.15,
    published when its annotations were on JCenter only. newest_of_each_line keeps one release per line for processors
    released every few weeks, such as Quarkus, which would otherwise make up half of all runs."""

    name: Axis
    suite: str
    coordinate: Coordinate
    job_per_release_line: bool
    oldest_line: Version = "0"
    unresolvable: frozenset[Version] = frozenset()
    newest_of_each_line: bool = False

    def unterstuetzt(self, version: Version) -> bool:
        return version not in self.unresolvable and version_key(version) >= version_key(self.oldest_line)

    def zu_testen(self, versions: list[Version]) -> list[Version]:
        if not self.newest_of_each_line:
            return versions
        return [line_versions[-1] for line_versions in by_release_line(versions).values()]


PROCESSOR_AXES = [
    ProcessorAxis("MapStruct", "mapstruct", "org.mapstruct:mapstruct-processor", job_per_release_line=False),
    ProcessorAxis("Hibernate", "hibernate", "org.hibernate.orm:hibernate-processor", job_per_release_line=True),
    ProcessorAxis(
        "Spring Boot",
        "spring-boot",
        "org.springframework.boot:spring-boot-configuration-processor",
        job_per_release_line=True,
    ),
    ProcessorAxis(
        "QueryDSL",
        "querydsl",
        "io.github.openfeign.querydsl:querydsl-apt",
        job_per_release_line=False,
        oldest_line="6.0",
    ),
    ProcessorAxis("picocli", "picocli", "info.picocli:picocli-codegen", job_per_release_line=False),
    ProcessorAxis("AutoFactory", "auto-factory", "com.google.auto.factory:auto-factory", job_per_release_line=False),
    ProcessorAxis("EventBus", "eventbus", "org.greenrobot:eventbus-annotation-processor", job_per_release_line=False),
    ProcessorAxis("jooby", "jooby", "io.jooby:jooby-apt", job_per_release_line=False),
    ProcessorAxis(
        "Toothpick",
        "toothpick",
        "com.github.stephanenicolas.toothpick:toothpick-compiler",
        job_per_release_line=False,
    ),
    ProcessorAxis("dsl-json", "dsl-json", "com.dslplatform:dsl-json", job_per_release_line=False),
    ProcessorAxis(
        "Tikxml",
        "tikxml",
        "com.tickaroo.tikxml:processor",
        job_per_release_line=False,
        unresolvable=frozenset({"0.8.15"}),
    ),
    ProcessorAxis(
        "Quarkus extensions",
        "quarkus-extension",
        "io.quarkus:quarkus-extension-processor",
        job_per_release_line=False,
        newest_of_each_line=True,
    ),
]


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
    entries = matrix_entries(jobs)
    if len(entries) > GITHUB_MATRIX_LIMIT:
        sys.exit(f"{len(entries)} matrix jobs, GitHub runs at most {GITHUB_MATRIX_LIMIT}: raise RUNS_PER_MATRIX_ENTRY")
    print(json.dumps({"include": [entry.as_matrix_include() for entry in entries]}))


def parse_arguments() -> argparse.Namespace:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--plan", type=Path, required=True, help="where to write the plan of all runs")
    return parser.parse_args()


def plan_jobs(window_start: date) -> list[Job]:
    kotlin_versions = kotlin_releases()
    ksp_releases = [KspRelease(version) for version in releases_since(KSP_COORDINATE, window_start)]
    processor_versions = {
        axis: axis.zu_testen(processor_releases(axis.coordinate, window_start, axis.unterstuetzt))
        for axis in PROCESSOR_AXES
    }
    jobs: list[Job] = []
    for kotlin in kotlin_versions:
        usable_ksp = newest_first([release for release in ksp_releases if release.laeuft_mit(kotlin)])
        jobs.extend(ksp_job(kotlin, usable_ksp, suite) for suite in SUITES)
        for axis, versions in processor_versions.items():
            jobs.extend(processor_jobs(kotlin, usable_ksp, axis, versions))
    return jobs


def matrix_entries(jobs: list[Job]) -> list[MatrixEntry]:
    """Packs the jobs of each Kotlin release, largest first, into the first entry with room left."""
    entries: list[MatrixEntry] = []
    for kotlin, jobs_of_kotlin in by_kotlin(jobs).items():
        entries_of_kotlin: list[MatrixEntry] = []
        for job in sorted(jobs_of_kotlin, key=lambda job: len(job.runs), reverse=True):
            entry = next((entry for entry in entries_of_kotlin if entry.hat_platz_fuer(job)), None)
            if entry is None:
                entries_of_kotlin.append(MatrixEntry(kotlin, [job]))
            else:
                entry.jobs.append(job)
        entries.extend(entries_of_kotlin)
    return entries


def by_kotlin(jobs: list[Job]) -> dict[Version, list[Job]]:
    grouped: dict[Version, list[Job]] = {}
    for job in jobs:
        grouped.setdefault(job.kotlin, []).append(job)
    return grouped


def ksp_job(kotlin: Version, usable_ksp: list[KspRelease], suite: str) -> Job:
    runs = [Run(suite, kotlin, [release.version]) for release in usable_ksp]
    return Job(kotlin, f"{KSP_AXIS} {suite}", runs)


def processor_jobs(
    kotlin: Version, usable_ksp: list[KspRelease], axis: ProcessorAxis, versions: list[Version]
) -> list[Job]:
    if not axis.job_per_release_line:
        return [processor_job(kotlin, usable_ksp, axis.name, axis.suite, versions)]
    return [
        processor_job(kotlin, usable_ksp, f"{axis.name} {line}", axis.suite, line_versions)
        for line, line_versions in by_release_line(versions).items()
    ]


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


def processor_releases(
    coordinate: Coordinate, window_start: date, unterstuetzt: Callable[[Version], bool]
) -> list[Version]:
    published = sorted(filter(unterstuetzt, published_versions(coordinate)), key=version_key)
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
        match = RELEASE_LINE_PATTERN.match(version)
        line = match.group(0) if match else version
        lines.setdefault(line, []).append(version)
    return lines


def write_plan(jobs: list[Job], plan: Path) -> None:
    plan.parent.mkdir(parents=True, exist_ok=True)
    plan.write_text(json.dumps([asdict(job) for job in jobs], indent=1), encoding="utf-8")


if __name__ == "__main__":
    main()
