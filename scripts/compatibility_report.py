"""Turns the results of all compatibility jobs into COMPATIBILITY.md and shields.io endpoint badges.

A version counts as working if every run with it passed; runs where KSP refused the Kotlin version, and runs whose
downloads Maven Central refused, do not count.
The badges show the range from the oldest to the newest working version, and how many versions fail. The Kotlin and
KSP badges only count the KSP axis, which builds every suite with the catalog's processor versions, so that one
failing processor release does not mark every Kotlin version as failing.
"""

import argparse
import io
import json
import sys
from collections import defaultdict
from collections.abc import Callable
from dataclasses import dataclass
from datetime import date
from pathlib import Path

from maven_versions import Version, version_key

PASSED = "passed"
KSP_AXIS = "KSP"
NOT_APPLICABLE = "KSP needs a newer Kotlin"
UNTESTED = "not tested"
BADGE_SCHEMA_VERSION = 1
COLOR_ALL_WORKING = "brightgreen"
COLOR_SOME_FAILING = "yellow"
COLOR_NONE_WORKING = "red"
COLOR_NOT_TESTED = "lightgrey"
FINAL_SUFFIX = ".Final"
CELL_PASSED = "✅"
CELL_FAILED = "❌"
CELL_NOT_APPLICABLE = "–"
CELL_UNTESTED = "?"


@dataclass(frozen=True)
class Result:
    axis: str
    suite: str
    kotlin: Version
    ksp: Version
    processor_version: Version
    status: str
    detail: str

    def zaehlt(self) -> bool:
        return self.status not in (NOT_APPLICABLE, UNTESTED)

    def ungetestet(self) -> bool:
        return self.status == UNTESTED

    def bestanden(self) -> bool:
        return self.status == PASSED

    def aus_ksp_achse(self) -> bool:
        return self.axis.startswith(KSP_AXIS)


@dataclass(frozen=True)
class Dimension:
    """One kind of version the badges and tables report on, such as the Kotlin or the Hibernate version."""

    name: str
    badge_file: str
    version_of: Callable[[Result], Version]
    takes: Callable[[Result], bool]


@dataclass(frozen=True)
class Processor:
    name: str
    suite: str

    def dimension(self) -> Dimension:
        return Dimension(self.name, f"{self.suite}.json", processor_version, self.in_eigener_achse)

    def in_eigener_achse(self, result: Result) -> bool:
        return result.suite == self.suite and not result.aus_ksp_achse()


PROCESSORS = [
    Processor("Hibernate", "hibernate"),
    Processor("MapStruct", "mapstruct"),
    Processor("Spring Boot", "spring-boot"),
    Processor("QueryDSL", "querydsl"),
    Processor("picocli", "picocli"),
    Processor("AutoFactory", "auto-factory"),
    Processor("EventBus", "eventbus"),
]


def main() -> None:
    if isinstance(sys.stdout, io.TextIOWrapper):
        sys.stdout.reconfigure(encoding="utf-8")
    arguments = parse_arguments()
    results = load_results(arguments.results)
    arguments.output.mkdir(parents=True, exist_ok=True)
    for dimension in dimensions():
        write_badge(arguments.output / dimension.badge_file, dimension, results)
    report = markdown_report(results)
    (arguments.output / "COMPATIBILITY.md").write_text(report, encoding="utf-8")
    print(report)


def dimensions() -> list[Dimension]:
    return [
        Dimension("Kotlin", "kotlin.json", lambda result: result.kotlin, Result.aus_ksp_achse),
        Dimension("KSP", "ksp.json", lambda result: result.ksp, Result.aus_ksp_achse),
        *[processor.dimension() for processor in PROCESSORS],
    ]


def parse_arguments() -> argparse.Namespace:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--results", type=Path, required=True, help="directory with the results-*.json of all jobs")
    parser.add_argument("--output", type=Path, required=True)
    return parser.parse_args()


def load_results(directory: Path) -> list[Result]:
    results = []
    for file in sorted(directory.glob("**/results-*.json")):
        results += [Result(**entry) for entry in json.loads(file.read_text(encoding="utf-8"))]
    return results


def write_badge(file: Path, dimension: Dimension, results: list[Result]) -> None:
    working, failing = working_and_failing(dimension, results)
    message, color = badge_message(working, failing)
    badge = {"schemaVersion": BADGE_SCHEMA_VERSION, "label": f"works with {dimension.name}", "message": message}
    file.write_text(json.dumps(badge | {"color": color}), encoding="utf-8")


