#!/usr/bin/env python3
import sys, argparse
from elftools.elf.elffile import ELFFile
from capstone import Cs, CS_ARCH_ARM64, CS_MODE_LITTLE_ENDIAN

def va_to_off(elf, va):
    for seg in elf.iter_segments():
        if seg['p_type']=='PT_LOAD':
            start=seg['p_vaddr']; end=start+seg['p_filesz']
            if start <= va < end:
                return seg['p_offset'] + (va-start)
    raise ValueError(f'VA {va:#x} not in file-backed segment')

def main():
    ap=argparse.ArgumentParser()
    ap.add_argument('elf')
    ap.add_argument('start', type=lambda x:int(x,0))
    ap.add_argument('stop', type=lambda x:int(x,0))
    a=ap.parse_args()
    with open(a.elf,'rb') as f:
        elf=ELFFile(f)
        off=va_to_off(elf,a.start)
        f.seek(off); code=f.read(a.stop-a.start)
    md=Cs(CS_ARCH_ARM64, CS_MODE_LITTLE_ENDIAN); md.detail=True
    for ins in md.disasm(code, a.start):
        print(f'{ins.address:08x}: {ins.mnemonic:10s} {ins.op_str}')
if __name__=='__main__': main()
