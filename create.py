from collections import namedtuple
import csv
import gzip
import ipaddress
import os
from pathlib import Path
import shutil
import tempfile
import urllib.request

import maxminddb
import mmdbencoder

SOURCE_URL = "https://iptoasn.com/data/ip2asn-combined.tsv.gz"
OUTPUT_PATH = Path("src/main/resources/Geoacumen-Country.mmdb")

Row = namedtuple("Row", ["start", "end", "as_num", "iso_code", "as_description"])


def is_valid_iso_alpha2(code: str) -> bool:
    return len(code) == 2 and code.isascii() and code.isalpha()


def download_source(dest_path: Path) -> None:
    print(f"Downloading {SOURCE_URL}")
    req = urllib.request.Request(
        SOURCE_URL,
        headers={"User-Agent": "geolocation-service-db-builder"},
    )
    with urllib.request.urlopen(req, timeout=60) as response, open(dest_path, "wb") as out:
        shutil.copyfileobj(response, out)


def validate_database(db_path: Path) -> None:
    print(f"Validating {db_path}")
    with maxminddb.open_database(str(db_path)) as reader:
        for ip, expected in [
            ("8.8.8.8", "US"),
            ("2001:4860:4860::8888", "US"),
        ]:
            record = reader.get(ip)
            iso = record.get("country", {}).get("iso_code") if isinstance(record, dict) else None
            if iso != expected:
                raise RuntimeError(f"Validation failed for {ip}: expected {expected!r}, got {record!r}")

        for private_ip in ["10.0.0.1", "127.0.0.1", "192.168.1.1", "::1"]:
            record = reader.get(private_ip)
            if record is not None:
                raise RuntimeError(
                    f"Validation failed for {private_ip}: expected None, got {record!r}"
                )


def main() -> None:
    enc = mmdbencoder.Encoder(
        6,  # IP version
        32,  # Size of the pointers
        "Geoacumen-Country",  # Name of the table
        ["en"],  # Languages
        {
            "en": "Geoacumen - Open Source IP to country mapping database by Kevin Chung"
        },  # Description
        compat=True,
    )

    iso_codes: dict[str, int] = {}
    network_count = 0
    skipped_rows = 0

    with tempfile.TemporaryDirectory() as tmpdir:
        gz_path = Path(tmpdir) / "ip2asn-combined.tsv.gz"
        download_source(gz_path)

        print("Building data")
        with gzip.open(gz_path, "rt", encoding="utf-8", newline="") as csvfile:
            csv_reader = csv.reader(csvfile, delimiter="\t")
            for raw_row in csv_reader:
                if not raw_row:
                    continue
                row = Row(*raw_row)
                iso_code = row.iso_code.strip().upper()

                if not is_valid_iso_alpha2(iso_code):
                    skipped_rows += 1
                    continue

                if iso_code in iso_codes:
                    data_offset = iso_codes[iso_code]
                else:
                    data_offset = enc.insert_data({"country": {"iso_code": iso_code}})
                    iso_codes[iso_code] = data_offset

                start_ip = ipaddress.ip_address(row.start)
                end_ip = ipaddress.ip_address(row.end)
                for cidr in ipaddress.summarize_address_range(start_ip, end_ip):
                    enc.insert_network(cidr, data_offset, strict=False)
                    network_count += 1

    print(f"Encoded {network_count} networks across {len(iso_codes)} countries (skipped {skipped_rows} non-country rows)")
    if len(iso_codes) < 100 or network_count < 10_000:
        raise RuntimeError(
            f"Sanity check failed: only {network_count} networks and {len(iso_codes)} countries encoded"
        )

    OUTPUT_PATH.parent.mkdir(parents=True, exist_ok=True)
    tmp_output = OUTPUT_PATH.with_suffix(".mmdb.tmp")
    try:
        print(f"Writing database to {OUTPUT_PATH}")
        with open(tmp_output, "wb") as f:
            enc.write(f)
        validate_database(tmp_output)
        os.replace(tmp_output, OUTPUT_PATH)
    except Exception:
        if tmp_output.exists():
            tmp_output.unlink()
        raise


if __name__ == "__main__":
    main()
