# sh encode.sh [h v s]: all formats that have frames, or only those named
cd "$(dirname "$0")"; L=; [ "$FILM_LANG" = en ] && L=-en  # FILM_LANG=en: the English film
# m<v>: the sharp frames of f<v>, with the blurred turns of b<v> in their place
python3 -c "
import os,shutil
for v in '$*'.split() or 'hvs':
    v+='$L';shutil.rmtree('m'+v,ignore_errors=True);os.mkdir('m'+v)
    for d in ('f'+v,'b'+v):
        for f in os.listdir(d) if os.path.isdir(d) else ():
            if f.endswith('.jpg'):
                p='m'+v+'/'+f
                if os.path.lexists(p):os.remove(p)
                os.symlink('../'+d+'/'+f,p)"
for v in ${@:-h v s}; do [ -d f$v$L ] || continue
ffmpeg -y -loglevel error -framerate 60 -i m$v$L/%05d.jpg -i voice/narration$L.opus -vf scale=out_color_matrix=bt709:out_range=tv:flags=bicubic+accurate_rnd+full_chroma_int,format=yuv420p -map 0:v -map 1:a -c:v libx264 -preset medium -crf 18 -maxrate 14M -bufsize 28M -color_primaries bt709 -color_trc bt709 -colorspace bt709 -c:a aac -ar 48000 -b:a 192k -movflags +faststart -t 99.5 long-$v$L.mp4 &
done; wait
