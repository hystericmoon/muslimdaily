"""Record the passages of script.py in Pakde's voice; needs ./model (VoxCPM2) and ./wh (Whisper medium)."""
import json,os,re,time,difflib,numpy as np,torch,soundfile as sf,librosa
from script import P
os.makedirs("pp",exist_ok=True)
torch.set_num_threads(4)
from voxcpm import VoxCPM
from transformers import WhisperProcessor,WhisperForConditionalGeneration as W
m=VoxCPM.from_pretrained("model",load_denoiser=False,optimize=False);R=m.tts_model.sample_rate
P_=WhisperProcessor.from_pretrained('wh');M=W.from_pretrained('wh',dtype=torch.bfloat16).eval()
T="Setiap hari punya waktunya. Waktu untuk shalat, waktu untuk berdzikir. Adwam menemani Anda, dari Subuh hingga malam."
REF='pakde.flac'
def n(s):
    s=re.sub('[^a-z ]','',s.lower().replace('-',' '))
    for a,b in (('sholat','salat'),('shalat','salat'),('solat','salat'),('jikir','zikir'),('dzikir','zikir'),('dhikir','zikir'),('adzan','azan'),('ikamah','iqamah'),('ikomah','iqamah'),('iqomah','iqamah'),('idul fitri','idulfitri'),('ramadhan','ramadan')):s=s.replace(a,b)
    return ' '.join(s.split())
def trim(w):
    w=np.asarray(w).squeeze();i=librosa.effects.trim(w,top_db=38,frame_length=2048,hop_length=512)[1];return w[max(0,i[0]-int(.04*R)):i[1]+int(.12*R)]
res=[]
ST="(relaxed natural conversational storytelling, warm smile, connected sentences, unhurried)"
def go(k,mode,sd):
    t=' '.join(x[2] for x in P[k]);torch.manual_seed(sd);z=time.time()
    kw=dict(prompt_wav_path=REF,prompt_text=T) if mode=='a' else {}
    x=trim(m.generate(text=(ST if mode=='b' else '')+t,reference_wav_path=REF,cfg_value=2.0,inference_timesteps=10,**kw));d=len(x)/R
    y=librosa.resample(x.astype('float32'),orig_sr=R,target_sr=16000)
    with torch.no_grad():h=PR(y)
    q=difflib.SequenceMatcher(None,n(t),n(h)).ratio();f=f'pp/{k}{mode}-{sd}.wav';sf.write(f,x,R)
    res.append(dict(k=k,mode=mode,f=f,q=round(q,3),d=round(d,2),slot=round(P[k][-1][1]-P[k][0][0],1),h=h));json.dump(res,open('pp/res.json','w'));print(k,mode,sd,round(q,3),round(d,1),res[-1]['slot'],h,round(time.time()-z),flush=True)
def PR(y):return P_.batch_decode(M.generate(P_(y,sampling_rate=16000,return_tensors='pt').input_features.to(torch.bfloat16),language='id',task='transcribe',max_new_tokens=140),skip_special_tokens=True)[0].strip()
# record.py [seeds] [passages]: "record.py 1,2,3 0,4" records takes 1 to 3 of passages 0 and 4; passage 6 is the closing line alone
import sys
P.append(P[5][-1:]);A=[[int(x) for x in a.split(',')] for a in sys.argv[1:]]
if os.path.exists('pp/res.json'):res+=json.load(open('pp/res.json'))
for sd in (A[0] if A else (1,2,3)):
    for k in (A[1] if len(A)>1 else range(7)):go(k,'a',100*sd+k)
