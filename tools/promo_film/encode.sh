# sh encode.sh [h v s]: all formats that have frames, or only those named
cd "$(dirname "$0")"; L=; [ "$FILM_LANG" = en ] && L=-en  # FILM_LANG=en: the English film
python3 -c "
from PIL import Image
for v,(w,h) in {'h':(1920,1080),'v':(1080,1920),'s':(1080,1080)}.items():
    m=Image.new('L',(1,h));[m.putpixel((0,y),int(255*max(0,min(1,(y/h-.84)/.16)))) for y in range(h)];m.resize((w,h)).save(f'mask{v}.png')"
ON="between(t,4,9.7)+between(t,14.7,69)+between(t,86.45,89.45)"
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
for v in ${@:-h v s}; do [ -d f$v$L ] || continue; E="$ON"; [ $v = v ] && E="between(t,4,9.7)+between(t,14.7,16)+between(t,18.6,36.8)+between(t,41.8,69)+between(t,86.45,89.45)"
ffmpeg -y -loglevel error -framerate 60 -i m$v$L/%05d.jpg -loop 1 -framerate 60 -i mask$v.png -i voice/narration$L.opus -filter_complex "[0:v]scale=out_color_matrix=bt709:out_range=tv,format=yuv420p,split[a][b];[b]gblur=sigma=11[b1];[1:v]format=gray[m];[b1][m]alphamerge[c];[a][c]overlay=enable='$E':shortest=1,format=yuv420p[o]" -map "[o]" -map 2:a -c:v libx264 -preset medium -crf 18 -maxrate 14M -bufsize 28M -color_primaries bt709 -color_trc bt709 -colorspace bt709 -c:a aac -ar 48000 -b:a 192k -movflags +faststart -t 99.5 long-$v$L.mp4 &
done; wait
