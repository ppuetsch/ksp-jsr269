# Performance

`scripts/benchmark.py` generates 300 entities with Jakarta Data repositories for Hibernate Processor and 300 mappers
for MapStruct, and builds each through kapt and through ksp-jsr269. The numbers are the median of five builds in a warm
Gradle daemon (Intel Core Ultra 9 285H, Windows 11, JDK 25, Kotlin 2.5.0, KSP 2.3.16); both variants generate identical
sources.

| | kapt | ksp-jsr269 |
|---|---|---|
| Hibernate Processor, whole build | 16.4 s | 15.0 s |
| MapStruct, whole build | 17.4 s | 13.7 s |
| Hibernate Processor, annotation processing only | 9.1 s | 11.1 s |
| MapStruct, annotation processing only | 12.9 s | 7.7 s |

The whole build is stub generation, annotation processing and Kotlin and Java compilation under kapt, and annotation
processing and compilation under KSP.

## Where the time goes

The gain comes from leaving out kapt's stubs, not from faster processors. ksp-jsr269 builds the `javax.lang.model`
view from KSP's symbols, and a processor that reads much of it, as Hibernate Processor does, takes about as long as
under kapt. Expect whole builds 10 to 30 % faster, not the speed of processors written for KSP.

Incremental builds gain more where processors are declared isolating, as only the changed sources are processed again;
see [Incremental processing](../reference/incremental.md).

## Running the benchmark

```bash
python scripts/benchmark.py
```

It needs JDK 25 and builds the repository's integration test projects with generated sources.
