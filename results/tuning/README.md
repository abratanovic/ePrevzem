# Tuning on the Direct4.me lockers

Results for all 126 lockers. Distances are in meters, durations in seconds.

- `distances.csv`, `durations.csv`: 45 settings, 10 runs each, 1000 evaluations per location. From `ePrevzemMobile/`:

```
F=$PWD/composeApp/src/commonMain/composeResources/files/route
./gradlew :tsp:runJvmTuning --args="$F/distances.tsp $F/durations.tsp"
```

- `evaluation-budget.csv`: five settings with a larger evaluation budget. Measured with a temporary script. The 1000 rows use other seeds than the 5000 and 20000 rows.

The app defaults to population 50, crossover 0.8, mutation 0.5 and 5000 evaluations per location.
The benchmark results in the parent folder use the settings required by the assignment.
