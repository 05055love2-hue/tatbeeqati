#!/bin/bash
# يجرّب خوادم الخرائط والبحث والمسار بنفس طريقة شاشة السيارة
O=$1; mkdir -p $O
UA='Mozilla/5.0 (Linux; Android 9; T8 Build/PQ3A.190801.002; wv) AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/69.0.3497.100 Safari/537.36 TatbeeqatiApp/1.0.1013'
REF='https://appassets.androidplatform.net/'
t() { # name url [extra curl args]
  n=$1; u=$2; shift 2
  r=$(curl -s -L -o "$O/$n.bin" -w '%{http_code} %{content_type} %{size_download}' --max-time 20 "$@" "$u")
  echo "$n | $r | $u" | tee -a $O/net.txt
}
X=20632; Y=14061; Z=15
t osm_wv_ref  https://tile.openstreetmap.org/$Z/$X/$Y.png -A "$UA" -e "$REF"
t osm_wv_noref https://tile.openstreetmap.org/$Z/$X/$Y.png -A "$UA"
t osm_curl    https://tile.openstreetmap.org/$Z/$X/$Y.png
t osm_de      https://tile.openstreetmap.de/$Z/$X/$Y.png -A "$UA" -e "$REF"
t osm_fr_hot  https://a.tile.openstreetmap.fr/hot/$Z/$X/$Y.png -A "$UA" -e "$REF"
t carto       https://a.basemaps.cartocdn.com/rastertiles/voyager/$Z/$X/$Y.png -A "$UA" -e "$REF"
t carto_dark  https://a.basemaps.cartocdn.com/dark_all/$Z/$X/$Y.png -A "$UA" -e "$REF"
t esri        https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/$Z/$Y/$X -A "$UA" -e "$REF"
t nominatim  "https://nominatim.openstreetmap.org/search?format=jsonv2&limit=2&accept-language=ar&q=%D8%A7%D9%84%D8%B1%D9%8A%D8%A7%D8%B6" -A "$UA" -e "$REF"
t photon     "https://photon.komoot.io/api/?q=riyadh&limit=2" -A "$UA" -e "$REF"
t osrm        "https://router.project-osrm.org/route/v1/driving/46.6753,24.7136;46.75,24.80?overview=false" -A "$UA" -e "$REF"
t osrm_de     "https://routing.openstreetmap.de/routed-car/route/v1/driving/46.6753,24.7136;46.75,24.80?overview=false" -A "$UA" -e "$REF"
for f in $O/*.bin; do file "$f" >> $O/net.txt; done
for f in $O/*.bin; do if file "$f" | grep -q PNG; then mv "$f" "${f%.bin}.png"; elif file "$f" | grep -qi 'JPEG'; then mv "$f" "${f%.bin}.jpg"; fi; done
head -c 600 $O/nominatim.bin >> $O/net.txt 2>/dev/null; echo >> $O/net.txt
cat $O/net.txt
