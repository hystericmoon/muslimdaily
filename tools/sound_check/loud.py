import sys,subprocess,array,math
import os; W=os.path.join(os.path.dirname(os.path.abspath(__file__)),'..','..','content','audio')+'/'
def loud(f,a,b,step=.04):
    x=array.array('f',subprocess.run(['ffmpeg','-v','error','-ss',str(a),'-to',str(b),'-i',W+f,'-ac','1','-ar','16000','-f','f32le','-'],capture_output=True).stdout)
    n=int(16000*step);return [(round(a+i/16000,2),round(10*math.log10(sum(v*v for v in x[i:i+n])/n+1e-9))) for i in range(0,len(x)-n,n)]
if __name__=='__main__':
    for s in sys.argv[2:]:
        c=float(s);print(s,' '.join(f'{t}:{d}' for t,d in loud(sys.argv[1],c-.6,c+.6)))
