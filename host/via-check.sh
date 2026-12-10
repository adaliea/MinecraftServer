#!/bin/bash
# Emails the admin once when a public ViaVersion build can let TO_VERSION clients join a
# FROM_VERSION server, i.e. its jar contains the protocols/v<from>to<to> translation.
# Set FROM_VERSION and TO_VERSION in via-check.service. Run daily by via-check.timer.
set -euo pipefail

FROM=${FROM_VERSION:?} TO=${TO_VERSION:?}
PROTO="v${FROM//./_}to${TO//./_}"
STATE_DIR=${STATE_DIR:-/var/lib/via-check}
STATE="$STATE_DIR/notified-$PROTO"
HERE=$(dirname "$(readlink -f "$0")")
UA="smp-via-check/1.0"

if [ -e "$STATE" ]; then
  echo "Already notified about $PROTO ($(cat "$STATE")); nothing to do."
  exit 0
fi

tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT

# Newest few Fabric builds, release or snapshot; support usually shows up in snapshots first.
curl -fsS -m 60 -A "$UA" -o "$tmp/versions.json" \
  'https://api.modrinth.com/v2/project/viaversion/version?loaders=%5B%22fabric%22%5D'

found=""
while IFS=$'\t' read -r num type date url; do
  curl -fsSL -m 120 -A "$UA" -o "$tmp/vv.jar" "$url"
  # List to a file first: grep -q exits early, and pipefail would count unzip's SIGPIPE as a miss.
  # (python3's zipfile rather than unzip, which the host doesn't have)
  python3 -I -c 'import sys, zipfile; print("\n".join(zipfile.ZipFile(sys.argv[1]).namelist()))' \
    "$tmp/vv.jar" > "$tmp/files.txt"
  if grep -q "/protocols/$PROTO/" "$tmp/files.txt"; then
    found="$num ($type, published $date)"
    break
  fi
done < <(jq -r '.[:3][] | [.version_number, .version_type, .date_published[:10], (.files[] | select(.primary) | .url)] | @tsv' "$tmp/versions.json")

if [ -z "$found" ]; then
  echo "No public ViaVersion build has $PROTO yet (checked the newest 3)."
  exit 0
fi

echo "Found $PROTO in ViaVersion $found"
"$HERE/alert.sh" "ViaVersion supports $TO clients now" \
"ViaVersion $found can translate for $TO clients joining the $FROM server.

To let $TO players join while the server stays on $FROM, add ViaFabric and this
ViaVersion build to the server (pinned in MODRINTH_PROJECTS), restart while nobody is
online, then test joining from a $TO client.

https://modrinth.com/plugin/viaversion/versions
https://modrinth.com/mod/viafabric/versions

This check only emails once. It stays quiet until FROM_VERSION/TO_VERSION in
host/via-check.service are bumped."
mkdir -p "$STATE_DIR"
echo "$found" > "$STATE"
