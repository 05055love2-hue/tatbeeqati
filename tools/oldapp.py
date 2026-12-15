# يجهّز تطبيق قديم (صلاتي/منظّف): يحوّل التحديث لحساب أبو نواف الجديد ويحط رقم إصدار • برمجة أبو نواف
import sys,struct,zlib,hashlib
OLD=b'https://github.com/05055love2-hue/tatbeeqati/releases/latest/download/'
def new_base():
    head=b'https://tatbeeqati-app.pages.dev/'
    pad=len(OLD)-len(head)-1
    return head+(b'old-apps-upd'+b'x'*pad)[:pad]+b'/'
NEW=new_base(); assert len(NEW)==len(OLD)
def patch_dex(p):
    d=bytearray(open(p,'rb').read()); n=d.count(OLD)
    if not n: return 0
    d=d.replace(OLD,NEW)
    d[12:32]=hashlib.sha1(d[32:]).digest()
    struct.pack_into('<I',d,8,zlib.adler32(bytes(d[12:]))&0xffffffff)
    open(p,'wb').write(d); return n
def patch_code(p,code):
    d=bytearray(open(p,'rb').read())
    # string pool
    o=8; t,h,sz=struct.unpack_from('<HHI',d,o); assert t==1
    cnt,_,flags,ss,_=struct.unpack_from('<5I',d,o+8); utf8=flags&0x100
    names=[]
    for i in range(cnt):
        so=o+ss+struct.unpack_from('<I',d,o+h+4*i)[0]
        if utf8:
            l=d[so]; so+=2 if l&0x80 else 1; l=d[so]; 
            if l&0x80: l=((l&0x7f)<<8)|d[so+1]; so+=1
            so+=1; names.append(d[so:so+l].decode('utf8','replace'))
        else:
            l=struct.unpack_from('<H',d,so)[0]; names.append(d[so+2:so+2+2*l].decode('utf-16le','replace'))
    vi=names.index('versionCode'); old=None
    i=o+sz
    while i<len(d):
        t,h,s=struct.unpack_from('<HHI',d,i)
        if t==0x102:  # start tag
            ac=struct.unpack_from('<H',d,i+16+12)[0]; ast=i+16+20
            for a in range(ac):
                ao=ast+20*a; nm=struct.unpack_from('<I',d,ao+4)[0]
                if nm==vi and d[ao+15]==0x10:
                    old=struct.unpack_from('<I',d,ao+16)[0]; struct.pack_into('<I',d,ao+16,code)
        i+=s
    open(p,'wb').write(d); return old
if __name__=='__main__':
    if sys.argv[1]=='base': print(NEW.decode())
    elif sys.argv[1]=='dex': print('dex',patch_dex(sys.argv[2]))
    elif sys.argv[1]=='code': print('old versionCode',patch_code(sys.argv[2],int(sys.argv[3])))
