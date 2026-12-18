import sys,subprocess,json,os
W=os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)),'..','..'))
sys.path.insert(0,W+'/tools')
import verify_audio as va, hadith_numbers as hn
H=os.path.dirname(os.path.abspath(__file__))
MODEL=os.environ.get('WHISPER_MODEL','ggml-large-v3-turbo-q8_0.bin')
def hear(clips):
    """clips: [(key,file,a,b)] -> {key:text}"""
    os.makedirs(H+'/clips',exist_ok=True); L=[]
    for k,f,a,b in clips:
        p=f'{H}/clips/{k}.f32'
        subprocess.run(['ffmpeg','-v','error','-y','-ss',str(max(0,a)),'-to',str(b),'-i',f'{W}/content/audio/{f}','-ac','1','-ar','16000','-f','f32le',p],check=True)
        L.append(k+'\t'+p)
    o=subprocess.run([H+'/hear',MODEL],input='\n'.join(L)+'\n',capture_output=True,text=True,check=True).stdout
    return dict(l.split('\t',1) for l in o.splitlines())
def verdict(text,heard):
    w,h=hn.words(text),hn.words(heard); c,s=va.judge(w,h)
    return s,c,len(va.skeleton(w)),len(va.skeleton(h)),' '.join(w),' '.join(h)
