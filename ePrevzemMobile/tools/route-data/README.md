# Route data

Prepares the locker locations and the distance and time matrices bundled with the app.
Only the Python standard library is needed.

```
GEOAPIFY_API_KEY=your_key python3 geocode.py
python3 matrices.py
```

- `lockers.csv` is the list from `Direct4me-seznam lokacij.pdf`. `search_city` is the settlement used for geocoding.
- `geocode.py` finds the coordinates with Geoapify and writes `locations.json`.
- `matrices.py` loads road distances (meters) and driving times (seconds) for both directions from OSRM and writes `distances.tsp` and `durations.tsp`.

The files are written to `composeApp/src/commonMain/composeResources/files/route`.
Run `matrices.py` again whenever `locations.json` changes, because rows follow the order of locations.
