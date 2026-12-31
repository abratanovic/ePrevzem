import csv
import json
import os
import urllib.parse
import urllib.request
from pathlib import Path

GEOCODING_URL = "https://api.geoapify.com/v1/geocode/search"
MINIMUM_CONFIDENCE = 0.7
TOOL_FOLDER = Path(__file__).parent
LOCKERS_FILE = TOOL_FOLDER / "lockers.csv"
OUTPUT_FILE = TOOL_FOLDER / "../../composeApp/src/commonMain/composeResources/files/route/locations.json"


def geocode(address, city, api_key):
    parameters = urllib.parse.urlencode({
        "text": f"{address}, {city}, Slovenija",
        "filter": "countrycode:si",
        "limit": 1,
        "format": "json",
        "apiKey": api_key,
    })
    with urllib.request.urlopen(f"{GEOCODING_URL}?{parameters}", timeout=30) as response:
        results = json.load(response)["results"]
    if not results or results[0]["rank"]["confidence"] < MINIMUM_CONFIDENCE:
        raise ValueError(f"No reliable coordinates for {address}, {city}")
    return results[0]


def main():
    api_key = os.environ["GEOAPIFY_API_KEY"]
    with open(LOCKERS_FILE, encoding="utf-8") as file:
        lockers = list(csv.DictReader(file))

    locations = []
    for locker in lockers:
        result = geocode(locker["address"], locker["search_city"], api_key)
        print(locker["id"], "->", result["formatted"])
        locations.append({
            "id": locker["id"],
            "name": locker["city"],
            "address": locker["address"],
            "postCode": locker["post_code"],
            "latitude": result["lat"],
            "longitude": result["lon"],
        })

    OUTPUT_FILE.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT_FILE.write_text(json.dumps(locations, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
