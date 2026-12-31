# Butcher Hero analysis

- [Butcher Hero 2.2.5 map](butcher-hero-map.md) — package identity, APK
  composition, Unity/IL2CPP architecture, game subsystems, cheat console,
  save format, IAP, ad flows, exact patch targets, and open questions.
- [IAP product catalog](iap-product-catalog.json) — product keys and serialized
  `inAppValue` entries.
- [Native patch candidates](patch-candidates.json) — byte-verified AArch64
  edits with RVAs and file offsets. These are candidates, not installed or
  runtime-tested patches.
- [Generated type map](generated/butcher-hero-types.tsv)
- [Generated method map](generated/butcher-hero-methods.tsv)
- [Generated assembly inventory](generated/butcher-hero-assemblies.tsv)

## Patch

The [Butcher Hero Unlock patch](../patch/README.md) implements the candidate
set and is distributed as
[`../dist/patches-1.0.0.mpp`](../dist/patches-1.0.0.mpp).

## Generated map conventions

- `rva` values are IL2CPP/ELF virtual addresses.
- `file_offset` values are derived from the ELF `PT_LOAD` program headers.
  For this `libil2cpp.so`, `.text` is mapped with a `0x4000` file-offset delta.
- The generated method map covers `Assembly-CSharp` and all `Multicast.*`
  assemblies. Third-party engine/SDK assemblies are counted in
  [`butcher-hero-assemblies.tsv`](generated/butcher-hero-assemblies.tsv) but
  are not listed method by method.
- Cpp2IL’s printed disassembly blocks for this target were not used as the
  authoritative byte source. Method RVAs and ISIL were used to locate methods,
  then the ELF bytes at the mapped file offset were disassembled independently
  with Capstone.

## Reproducing

See [`../tools/README.md`](../tools/README.md). The important checks are:

1. Map each method RVA through the ELF `PT_LOAD` entries.
2. Verify the proposed patch bytes against the shipped `libil2cpp.so`.
3. Keep the `apk/` artifacts local; they are ignored by Git.
