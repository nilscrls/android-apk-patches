# Butcher Hero map tools

## `generate_il2cpp_maps.py`

Builds the app-owned type/method indexes from Cpp2IL ISIL output and the
shipped `libil2cpp.so`.

```bash
python3 butcher-hero/tools/generate_il2cpp_maps.py \
  --isil-root /path/to/Cpp2IL/IsilDump \
  --libil2cpp /path/to/split/lib/arm64-v8a/libil2cpp.so \
  --output-dir butcher-hero/analysis/generated
```

The script defaults to `Assembly-CSharp` and all `Multicast.*` assemblies.
It emits:

- `butcher-hero-methods.tsv` — method, signature, RVA, ELF-mapped file offset.
- `butcher-hero-types.tsv` — app-owned types and per-type method counts.
- `butcher-hero-assemblies.tsv` — all 134 assembly counts.

Method `rva` values are ELF virtual addresses. The script reads the ELF
`PT_LOAD` headers and maps each RVA to a file offset; it does not hard-code the
`0x4000` `.text` delta.

## Reproducing the IL2CPP dump

The target is Unity `6000.2.6f2`, IL2CPP metadata `31.1`. The Cpp2IL build used
for the map was:

```text
Cpp2IL 2022.1.0-pre-release.21+58fc404ac503f4e512055cafc48c03088fc6e224
SHA-256 526998e593c52c029c5a6215c5c6c9f9d963706bfc409fc9ff80a95c4c500349
```

The APK is split; the binary and metadata live in different files:

```bash
Cpp2IL --force-binary-path /path/to/split/lib/arm64-v8a/libil2cpp.so \
       --force-metadata-path /path/to/base/assets/bin/Data/Managed/Metadata/global-metadata.dat \
       --force-unity-version 6000.2.6f2 \
       --output-as dummydll \
       --output-to /tmp/butcher-il2cpp
```

For the addressable ISIL dump used by the map generator, use
`--output-as isil`.

### Important address-verification note

Cpp2IL’s ISIL text supplied method RVAs and recovered instruction semantics.
Its rendered `Disassembly:` blocks did not match the ELF `PT_LOAD` mapping for
this target: the bytes shown for a method could be taken from the file offset
equal to the method’s RVA rather than the mapped virtual address.

The method RVAs themselves were still usable, but **every patch target in
[`../analysis/patch-candidates.json`](../analysis/patch-candidates.json) was
independently checked** by:

1. mapping the RVA through the ELF program headers;
2. reading the original bytes at that file offset;
3. disassembling those bytes with Capstone; and
4. disassembling the replacement bytes to confirm the intended AArch64
   instruction(s).

Do not apply a patch from an unverified RVA. Recheck the original bytes before
every edit, especially for a future game update.
