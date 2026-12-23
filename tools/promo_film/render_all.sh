# sh render_all.sh [v: v:en s: s:en h: h:en]: films from start to end, one at a time (20 to 35 min each).
# Needs rec/ and rec-en/ (README, "Moving screens"). Stopped halfway? Run it again: finished frames stay.
# Delete long-<v>[-en].mp4 to render a film again.
cd "$(dirname "$0")" || exit 1
for job in ${@:-v: v:en s: s:en h: h:en}; do
  v=${job%%:*}; export FILM_LANG=${job#*:}; x=$v${FILM_LANG:+-en}
  [ -s long-$x.mp4 ] && [ ! -d m$x ] && continue
  # the newest frames may be cut off by the stop
  ls -t f$x/* b$x/* 2>/dev/null | head -10 | xargs -r rm -f
  for pass in 1 2; do for i in 0 1 2 3; do node render.js frames $v $i 4 60 & done; wait; done
  for i in 0 1 2 3; do node blur.js $v $i 4 & done; wait
  n=$(ls f$x | wc -l); [ $n -ge 5970 ] || { echo "$x: only $n of 5970 frames"; exit 1; }
  sh encode.sh $v; ffprobe -v error -show_entries format=duration,size -of csv=p=0 long-$x.mp4 && rm -rf f$x b$x m$x
  echo "done $x"
done
