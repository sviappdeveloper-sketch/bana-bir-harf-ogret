sudo apt-get -qq install -y poppler-utils >/dev/null; pip install -q pillow
rm -rf out; mkdir -p out /tmp/p; python tools/covers.py; python tools/arch.py
