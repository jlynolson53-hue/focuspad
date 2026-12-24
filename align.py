import zipfile,struct,os
with zipfile.ZipFile('app.apk') as src,zipfile.ZipFile('aligned.apk','w') as out:
    for info in src.infolist():
        data=src.read(info)
        if info.filename=='resources.arsc':info.compress_type=zipfile.ZIP_STORED
        if info.compress_type==zipfile.ZIP_STORED:
            pad=(-(out.fp.tell()+30+len(info.filename.encode())+len(info.extra)))%4
            if pad:info.extra+=struct.pack('<HH',0xabcd,pad)+bytes(pad)
        out.writestr(info,data)
os.replace('aligned.apk','app.apk')
