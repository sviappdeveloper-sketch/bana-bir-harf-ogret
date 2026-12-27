set -e
sudo apt-get -qq update; sudo apt-get -qq install -y poppler-utils ghostscript weasyprint fonts-noto-core hyphen-tr >/dev/null || sudo apt-get -qq install -y poppler-utils ghostscript weasyprint fonts-noto-core >/dev/null
pip install -q pillow
rm -rf out; python tools/pack.py
ls -la /tmp/*.zip
gh release delete kitap-paketi -y --cleanup-tag || true
gh release create kitap-paketi /tmp/Kitap-Paketi.zip --prerelease --target pdf-kitaplar --title "Kitap paketi" --notes "Telif süresi dolmuş ya da serbest lisanslı kitaplar. Uygulamadan ayrıdır. Kaynaklar paketin içinde."
