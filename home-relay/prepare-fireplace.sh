#!/usr/bin/env bash
set -euo pipefail

module_dir="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
asset_dir="$module_dir/src/main/assets"
launcher_asset_dir="$module_dir/../app/src/main/assets"
work="$(mktemp -d)"
trap 'rm -rf -- "$work"' EXIT
source_url='https://upload.wikimedia.org/wikipedia/commons/b/be/Kaminfeuer.webm'

curl -fsSL "$source_url" -o "$work/original.webm"
printf '%s  %s\n' '6877a624fb725ea225c06b9341280a340240bf036fab90443be58cedb8dfd87e' \
    "$work/original.webm" | sha256sum --check
duration="$(ffprobe -v error -show_entries format=duration -of default=nw=1:nk=1 "$work/original.webm")"
offset="$(LC_ALL=C awk -v duration="$duration" 'BEGIN { printf "%.3f", duration - 1.5 }')"

ffmpeg -v error -y -i "$work/original.webm" \
    -f lavfi -i anullsrc=r=44100:cl=stereo \
    -filter_complex "[0:v]scale=640:360:flags=lanczos,format=yuv420p,split[video][head];[video]trim=start=0.75,setpts=PTS-STARTPTS,fps=20[body];[head]trim=end=0.75,setpts=PTS-STARTPTS,fps=20[first];[body][first]xfade=transition=fade:duration=0.75:offset=${offset},format=yuv420p[out]" \
    -map '[out]' -map 1:a -c:v libx264 -profile:v baseline -level 3.0 -crf 22 \
    -maxrate 550k -bufsize 1100k -g 20 -bf 0 -preset medium \
    -c:a aac -b:a 32k -shortest -movflags +faststart \
    -metadata title="Kaminfeuer — AR-DY001 wallpaper loop" -metadata artist="Larvis" \
    -metadata comment="Source: https://commons.wikimedia.org/wiki/File:Kaminfeuer.webm | CC BY-SA 4.0: https://creativecommons.org/licenses/by-sa/4.0/ | Modified: crossfade loop, MP4 conversion, 360p, original audio replaced with silence." \
    "$work/fireplace.mp4"

ffmpeg -v error -y -i "$work/original.webm" \
    -filter_complex "[0:v]scale=480:270:flags=lanczos,format=yuv420p,split[video][head];[video]trim=start=0.75,setpts=PTS-STARTPTS,fps=12[body];[head]trim=end=0.75,setpts=PTS-STARTPTS,fps=12[first];[body][first]xfade=transition=fade:duration=0.75:offset=${offset},format=yuv420p[out]" \
    -map '[out]' -an -c:v libwebp_anim -quality 62 -compression_level 4 -loop 0 \
    "$work/fireplace-loop.webp"

ffmpeg -v error -y -ss 0.75 -i "$work/original.webm" -frames:v 1 \
    -vf 'scale=480:270' -an -c:v libwebp -quality 76 "$work/fireplace-poster.webp"

mkdir -p "$asset_dir" "$launcher_asset_dir"
mv -- "$work/fireplace.mp4" "$asset_dir/fireplace.mp4"
mv -- "$work/fireplace-loop.webp" "$work/fireplace-poster.webp" "$launcher_asset_dir/"
