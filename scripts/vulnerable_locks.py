"""Lists locked Maven dependencies with known vulnerabilities according to OSV.

Scorecard checks the Gradle lockfiles and gradle/verification-metadata.xml with OSV; this script shows the same
findings locally, together with the first versions that fix them, so that they can be raised with a security floor in
build.gradle.kts. The verification metadata also lists versions Gradle only downloaded to resolve a conflict, and
artifacts of configurations that cannot be locked, such as the ones Spotless resolves.
"""

import io
import json
import sys
import urllib.request
import xml.etree.ElementTree as ElementTree
from dataclasses import dataclass
from pathlib import Path
from typing import Any

OSV_BATCH_URL = "https://api.osv.dev/v1/querybatch"
OSV_VULNERABILITY_URL = "https://api.osv.dev/v1/vulns/"
LOCKFILE_PATTERN = "**/*.lockfile"
VERIFICATION_METADATA = "gradle/verification-metadata.xml"
VERIFICATION_NAMESPACE = {"verification": "https://schema.gradle.org/dependency-verification"}
BUILD_OUTPUT_DIRECTORY = "build"
OSV_BATCH_LIMIT = 1000

type Coordinate = str
type Version = str
type VulnerabilityId = str
type OsvDocument = dict[str, Any]


@dataclass(frozen=True)
class LockedDependency:
    coordinate: Coordinate
    version: Version


@dataclass(frozen=True)
class Finding:
    dependency: LockedDependency
    vulnerability: VulnerabilityId
    fixed_in: list[Version]


def main() -> None:
    if isinstance(sys.stdout, io.TextIOWrapper):
        sys.stdout.reconfigure(encoding="utf-8")
    project = Path(__file__).resolve().parent.parent
    dependencies = locked_dependencies(project)
    findings = vulnerabilities_of(dependencies)
    report(findings)
    sys.exit(1 if findings else 0)


def locked_dependencies(project: Path) -> list[LockedDependency]:
    unique: set[LockedDependency] = set()
    for lockfile in project.glob(LOCKFILE_PATTERN):
        if BUILD_OUTPUT_DIRECTORY not in lockfile.relative_to(project).parts:
            unique.update(entries_of(lockfile))
    unique.update(verified_components(project / VERIFICATION_METADATA))
    return sorted(unique, key=lambda dependency: (dependency.coordinate, dependency.version))


def entries_of(lockfile: Path) -> list[LockedDependency]:
    entries = []
    for line in lockfile.read_text(encoding="utf-8").splitlines():
        is_entry = line and not line.startswith("#") and not line.startswith("empty=")
        if not is_entry:
            continue
        group, artifact, version = line.split("=")[0].split(":")
        entries.append(LockedDependency(f"{group}:{artifact}", version))
    return entries


def verified_components(metadata: Path) -> list[LockedDependency]:
    if not metadata.exists():
        return []
    components = ElementTree.parse(metadata).iterfind(".//verification:component", VERIFICATION_NAMESPACE)
    return [
        LockedDependency(f"{component.get('group')}:{component.get('name')}", str(component.get("version")))
        for component in components
    ]


def vulnerabilities_of(dependencies: list[LockedDependency]) -> list[Finding]:
    findings = []
    for start in range(0, len(dependencies), OSV_BATCH_LIMIT):
        batch = dependencies[start : start + OSV_BATCH_LIMIT]
        answers = osv_request(OSV_BATCH_URL, {"queries": [osv_query(dependency) for dependency in batch]})
        for dependency, result in zip(batch, answers["results"]):
            for hit in result.get("vulns", []):
                findings.append(Finding(dependency, hit["id"], fixing_versions(hit["id"], dependency)))
    return findings


def osv_query(dependency: LockedDependency) -> OsvDocument:
    return {"package": {"ecosystem": "Maven", "name": dependency.coordinate}, "version": dependency.version}


def fixing_versions(vulnerability: VulnerabilityId, dependency: LockedDependency) -> list[Version]:
    details = osv_request(OSV_VULNERABILITY_URL + vulnerability, None)
    versions = []
    for affected in details.get("affected", []):
        if affected.get("package", {}).get("name") != dependency.coordinate:
            continue
        for affected_range in affected.get("ranges", []):
            versions += [event["fixed"] for event in affected_range.get("events", []) if "fixed" in event]
    return versions


def osv_request(url: str, payload: OsvDocument | None) -> OsvDocument:
    data = json.dumps(payload).encode() if payload is not None else None
    request = urllib.request.Request(url, data=data, headers={"Content-Type": "application/json"})
    with urllib.request.urlopen(request) as response:
        document: OsvDocument = json.load(response)
        return document


def report(findings: list[Finding]) -> None:
    for finding in findings:
        dependency = finding.dependency
        fixed = ", ".join(finding.fixed_in) or "no fix"
        print(f"{dependency.coordinate}:{dependency.version}  {finding.vulnerability}  fixed in: {fixed}")
    print(f"{len(findings)} findings")


if __name__ == "__main__":
    main()
