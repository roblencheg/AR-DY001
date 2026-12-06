#!/usr/bin/env bash
set -euo pipefail

module_dir="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
asset_dir="$module_dir/src/main/assets"
work="$(mktemp -d)"
trap 'rm -rf -- "$work"' EXIT
source_url='https://upload.wikimedia.org/wikipedia/commons/b/be/Kaminfeuer.webm'

curl -fsSL "$source_url" -o "$work/original.webm"
printf '%s  %s\n' '6877a624fb725ea225c06b9341280a340240bf036fab90443be58cedb8dfd87e' \
    "$work/original.webm" | sha256sum --check
duration="$(ffprobe -v error -show_entries format=duration -of default=nw=1:nk=1 "$work/original.webm")"
offset="$(LC_ALL=C awk -v duration="$duration" 'BEGIN { printf "%.3f", duration - 1.5 }')"

ffmpeg -v error -y -i "$work/original.webm" \
    -filter_complex "[0:v]format=yuv420p,split[video][head];[video]trim=start=0.75,setpts=PTS-STARTPTS,fps=24[body];[head]trim=end=0.75,setpts=PTS-STARTPTS,fps=24[first];[body][first]xfade=transition=fade:duration=0.75:offset=${offset},format=yuv420p[out]" \
    -map '[out]' -an -c:v libx264 -profile:v baseline -level 3.1 -crf 21 \
    -maxrate 2200k -bufsize 4400k -preset medium -movflags +faststart \
    -metadata title="Kaminfeuer — AR-DY001 wallpaper loop" -metadata artist="Larvis" \
    -metadata comment="Source: https://commons.wikimedia.org/wiki/File:Kaminfeuer.webm | CC BY-SA 4.0: https://creativecommons.org/licenses/by-sa/4.0/ | Modified: crossfade loop, MP4 conversion, audio removed." \
    "$work/fireplace.mp4"

mkdir -p "$asset_dir"
mv -- "$work/fireplace.mp4" "$asset_dir/fireplace.mp4"
