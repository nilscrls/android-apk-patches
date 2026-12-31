# Research helper scripts

These scripts require Python 3 with `pyelftools` and `capstone`. They operate on a local
`libil2cpp.so` dump; no game binary is included.

- `disasm.py <libil2cpp.so> <start-va> <stop-va>` — disassemble an AArch64 address range.
- `xrefs.py <libil2cpp.so> <dump.cs> <target-va> [target-va ...]` — find direct `BL` callers of
  target addresses using the IL2CPP method map.

The raw `dump.cs` and `libil2cpp.so` are intentionally not included. Use your own Coffee Golf
2.5.3 arm64 input and an IL2CPP dump to rerun the analysis.

The local research also used Morphe Desktop 2.9.0 (not included; get it from the Morphe project),
Il2CppDumper, Android APK/decompiler tooling, and a Xiaomi backup inspection for the save
research. See [`../research/README.md`](../research/README.md) and
[`../analysis/coffee-golf-map.md`](../analysis/coffee-golf-map.md) for the findings.
