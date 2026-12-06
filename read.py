import sys
import maxminddb

db_path = sys.argv[1] if len(sys.argv) > 1 else "src/main/resources/Geoacumen-Country.mmdb"

ips = [
    "1.1.1.1",
    "8.8.8.8",
    "10.0.0.1",
    "216.244.66.248",
    "3.15.9.167",
    "2a02:587:a12:f000:e9bf:9b70:4fd:c66",
    "2002:b9ea:da6b:0:0:0:b9ea:da6b",
    "192.0.91.147",
]

with maxminddb.open_database(db_path) as reader:
    for ip in ips:
        print(f"{ip} -> {reader.get(ip)}")