def badge_message(working: list[Version], failing: list[Version]) -> tuple[str, str]:
    if not working and not failing:
        return "not tested", COLOR_NOT_TESTED
    if not working:
        return "failing", COLOR_NONE_WORKING
    oldest, newest = short(working[0]), short(working[-1])
    working_range = oldest if oldest == newest else f"{oldest} – {newest}"
    if failing:
        return f"{working_range} ({len(failing)} failing)", COLOR_SOME_FAILING
    return working_range, COLOR_ALL_WORKING


def working_and_failing(dimension: Dimension, results: list[Result]) -> tuple[list[Version], list[Version]]:
    outcomes: dict[Version, list[bool]] = defaultdict(list)
    for result in results:
        if dimension.takes(result) and result.zaehlt():
            outcomes[dimension.version_of(result)].append(result.bestanden())
    working = sorted((version for version, passed in outcomes.items() if all(passed)), key=version_key)
    failing = sorted((version for version, passed in outcomes.items() if not all(passed)), key=version_key)
    return working, failing


def short(version: Version) -> Version:
    return version.removesuffix(FINAL_SUFFIX)


def markdown_report(results: list[Result]) -> str:
    kotlin_versions = sorted({result.kotlin for result in results}, key=version_key)
    sections = [
        f"# Compatibility of ksp-jsr269\n\nAs of {date.today().isoformat()}. Each cell: KSP generates exactly the "
        f"Java sources kapt generates for the same Kotlin code, and both compile. {CELL_NOT_APPLICABLE}: that KSP "
        f"release refuses that Kotlin version. {CELL_UNTESTED}: not tested, Maven Central refused the downloads.\n",
        version_table("KSP (all integration test suites)", ksp_axis(results), kotlin_versions, lambda result: result.ksp),
        *[
            version_table(processor.name, list(filter(processor.in_eigener_achse, results)), kotlin_versions, processor_version)
            for processor in PROCESSORS
        ],
        failure_list(results),
    ]
    return "\n".join(sections)


def ksp_axis(results: list[Result]) -> list[Result]:
    return [result for result in results if result.aus_ksp_achse()]


def processor_version(result: Result) -> Version:
    return result.processor_version


def version_table(
    title: str, results: list[Result], kotlin_versions: list[Version], row_of: Callable[[Result], Version]
) -> str:
    cells: dict[tuple[Version, Version], list[Result]] = defaultdict(list)
    for result in results:
        cells[(row_of(result), result.kotlin)].append(result)
    rows = sorted({row for row, _ in cells}, key=version_key, reverse=True)
    header = f"## {title}\n\n| | " + " | ".join(f"Kotlin {kotlin}" for kotlin in kotlin_versions) + " |\n"
    separator = "|---|" + "---|" * len(kotlin_versions) + "\n"
    body = "".join(
        f"| {short(row)} | " + " | ".join(cell(cells.get((row, kotlin), [])) for kotlin in kotlin_versions) + " |\n"
        for row in rows
    )
    return header + separator + body


def cell(results: list[Result]) -> str:
    counted = [result for result in results if result.zaehlt()]
    if counted and not all(result.bestanden() for result in counted):
        return CELL_FAILED
    if any(result.ungetestet() for result in results):
        return CELL_UNTESTED
    if counted:
        return CELL_PASSED
    return CELL_NOT_APPLICABLE if results else ""


def failure_list(results: list[Result]) -> str:
    """The same failure usually repeats for every Kotlin version, so failures are grouped by what went wrong."""
    groups: dict[tuple[str, Version, str, str], list[Result]] = defaultdict(list)
    for result in results:
        if result.zaehlt() and not result.bestanden():
            groups[(result.suite, result.processor_version, result.status, result.detail)].append(result)
    if not groups:
        return "## Failures\n\nNone.\n"
    entries = "".join(
        failure_entry(suite, version, status, detail, group)
        for (suite, version, status, detail), group in sorted(groups.items(), key=lambda item: item[0][:2])
    )
    return f"## Failures\n\n{entries}"


def failure_entry(suite: str, version: Version, status: str, detail: str, group: list[Result]) -> str:
    combinations = ", ".join(sorted({f"Kotlin {result.kotlin} / KSP {result.ksp}" for result in group}))
    indented_detail = detail.replace("\n", "\n  ")
    return f"- **{suite} {short(version)}**: {status} with {combinations}\n\n  ```\n  {indented_detail}\n  ```\n"


if __name__ == "__main__":
    main()
