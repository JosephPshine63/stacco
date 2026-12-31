#!/usr/bin/env bash
# Fa analizzare un file da VirusTotal e scrive il risultato in Markdown su stdout.
# Uso: VT_API_KEY=... virustotal.sh stacco.apk
set -euo pipefail

file=$1
api=${VT_API_URL:-https://www.virustotal.com/api/v3}
: "${VT_API_KEY:?Manca il secret VT_API_KEY}"

vt() { curl -sS --fail-with-body --retry 3 --max-time 120 -H "x-apikey: $VT_API_KEY" "$@"; }

sha=$(sha256sum "$file" | cut -d' ' -f1)
id=$(vt -F "file=@$file" "$api/files" | jq -er .data.id)

# Il piano gratuito ammette 4 richieste al minuto.
for _ in $(seq "${VT_ATTEMPTS:-40}"); do
  sleep "${VT_INTERVAL:-20}"
  result=$(vt "$api/analyses/$id")
  if [ "$(jq -r .data.attributes.status <<<"$result")" = completed ]; then
    jq -r --arg sha "$sha" '.data.attributes.stats |
      (.malicious + .suspicious) as $flagged |
      "### VirusTotal\n\n\($flagged) of \($flagged + .undetected + .harmless) engines flagged this APK at release time. [Full report](https://www.virustotal.com/gui/file/\($sha))."' <<<"$result"
    exit 0
  fi
done
echo "Analisi di VirusTotal non terminata in tempo" >&2
exit 1
