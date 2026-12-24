"""Build the private ojAlgo namespace used to avoid addon split-package collisions."""
from pathlib import Path
import hashlib
import struct
import zipfile

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "libs/ojalgo-55.2.0.jar"
TARGET = ROOT / "libs/ae2ts-private-ojalgo-55.2.0.jar"


def names(data):
    return data.replace(b"org/ojalgo", b"org/ae2ts/internal/ojalgo").replace(
        b"org.ojalgo", b"org.ae2ts.internal.ojalgo")


def relocate_class(data):
    result = bytearray(data[:10])
    offset, index = 10, 1
    count = struct.unpack_from(">H", data, 8)[0]
    lengths = {3: 4, 4: 4, 5: 8, 6: 8, 7: 2, 8: 2, 9: 4, 10: 4,
               11: 4, 12: 4, 15: 3, 16: 2, 17: 4, 18: 4, 19: 2, 20: 2}
    while index < count:
        tag = data[offset]
        result.append(tag)
        offset += 1
        if tag == 1:
            length = struct.unpack_from(">H", data, offset)[0]
            offset += 2
            value = names(data[offset:offset + length])
            offset += length
            result.extend(struct.pack(">H", len(value)))
            result.extend(value)
        else:
            length = lengths[tag]
            result.extend(data[offset:offset + length])
            offset += length
            if tag in (5, 6):
                index += 1
        index += 1
    result.extend(data[offset:])
    return result


def build():
    with zipfile.ZipFile(SOURCE) as source, zipfile.ZipFile(TARGET, "w", zipfile.ZIP_DEFLATED) as target:
        for info in source.infolist():
            name = names(info.filename.encode()).decode()
            content = source.read(info)
            if name.endswith(".class"):
                content = relocate_class(content)
            elif name == "META-INF/MANIFEST.MF" or name.startswith("META-INF/services/") or name.endswith((".properties", ".xml")):
                content = names(content)
            # Fixed timestamp makes rebuilding the same relocated bytes reproducible.
            entry = zipfile.ZipInfo(name, (2026, 12, 2, 0, 0, 0))
            entry.compress_type = zipfile.ZIP_DEFLATED
            target.writestr(entry, content)
    print(hashlib.sha256(TARGET.read_bytes()).hexdigest())


if __name__ == "__main__":
    build()
