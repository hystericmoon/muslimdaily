"""Transcribe mix-final.wav passage by passage; needs ./wh (Whisper medium)."""
import librosa,torch
from script import P
from transformers import WhisperProcessor,WhisperForConditionalGeneration as W
torch.set_num_threads(2);Q=WhisperProcessor.from_pretrained('wh');M=W.from_pretrained('wh',dtype=torch.bfloat16).eval()
for a,b in [(p[0][0]-.2,p[-1][1]+.2) for p in P[:5]]+[(77.9,90.2),(90.3,99.4)]:
    y=librosa.load('mix-final.wav',sr=16000,offset=max(0,a),duration=b-a)[0]
    with torch.no_grad():print(f'{a:.1f}',Q.batch_decode(M.generate(Q(y,sampling_rate=16000,return_tensors='pt').input_features.to(torch.bfloat16),language='id',task='transcribe',max_new_tokens=140),skip_special_tokens=True)[0],flush=True)
