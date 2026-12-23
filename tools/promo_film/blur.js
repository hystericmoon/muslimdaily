// node blur.js v|h i n from to [subframes]: film frames from..to with motion blur, captured without loss, to b<v|h>/<frame>_<sub>.png; blur.py averages them.
// Each frame is <subframes> moments of a 180 degree shutter. The app screens stay on their own frame (RT), so text in them is never smeared by a scroll.
const {chromium}=require('playwright'),fs=require('fs');const [,,v,...a]=process.argv,[i,n,A,B,K=8]=a.map(Number),V=v=='v';
(async()=>{const b=await chromium.launch({args:['--allow-file-access-from-files','--force-color-profile=srgb']});const p=await b.newPage({viewport:V?{width:1080,height:1920}:{width:1920,height:1080}});
p.on('pageerror',e=>console.log('ERR',e.stack));await p.goto('file://'+__dirname+'/film.html#'+v);await p.evaluate(()=>ready);const c=await p.context().newCDPSession(p);fs.mkdirSync('b'+v,{recursive:true});
const D=(t,r)=>p.evaluate(([t,r])=>{window.RT=r;draw(t);return Promise.all(DEC.splice(0)).then(()=>1)},[t,r]);for(let k=0;k<3;k++){await D(A,A);await p.screenshot({type:'jpeg',quality:20})}
for(let f=Math.round(A*60)+i;f<Math.round(B*60);f+=n)for(let k=0;k<K;k++){const t=f/60;await D(t+((k+.5)/K-.5)*.5/60,t);const{data}=await c.send('Page.captureScreenshot',{format:'png',optimizeForSpeed:true});fs.writeFileSync(`b${v}/${String(f).padStart(5,'0')}_${k}.png`,Buffer.from(data,'base64'))}
await b.close()})()
