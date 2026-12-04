#!/usr/bin/env python3
"""Inspect PE headers and imported DLL names without executing the input file.

Use this on a locally owned Windows executable. The executable is never copied,
uploaded, or modified by this tool.
"""
from __future__ import annotations

import argparse
import json
import struct
import sys
from pathlib import Path


MACHINES = {
    0x014C: "x86",
    0x8664: "x86-64",
    0xAA64: "ARM64",
    0x01C0: "ARM",
    0x01C4: "ARMv7",
}
SUBSYSTEMS = {
    1: "Native",
    2: "Windows GUI",
    3: "Windows console",
    9: "Windows CE GUI",
    10: "EFI application",
}


class PEFormatError(ValueError):
    """Raised when the input is not a safely readable PE image."""


def _unpack(fmt: str, data: bytes, offset: int, label: str) -> tuple:
    size = struct.calcsize(fmt)
    if offset < 0 or offset + size > len(data):
        raise PEFormatError(f"Truncated file while reading {label}")
    return struct.unpack_from(fmt, data, offset)


def _cstring(data: bytes, offset: int, limit: int = 512) -> str:
    if offset < 0 or offset >= len(data):
        raise PEFormatError("Import name points outside the file")
    end = data.find(b"\0", offset, min(len(data), offset + limit))
    if end < 0:
        raise PEFormatError("Unterminated import name")
    try:
        return data[offset:end].decode("ascii")
    except UnicodeDecodeError as exc:
        raise PEFormatError("Non-ASCII import name") from exc


def inspect_pe(data: bytes) -> dict:
    if len(data) < 64 or data[:2] != b"MZ":
        raise PEFormatError("Missing DOS MZ header")

    pe_offset = _unpack("<I", data, 0x3C, "PE header offset")[0]
    if pe_offset + 24 > len(data) or data[pe_offset:pe_offset + 4] != b"PE\0\0":
        raise PEFormatError("Missing or truncated PE signature")

    machine, section_count, _timestamp, _symptr, _symcount, optional_size, characteristics = _unpack(
        "<HHIIIHH", data, pe_offset + 4, "COFF header"
    )
    if section_count > 96:
        raise PEFormatError("Implausible PE section count")

    optional = pe_offset + 24
    magic = _unpack("<H", data, optional, "optional-header magic")[0]
    if magic == 0x10B:
        bitness = 32
        directory_offset = 96
    elif magic == 0x20B:
        bitness = 64
        directory_offset = 112
    else:
        raise PEFormatError(f"Unsupported optional-header magic: 0x{magic:04X}")

    if optional_size < directory_offset + 16:
        raise PEFormatError("Optional header is too small for data directories")
    _unpack("<H", data, optional + 68, "subsystem")
    subsystem_id = _unpack("<H", data, optional + 68, "subsystem")[0]

    section_table = optional + optional_size
    sections = []
    for index in range(section_count):
        off = section_table + index * 40
        if off + 40 > len(data):
            raise PEFormatError("Truncated section table")
        virtual_size, virtual_address, raw_size, raw_pointer = _unpack(
            "<IIII", data, off + 8, f"section {index}"
        )
        sections.append((virtual_address, max(virtual_size, raw_size), raw_pointer, raw_size))

    def rva_to_offset(rva: int) -> int:
        for va, span, raw_pointer, raw_size in sections:
            if va <= rva < va + span:
                delta = rva - va
                if delta >= raw_size:
                    raise PEFormatError("RVA points to uninitialised section data")
                file_offset = raw_pointer + delta
                if file_offset >= len(data):
                    raise PEFormatError("RVA points outside the file")
                return file_offset
        if rva < len(data):
            return rva
        raise PEFormatError(f"Cannot map RVA 0x{rva:X} to file data")

    import_rva, import_size = _unpack(
        "<II", data, optional + directory_offset + 8, "import directory"
    )
    imports = []
    if import_rva and import_size:
        descriptor = rva_to_offset(import_rva)
        max_descriptors = min(import_size // 20 + 1, 4096)
        for _ in range(max_descriptors):
            if descriptor + 20 > len(data):
                raise PEFormatError("Truncated import directory")
            original_thunk, _time, _chain, name_rva, _first_thunk = _unpack(
                "<IIIII", data, descriptor, "import descriptor"
            )
            if not any((original_thunk, _time, _chain, name_rva, _first_thunk)):
                break
            imports.append(_cstring(data, rva_to_offset(name_rva)))
            descriptor += 20
        else:
            raise PEFormatError("Import directory has no terminating descriptor")

    return {
        "machine": MACHINES.get(machine, f"unknown (0x{machine:04X})"),
        "machine_code": f"0x{machine:04X}",
        "optional_header_bits": bitness,
        "subsystem": SUBSYSTEMS.get(subsystem_id, f"unknown ({subsystem_id})"),
        "is_dll": bool(characteristics & 0x2000),
        "imports": sorted(set(imports), key=str.lower),
    }


def main() -> int:
    parser = argparse.ArgumentParser(
        description="Read PE architecture and imported DLL names; does not execute the file."
    )
    parser.add_argument("executable", type=Path, help="Path to a local .exe or .dll")
    args = parser.parse_args()
    try:
        result = inspect_pe(args.executable.read_bytes())
    except (OSError, PEFormatError) as exc:
        print(f"PE inspection failed: {exc}", file=sys.stderr)
        return 2
    result["file_name"] = args.executable.name
    print(json.dumps(result, indent=2))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
