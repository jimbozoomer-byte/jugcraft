"""Package one opt-in two-client test. Run both instances on private desktops."""
import argparse
import json
from pathlib import Path
from zipfile import ZIP_DEFLATED, ZipFile

ROOT = Path(__file__).resolve().parents[1]
REVIEWS = ("OfficePairReview", "SnowPairReview", "TabletPairReview", "WorkshopPairReview",
           "WayfarerPairReview", "DairyPairReview", "PilotPairReview", "StudioPairReview", "CrossingPairReview",
           "TemplePairReview", "DioramaPairReview", "InvertedPairReview")
PACKAGE = "io.github.jimbozoomer.jugcraft.test."


def make_fixture(review: str, output: Path, root: Path = ROOT) -> None:
    if review not in REVIEWS:
        raise ValueError(f"Unknown paired review {review}")
    classes = root / "build/classes/java/gametest"
    resources = root / "src/gametest/resources"
    for name in (review, "PairedClients", "InProcessServerConfigs"):
        if not (classes / ((PACKAGE + name).replace(".", "/") + ".class")).is_file():
            raise FileNotFoundError(f"Compile the test classes with compileGametestJava first. Missing {name}")
    metadata = {
        "schemaVersion": 1,
        "id": "jugcraft-test",
        "version": "1",
        "depends": {"jugcraft": "*"},
        "mixins": ["jugcraft-test.mixins.json"],
        "entrypoints": {"fabric-client-gametest": [PACKAGE + review]},
    }
    # The test world needs server fixtures, including the season clock mixin.
    # The normal client list would also start unrelated single-player reviews.
    files = {p.relative_to(classes).as_posix(): p for p in classes.rglob("*.class")}
    files["jugcraft-test.mixins.json"] = resources / "jugcraft-test.mixins.json"
    for p in (resources / "data").rglob("*"):
        if p.is_file() and (p.suffix == ".snbt" or "test_environment" in p.parts):
            files[p.relative_to(resources).as_posix()] = p
    with ZipFile(output, "x", ZIP_DEFLATED) as archive:
        archive.writestr("fabric.mod.json", json.dumps(metadata))
        for name, path in sorted(files.items()):
            archive.write(path, name)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("review", choices=REVIEWS)
    parser.add_argument("output", type=Path, help="New fixture jar in a private test directory")
    args = parser.parse_args()
    make_fixture(args.review, args.output)
