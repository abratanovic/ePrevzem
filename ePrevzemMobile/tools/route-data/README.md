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

The stations are added to the organization of the administrator who logs in.
Use an existing organization, or create a demo one as the system admin. The web portal has no screen for this:

```
curl -X POST "$URL/api/admin/auth/login" -H "Content-Type: application/json" \
  -d '{"username": "...", "password": "..."}'
curl -X POST "$URL/api/admin/organizations" -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"name": "Demo", "taxNumber": "12345678", "registrationNumber": "1234567000", "defaultPickupDurationDays": 7}'
curl -X POST "$URL/api/admin/org-admins" -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"firstName": "Demo", "lastName": "Admin", "email": "demo@example.test", "organizationId": "..."}'
```

`TOKEN` is the `accessToken` from the first response and `organizationId` is the `id` from the second.
The third response has a `temporaryPassword`, which already works for the script.

Then run:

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
