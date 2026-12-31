import json
import time
import urllib.request
from pathlib import Path

OSRM_URL = "https://router.project-osrm.org/table/v1/driving"
BLOCK_SIZE = 50
DATA_FOLDER = Path(__file__).parent / "../../composeApp/src/commonMain/composeResources/files/route"


def load_block(origins, destinations):
    points = origins + destinations
    coordinates = ";".join(f"{point['longitude']},{point['latitude']}" for point in points)
    sources = ";".join(str(index) for index in range(len(origins)))
    targets = ";".join(str(index) for index in range(len(origins), len(points)))
    url = f"{OSRM_URL}/{coordinates}?sources={sources}&destinations={targets}&annotations=distance,duration"
    request = urllib.request.Request(url, headers={"User-Agent": "student-route-project"})
    with urllib.request.urlopen(request, timeout=60) as response:
        return json.load(response)


def load_matrices(locations):
    size = len(locations)
    distances = [[0] * size for _ in range(size)]
    durations = [[0] * size for _ in range(size)]

    for first_row in range(0, size, BLOCK_SIZE):
        for first_column in range(0, size, BLOCK_SIZE):
            origins = locations[first_row:first_row + BLOCK_SIZE]
            destinations = locations[first_column:first_column + BLOCK_SIZE]
            block = load_block(origins, destinations)
            for row in range(len(origins)):
                for column in range(len(destinations)):
                    distances[first_row + row][first_column + column] = round(block["distances"][row][column])
                    durations[first_row + row][first_column + column] = round(block["durations"][row][column])
            time.sleep(1)

    return distances, durations


def save_matrix(name, comment, matrix):
    lines = [
        f"NAME: {name}",
        "TYPE: ATSP",
        f"COMMENT: {comment}",
        f"DIMENSION: {len(matrix)}",
        "EDGE_WEIGHT_TYPE: EXPLICIT",
        "EDGE_WEIGHT_FORMAT: FULL_MATRIX",
        "EDGE_WEIGHT_SECTION",
    ]
    lines += [" ".join(str(value) for value in row) for row in matrix]
    lines.append("EOF")
    (DATA_FOLDER / f"{name}.tsp").write_text("\n".join(lines) + "\n", encoding="utf-8")


def main():
    locations = json.loads((DATA_FOLDER / "locations.json").read_text(encoding="utf-8"))
    distances, durations = load_matrices(locations)
    save_matrix("distances", "Direct4.me lockers, road distances in meters", distances)
    save_matrix("durations", "Direct4.me lockers, driving times in seconds", durations)


if __name__ == "__main__":
    main()
