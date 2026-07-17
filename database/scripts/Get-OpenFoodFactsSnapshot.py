import argparse
import gzip
import hashlib
import json
import re
import sys
import urllib.request
from datetime import datetime, timezone
from pathlib import Path


SOURCE_URL = "https://static.openfoodfacts.org/data/openfoodfacts-products.jsonl.gz"
USER_AGENT = "OperationsPortfolio/1.0 (local educational project)"
BARCODE = re.compile(r"^[0-9]{8,14}$")


def clean(value, limit):
    if value is None:
        return r"\N"
    if isinstance(value, list):
        value = ",".join(str(item) for item in value)
    value = str(value).strip()
    if not value:
        return r"\N"
    value = value[:limit]
    return value.replace("\\", "\\\\").replace("\t", "\\t").replace("\r", "").replace("\n", "\\n")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--count", type=int, default=25_000)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()

    args.output.parent.mkdir(parents=True, exist_ok=True)
    request = urllib.request.Request(SOURCE_URL, headers={"User-Agent": USER_AGENT})
    accepted = 0
    rejected = 0
    seen = set()

    with urllib.request.urlopen(request, timeout=120) as response, gzip.GzipFile(fileobj=response) as stream, args.output.open("w", encoding="utf-8", newline="\n") as output:
        for raw_line in stream:
            try:
                product = json.loads(raw_line)
            except (UnicodeDecodeError, json.JSONDecodeError):
                rejected += 1
                continue

            barcode = str(product.get("code", "")).strip()
            name = str(product.get("product_name", "")).strip()
            if not BARCODE.fullmatch(barcode) or not name or barcode in seen:
                rejected += 1
                continue

            modified = product.get("last_modified_t")
            try:
                modified_at = datetime.fromtimestamp(int(modified), timezone.utc).strftime("%Y-%m-%d %H:%M:%S")
            except (TypeError, ValueError, OSError):
                modified_at = r"\N"

            categories = product.get("categories_tags") or []
            grade = str(product.get("nutriscore_grade", "")).lower()
            if grade not in {"a", "b", "c", "d", "e"}:
                grade = r"\N"

            fields = [
                barcode,
                clean(name, 500),
                clean(product.get("brands"), 500),
                clean(categories[0] if categories else None, 255),
                clean(product.get("countries_tags"), 1000),
                clean(product.get("quantity"), 100),
                grade,
                modified_at,
                f"https://world.openfoodfacts.org/product/{barcode}",
            ]
            output.write("\t".join(fields) + "\n")
            seen.add(barcode)
            accepted += 1
            if accepted % 5000 == 0:
                print(f"Accepted {accepted:,} products", flush=True)
            if accepted >= args.count:
                break

    digest = hashlib.sha256(args.output.read_bytes()).hexdigest()
    print(f"Accepted: {accepted}")
    print(f"Rejected before target: {rejected}")
    print(f"Snapshot SHA-256: {digest}")
    if accepted != args.count:
        print("The requested product count was not reached.", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

