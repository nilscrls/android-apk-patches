#!/usr/bin/env python3
"""Build addressable IL2CPP maps from Cpp2IL ISIL dumps.

The Cpp2IL method addresses are ELF virtual addresses (RVAs).  Disassembly
file offsets must be derived from the ELF PT_LOAD entries, not by assuming a
fixed page delta.
"""

from __future__ import annotations

import argparse
import re
import struct
from collections import defaultdict
from pathlib import Path

HEADER = "assembly\tnamespace\ttype\tmethod\tsignature\trva\tfile_offset\tisil_file"
TYPE_HEADER = "assembly\tnamespace\ttype\tisil_file\tmethod_count"
ASSEMBLY_HEADER = "assembly\ttypes\tmethods\tisil_files"


def load_elf_segments(elf_path: Path) -> list[tuple[int, int, int, int]]:
    """Return (p_offset, p_vaddr, p_filesz, p_flags) for every PT_LOAD."""
    data = elf_path.read_bytes()
    if data[:4] != b"\x7fELF" or data[4] != 2 or data[5] != 1:
        raise SystemExit("expected a little-endian ELF64 file")
    e_phoff = struct.unpack_from("<Q", data, 0x20)[0]
    e_phentsize = struct.unpack_from("<H", data, 0x36)[0]
    e_phnum = struct.unpack_from("<H", data, 0x38)[0]
    segments = []
    for index in range(e_phnum):
        base = e_phoff + index * e_phentsize
        p_type, p_flags, p_offset, p_vaddr, _, p_filesz = struct.unpack_from(
            "<IIQQQQ", data, base
        )
        if p_type == 1:  # PT_LOAD
            segments.append((p_offset, p_vaddr, p_filesz, p_flags))
    return segments


def rva_to_file_offset(rva: int | None, segments: list[tuple[int, int, int, int]]) -> int | None:
    if rva is None:
        return None
    for file_offset, vaddr, filesz, _ in segments:
        if vaddr <= rva < vaddr + filesz:
            return file_offset + (rva - vaddr)
    return None


def parse_method_blocks(path: Path):
    text = path.read_text(encoding="utf-8", errors="replace")
    type_match = re.match(r"Type: (.+)\n", text)
    if not type_match:
        return None, []
    type_name = type_match.group(1).strip()
    methods = []
    for block in re.split(r"(?m)^Method: ", text)[1:]:
        lines = block.splitlines()
        signature = lines[0].strip() if lines else ""
        rva = None
        in_disassembly = False
        for line in lines[1:]:
            if line.strip() == "Disassembly:":
                in_disassembly = True
                continue
            if in_disassembly:
                address = re.match(r"\s*0x([0-9A-Fa-f]+)", line)
                if address:
                    rva = int(address.group(1), 16)
                break

        before_paren = signature.split("(", 1)[0].strip()
        method_name = before_paren.rsplit(" ", 1)[-1] if before_paren else ""
        methods.append((method_name, signature, rva))
    return type_name, methods


def write_tsv(path: Path, header: str, rows: list[list[object]]) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open("w", encoding="utf-8", newline="\n") as handle:
        handle.write(header + "\n")
        for row in rows:
            handle.write("\t".join(str(value).replace("\t", " ").replace("\n", " ") for value in row) + "\n")


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--isil-root", required=True, type=Path, help="Cpp2IL IsilDump directory")
    parser.add_argument("--libil2cpp", required=True, type=Path, help="shipped libil2cpp.so")
    parser.add_argument("--output-dir", required=True, type=Path)
    parser.add_argument(
        "--assembly-regex",
        default=r"^(Assembly-CSharp|Multicast\.)",
        help="only include assembly directories matching this regex",
    )
    args = parser.parse_args()

    segments = load_elf_segments(args.libil2cpp)
    assembly_filter = re.compile(args.assembly_regex)

    method_rows: list[list[object]] = []
    type_rows: list[list[object]] = []
    assembly_rows: list[list[object]] = []

    assemblies = sorted(path for path in args.isil_root.iterdir() if path.is_dir())
    for assembly_dir in assemblies:
        assembly = assembly_dir.name
        files = sorted(assembly_dir.rglob("*.txt"))
        type_count = 0
        method_count = 0
        for path in files:
            type_name, methods = parse_method_blocks(path)
            if type_name is None:
                continue
            type_count += 1
            method_count += len(methods)
            if assembly_filter.search(assembly):
                namespace = type_name.rsplit(".", 1)[0] if "." in type_name else ""
                relative_path = path.relative_to(assembly_dir).as_posix()
                type_rows.append([assembly, namespace, type_name, relative_path, len(methods)])
                for method_name, signature, rva in methods:
                    file_offset = rva_to_file_offset(rva, segments)
                    method_rows.append(
                        [
                            assembly,
                            namespace,
                            type_name,
                            method_name,
                            signature,
                            f"0x{rva:x}" if rva is not None else "",
                            f"0x{file_offset:x}" if file_offset is not None else "",
                            relative_path,
                        ]
                    )
        assembly_rows.append([assembly, type_count, method_count, len(files)])

    write_tsv(args.output_dir / "butcher-hero-methods.tsv", HEADER, method_rows)
    write_tsv(args.output_dir / "butcher-hero-types.tsv", TYPE_HEADER, type_rows)
    write_tsv(args.output_dir / "butcher-hero-assemblies.tsv", ASSEMBLY_HEADER, assembly_rows)

    print(f"wrote {len(type_rows)} types and {len(method_rows)} methods to {args.output_dir}")


if __name__ == "__main__":
    main()
