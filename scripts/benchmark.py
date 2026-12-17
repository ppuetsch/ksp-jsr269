"""Measures how long kapt and ksp-jsr269 take to run Hibernate Processor and MapStruct on the same Kotlin code.

The integration test fixtures are too small to measure, so this generates larger synthetic sources (entities with
repositories, and mappers between data classes) and compiles them in the integration test projects instead of their
fixtures. Each variant runs its whole pipeline with --rerun: kapt generates stubs, runs javac with the processor, then
compiles Kotlin and Java; KSP runs the processor through the bridge, then compiles Kotlin and Java. After warm-up
builds in the same Gradle daemon, the median of the measured builds is reported. compareWithKapt also checks that both
generate the same Java sources at this size.
"""

import argparse
import io
import os
import statistics
import subprocess
import sys
import time
from collections.abc import Callable
from dataclasses import dataclass
from pathlib import Path

GRADLE_WRAPPER = "gradlew.bat" if os.name == "nt" else "gradlew"
DEFAULT_SIZE = 300
WARM_UP_BUILDS = 2
MEASURED_BUILDS = 5
GENERATED_SOURCES = Path("build/benchmark")
KAPT_PIPELINE = ["kaptGenerateStubsKotlin", "kaptKotlin", "compileKotlin", "compileJava"]
KSP_PIPELINE = ["kspKotlin", "compileKotlin", "compileJava"]
KAPT_PROCESSING = ["kaptGenerateStubsKotlin", "kaptKotlin"]
KSP_PROCESSING = ["kspKotlin"]

type Seconds = float
type SourceGenerator = Callable[[Path, int], None]


@dataclass(frozen=True)
class Measurement:
    suite: str
    size: int
    kapt_pipeline: Seconds
    ksp_pipeline: Seconds
    kapt_processing: Seconds
    ksp_processing: Seconds


def main() -> None:
    if isinstance(sys.stdout, io.TextIOWrapper):
        sys.stdout.reconfigure(encoding="utf-8")
    arguments = parse_arguments()
    project = Path(__file__).resolve().parent.parent
    measurements = [
        measure(project, "hibernate", generate_entities, arguments.size),
        measure(project, "mapstruct", generate_mappers, arguments.size),
    ]
    report(measurements)


def parse_arguments() -> argparse.Namespace:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--size", type=int, default=DEFAULT_SIZE, help="entities and mappers to generate")
    return parser.parse_args()


def measure(project: Path, suite: str, generate: SourceGenerator, size: int) -> Measurement:
    fixtures = project / GENERATED_SOURCES / suite
    generate(fixtures / "main" / "kotlin", size)
    properties = [f"-Pfixtures.{suite}={fixtures}"]
    gradle(project, properties + [f":integration-tests:{suite}:with-ksp:compareWithKapt"])
    return Measurement(
        suite,
        size,
        kapt_pipeline=median_build(project, properties, suite, "with-kapt", KAPT_PIPELINE),
        ksp_pipeline=median_build(project, properties, suite, "with-ksp", KSP_PIPELINE),
        kapt_processing=median_build(project, properties, suite, "with-kapt", KAPT_PROCESSING),
        ksp_processing=median_build(project, properties, suite, "with-ksp", KSP_PROCESSING),
    )


def median_build(project: Path, properties: list[str], suite: str, variant: str, tasks: list[str]) -> Seconds:
    arguments = properties + [argument for task in tasks for argument in (f":integration-tests:{suite}:{variant}:{task}", "--rerun")]
    for _ in range(WARM_UP_BUILDS):
        gradle(project, arguments)
    durations = [gradle(project, arguments) for _ in range(MEASURED_BUILDS)]
    return statistics.median(durations)


def gradle(project: Path, arguments: list[str]) -> Seconds:
    start = time.perf_counter()
    subprocess.run([str(project / GRADLE_WRAPPER), "--quiet", *arguments], cwd=project, check=True)
    return time.perf_counter() - start


def generate_entities(directory: Path, count: int) -> None:
    """Entities linked to their predecessor, each with a Jakarta Data repository: metamodel and repository code."""
    package = directory / "bench" / "entities"
    package.mkdir(parents=True, exist_ok=True)
    for index in range(count):
        parent = f"    @ManyToOne var parent: Entity{index - 1}? = null,\n" if index > 0 else ""
        (package / f"Entity{index}.kt").write_text(
            f"""package bench.entities

import jakarta.data.repository.CrudRepository
import jakarta.data.repository.Find
import jakarta.data.repository.Repository
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.ManyToOne
import java.math.BigDecimal

@Entity
class Entity{index}(
    @Id var id: Long = 0,
    var name: String = "",
    var amount: Int = 0,
    var price: BigDecimal? = null,
    var active: Boolean = false,
{parent})

@Repository
interface Entity{index}Repository : CrudRepository<Entity{index}, Long> {{
    @Find
    fun byName(name: String): List<Entity{index}>
}}
""",
            encoding="utf-8",
        )


def generate_mappers(directory: Path, count: int) -> None:
    """Mappers between data classes with eight properties, one of them renamed."""
    package = directory / "bench" / "mappers"
    package.mkdir(parents=True, exist_ok=True)
    for index in range(count):
        (package / f"Mapper{index}.kt").write_text(
            f"""package bench.mappers

import org.mapstruct.Mapper
import org.mapstruct.Mapping

data class Source{index}(
    val name: String,
    val street: String,
    val city: String,
    val zip: String,
    val amount: Int,
    val count: Long,
    val active: Boolean,
    val code: String,
)

data class Target{index}(
    val name: String,
    val street: String,
    val city: String,
    val zip: String,
    val amount: Int,
    val count: Long,
    val active: Boolean,
    val reference: String,
)

@Mapper
interface Mapper{index} {{
    @Mapping(source = "code", target = "reference")
    fun map(source: Source{index}): Target{index}
}}
""",
            encoding="utf-8",
        )


def report(measurements: list[Measurement]) -> None:
    print("| Processor | Generated sources | kapt | ksp-jsr269 | kapt, processing only | ksp-jsr269, processing only |")
    print("|---|---|---|---|---|---|")
    for measurement in measurements:
        print(
            f"| {measurement.suite} | {measurement.size} | {measurement.kapt_pipeline:.1f} s "
            f"| {measurement.ksp_pipeline:.1f} s ({faster(measurement.kapt_pipeline, measurement.ksp_pipeline)}) "
            f"| {measurement.kapt_processing:.1f} s "
            f"| {measurement.ksp_processing:.1f} s ({faster(measurement.kapt_processing, measurement.ksp_processing)}) |"
        )


def faster(kapt: Seconds, ksp: Seconds) -> str:
    return f"{kapt / ksp:.1f}× as fast" if ksp < kapt else f"{ksp / kapt:.1f}× as slow"


if __name__ == "__main__":
    main()
