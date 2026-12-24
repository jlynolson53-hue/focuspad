import zipfile,struct
with zipfile.ZipFile('FocusPad.apk') as apk:
 info=apk.getinfo('resources.arsc')
 apk.fp.seek(info.header_offset+26)
 offset=info.header_offset+30+sum(struct.unpack('<HH',apk.fp.read(4)))
 print('resources.arsc offset',offset)
 assert not info.compress_type and offset%4==0
