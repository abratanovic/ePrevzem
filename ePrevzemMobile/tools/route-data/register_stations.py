import getpass
import json
import os
import re
import sys
import urllib.error
import urllib.request
from pathlib import Path

LOCATIONS_FILE = Path(__file__).parent / "../../composeApp/src/commonMain/composeResources/files/route/locations.json"

# The real box ids are not known, so these are made up. Every locker is therefore
# marked as not serviceable, and the backend never opens such a locker.
FIRST_DEMO_BOX_ID = 9_000_000_000


class ApiError(Exception):
    def __init__(self, status, message):
        super().__init__(message)
        self.status = status


def load_locations():
    return json.loads(LOCATIONS_FILE.read_text(encoding="utf-8"))


def split_address(address):
    match = re.fullmatch(r"(.+) (\d+ ?[A-Za-z]?)", address)
    if match is None:
        raise ValueError(f"No house number in address: {address}")
    return match.group(1), match.group(2)


def call(method, url, token=None, body=None):
    headers = {"Content-Type": "application/json"}
    if token is not None:
        headers["Authorization"] = f"Bearer {token}"
    data = None if body is None else json.dumps(body).encode()
    request = urllib.request.Request(url, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(request, timeout=30) as response:
            return json.load(response)
    except urllib.error.HTTPError as error:
        details = error.read().decode(errors="replace")[:300]
        raise ApiError(error.code, f"{method} {url} failed with status {error.code}: {details}") from error


def register_station(server, admin_token, serial_number, number):
    body = {"serialNumber": serial_number, "lockers": [{"number": 1, "boxId": FIRST_DEMO_BOX_ID + number}]}
    try:
        call("POST", f"{server}/api/admin/stations", admin_token, body)
    except ApiError as error:
        if error.status != 409:  # 409: registered in an earlier run
            raise


def claim_station(server, organization_token, serial_number, location):
    street, house_number = split_address(location["address"])
    claim = call("POST", f"{server}/api/org/stations", organization_token, {
        "serialNumber": serial_number,
        "latitude": location["latitude"],
        "longitude": location["longitude"],
        "address": street,
        "houseNumber": house_number,
        "zipCode": location["postCode"],
        "city": location["name"],
    })
    return call("GET", f"{server}/api/org/stations/{claim['claimId']}", organization_token)


def load_claimed_stations(server, organization_token):
    stations = call("GET", f"{server}/api/org/stations", organization_token)
    return {station["serialNumber"]: station for station in stations if station["releasedAt"] is None}


def disable_lockers(server, organization_token, station):
    for locker in station["lockers"]:
        if locker["isServiceable"]:
            url = f"{server}/api/org/stations/{station['claimId']}/lockers/{locker['id']}/serviceability"
            call("PUT", url, organization_token, {"isServiceable": False})


def register_all(server, admin_token, organization_token):
    locations = {f"D4M-{int(location['id']):03d}": location for location in load_locations()}

    claimed = load_claimed_stations(server, organization_token)
    added = 0
    for serial_number, location in locations.items():
        station = claimed.get(serial_number)
        if station is None:
            register_station(server, admin_token, serial_number, int(location["id"]))
            station = claim_station(server, organization_token, serial_number, location)
            added += 1
            print(serial_number, "->", location["address"], location["name"])
        disable_lockers(server, organization_token, station)
    print(f"Added {added} stations, {len(locations) - added} were already there. All lockers are disabled.")


def read_setting(name, prompt, secret=False):
    return os.environ.get(name) or (getpass.getpass(prompt) if secret else input(prompt))


def main():
    server = read_setting("EPREVZEM_URL", "Server URL: ").rstrip("/")
    admin = call("POST", f"{server}/api/admin/auth/login", body={
        "username": read_setting("EPREVZEM_ADMIN_USERNAME", "System admin username: "),
        "password": read_setting("EPREVZEM_ADMIN_PASSWORD", "System admin password: ", secret=True),
    })
    organization_admin = call("POST", f"{server}/api/auth/login", body={
        "email": read_setting("EPREVZEM_ORG_EMAIL", "Organization admin email: "),
        "password": read_setting("EPREVZEM_ORG_PASSWORD", "Organization admin password: ", secret=True),
    })
    print("Organization:", organization_admin["organizationName"])
    register_all(server, admin["accessToken"], organization_admin["accessToken"])


if __name__ == "__main__":
    try:
        main()
    except (ApiError, urllib.error.URLError) as error:
        sys.exit(f"Stopped: {error}\nFix the problem and run the script again, it continues where it stopped.")
