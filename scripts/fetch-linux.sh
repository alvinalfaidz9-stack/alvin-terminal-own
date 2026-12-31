#!/bin/bash
set -e
ROOT=$PWD
export ROOT
mkdir -p app/src/main/jniLibs/arm64-v8a app/src/main/assets
rm -rf /tmp/debs && mkdir -p /tmp/debs && cd /tmp/debs
curl -s https://packages.termux.dev/apt/termux-main/dists/stable/main/binary-aarch64/Packages -o Packages
for pkg in proot libtalloc libandroid-shmem; do
  file=$(awk -v p="Package: $pkg" '$0==p{f=1} f&&/^Filename:/{print $2; exit}' Packages)
  echo "download $pkg: $file"
  curl -sL --retry 3 -o "$pkg.deb" "https://packages.termux.dev/apt/termux-main/$file"
done
ls -lh *.deb
python3 << 'PY'
import tarfile, io, os
for deb in ["proot.deb", "libtalloc.deb", "libandroid-shmem.deb"]:
    data = open(deb, "rb").read()
    assert data[:8] == b"!<arch>\n", deb + " bukan file deb utuh: " + repr(data[:40])
    pos = 8
    while pos < len(data):
        header = data[pos:pos+60]
        if len(header) < 60: break
        name = header[0:16].decode().strip()
        size = int(header[48:58].decode().strip())
        isi = data[pos+60:pos+60+size]
        if name.startswith("data.tar"):
            tarfile.open(fileobj=io.BytesIO(isi)).extractall("x-" + deb)
            print(deb, "terbongkar")
        pos += 60 + size + (size % 2)
PY
cp $(find x-proot.deb -path "*bin/proot" | head -1) $ROOT/app/src/main/jniLibs/arm64-v8a/libproot.so
cp $(find x-libtalloc.deb -name "libtalloc.so*" | head -1) $ROOT/app/src/main/jniLibs/arm64-v8a/libtalloc.so
cp $(find x-libandroid-shmem.deb -name "libandroid-shmem.so*" | head -1) $ROOT/app/src/main/jniLibs/arm64-v8a/libandroid-shmem.so
loader=$(find x-proot.deb -name "loader" | head -1)
echo "loader: $loader"
[ -n "$loader" ] && cp "$loader" $ROOT/app/src/main/jniLibs/arm64-v8a/libproot-loader.so
curl -sL --retry 3 -o $ROOT/app/src/main/assets/alpine.tar.gz \
  https://dl-cdn.alpinelinux.org/alpine/v3.25/releases/aarch64/alpine-minirootfs-3.25.0-aarch64.tar.gz

python3 << 'PYEOF'
import pathlib, os
f = pathlib.Path(os.environ["ROOT"] + "/app/src/main/jniLibs/arm64-v8a/libproot.so")
b = f.read_bytes()
b = b.replace(b"libtalloc.so.2", b"libtalloc.so" + bytes([0,0]))
f.write_bytes(b)
print("nama libtalloc disesuaikan")
PYEOF
ls -lh $ROOT/app/src/main/jniLibs/arm64-v8a/ $ROOT/app/src/main/assets/
