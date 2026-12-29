#!/usr/bin/env python3
import re, struct, sys, bisect
from elftools.elf.elffile import ELFFile

def parse_methods(dump_path):
    methods=[]
    ns=None; typ=None
    with open(dump_path,encoding='utf-8',errors='replace') as f:
        lines=f.readlines()
    for i,line in enumerate(lines):
        if line.startswith('// Namespace: '):
            ns=line[len('// Namespace: '):].strip()
        m=re.match(r'^(?:public |private |protected |internal |static |sealed |abstract |virtual |override |readonly |unsafe |extern |new |partial )*(?:class|struct|enum|interface)\s+([^ :<]+)', line)
        if m:
            typ=m.group(1)
        r=re.match(r'\s*// RVA: 0x([0-9A-Fa-f]+) Offset: 0x([0-9A-Fa-f]+)', line)
        if r:
            addr=int(r.group(1),16)
            # next non-empty line is signature
            sig=''
            for j in range(i+1,min(i+4,len(lines))):
                if lines[j].strip():
                    sig=lines[j].strip(); break
            # method name
            name=sig
            mm=re.search(r'([A-Za-z_][A-Za-z0-9_<>`.]*)\s*\(', sig)
            if mm: name=mm.group(1)
            methods.append({'addr':addr,'rva':addr,'name':name,'sig':sig,'type':typ,'ns':ns,'line':i+1})
    methods.sort(key=lambda x:x['addr'])
    return methods

def load_text(path):
    with open(path,'rb') as f:
        elf=ELFFile(f)
        for seg in elf.iter_segments():
            if seg['p_type']=='PT_LOAD' and (seg['p_flags'] & 1):
                return seg['p_vaddr'], seg.data()
    raise Exception('no exec seg')

def main():
    elf=sys.argv[1]; dump=sys.argv[2]; targets=[int(x,0) for x in sys.argv[3:]]
    methods=parse_methods(dump); addrs=[m['addr'] for m in methods]
    def resolve(a):
        i=bisect.bisect_right(addrs,a)-1
        if i>=0 and a-addrs[i] < 0x2000:
            m=methods[i]; return f"{m['ns']}::{m['type']}::{m['name']} (+{a-m['addr']:#x})"
        return f"{a:#x}"
    base,data=load_text(elf)
    tset=set(targets)
    found={t:[] for t in targets}
    for i in range(0,len(data)-4,4):
        w=struct.unpack_from('<I',data,i)[0]
        if (w & 0xFC000000)==0x94000000:
            imm=w & 0x03FFFFFF
            if imm & 0x02000000: imm -= 0x04000000
            target=base+i+(imm<<2)
            if target in tset:
                found[target].append(base+i)
    print('TEXT',hex(base),'size',hex(len(data)))
    for t in targets:
        print(f'=== target {t:#x} ===')
        for a in found[t]:
            print(f'  caller {a:#x}  {resolve(a)}')
        if not found[t]: print('  (no BL callers found)')
if __name__=='__main__': main()
