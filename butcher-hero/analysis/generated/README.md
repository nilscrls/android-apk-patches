# Generated IL2CPP lookup files

Generated from Cpp2IL ISIL output for `Assembly-CSharp` and `Multicast.*`:

- [`butcher-hero-methods.tsv`](butcher-hero-methods.tsv) — 23,389 rows.
  Columns: `assembly`, `namespace`, `type`, `method`, `signature`, `rva`,
  `file_offset`, `isil_file`.
- [`butcher-hero-types.tsv`](butcher-hero-types.tsv) — 3,942 rows.
  Columns: `assembly`, `namespace`, `type`, `isil_file`, `method_count`.
- [`butcher-hero-assemblies.tsv`](butcher-hero-assemblies.tsv) — all 134
  IL2CPP assemblies with type/method counts.

`rva` is the ELF virtual address from the IL2CPP method table. `file_offset`
is the result of mapping that RVA through the ELF `PT_LOAD` segments. For this
library’s `.text` segment the delta is `0x4000`.

This directory intentionally contains no recovered DLLs, decompiled third-party
source, or original APK bytes. Rebuild with
[`../../tools/generate_il2cpp_maps.py`](../../tools/generate_il2cpp_maps.py).
