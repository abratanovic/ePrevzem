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

- `register_stations.py` adds the 126 locations as pickup stations `D4M-001` to `D4M-126` to one organization through the backend API.

The files are written to `composeApp/src/commonMain/composeResources/files/route`.
Run `matrices.py` again whenever `locations.json` changes, because rows follow the order of locations.

## Demo stations

First create a demo organization and its administrator in the web portal, then run:

```
python3 register_stations.py
```

The script asks for the server URL, the system admin login and the login of the organization's administrator.
They can also be set as `EPREVZEM_URL`, `EPREVZEM_ADMIN_USERNAME`, `EPREVZEM_ADMIN_PASSWORD`,
`EPREVZEM_ORG_EMAIL` and `EPREVZEM_ORG_PASSWORD`. Never commit them.

It is safe to run it again: existing stations are skipped and missing steps are finished.
The box ids are made up, so every locker is marked as not serviceable. Do not enable these lockers,
because a made-up box id could belong to a real box.

`python3 -m unittest` runs the tests.
