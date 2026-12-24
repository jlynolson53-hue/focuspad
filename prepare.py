import os, shutil, zipfile

os.makedirs('out', exist_ok=True)
if os.path.exists('out/res'):
    shutil.rmtree('out/res')
shutil.copytree('res', 'out/res')

os.makedirs('out/aar', exist_ok=True)
for name in sorted(os.listdir('deps')):
    if not name.endswith('.aar'):
        continue
    target = os.path.join('out', 'aar', name[:-4])
    if os.path.exists(target):
        shutil.rmtree(target)
    os.makedirs(target, exist_ok=True)
    zipfile.ZipFile(os.path.join('deps', name)).extractall(target)

for d in sorted(os.listdir('out/aar')):
    r = os.path.join('out/aar', d, 'res')
    if not os.path.isdir(r):
        continue
    for dp, _, fs in os.walk(r):
        rel = os.path.relpath(dp, r)
        dst = os.path.join('out/res', rel)
        os.makedirs(dst, exist_ok=True)
        for f in fs:
            t = os.path.join(dst, f)
            if os.path.exists(t):
                t = os.path.join(dst, os.path.splitext(f)[0] + '_aar' + os.path.splitext(f)[1])
            shutil.copyfile(os.path.join(dp, f), t)
