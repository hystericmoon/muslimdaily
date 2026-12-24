// Runs the live site at phone size (Indonesian) and laptop size (English): places, links, errors, screenshots.
// node tools/site3d/live.js [output folder]
const { chromium } = require('playwright'); const U=process.env.URL||'https://adwam-haho.vercel.app/', D=(process.argv[2]||'/tmp/adwam-live')+'/';
require('fs').mkdirSync(D,{recursive:true});
(async()=>{const br=await chromium.launch({proxy:process.env.HTTPS_PROXY?{server:process.env.HTTPS_PROXY}:undefined,args:['--use-gl=angle','--use-angle=swiftshader','--enable-unsafe-swiftshader','--ignore-gpu-blocklist']});
const T={p:[390,844,'id',true],l:[1440,900,'en',false]};
await Promise.all(['p','l'].map(async k=>{const [w,h,l,m]=T[k];const pg=await(await br.newContext({viewport:{width:w,height:h},hasTouch:m,isMobile:m})).newPage();const bad=[];
pg.on('console',x=>x.type()==='error'&&bad.push(x.text().slice(0,200)));pg.on('pageerror',e=>bad.push('PAGE '+e.message));pg.on('response',r=>r.status()>=400&&bad.push(r.status()+' '+r.url()));pg.on('requestfailed',r=>bad.push('failed '+r.url()+' '+r.failure().errorText));
await pg.addInitScript(()=>{window.ADWAM_TEST=true;window.ADWAM_LEVEL=2;localStorage.setItem('adwam-3d','on')});
await pg.goto(U);await pg.waitForFunction(()=>window.ADWAM,null,{timeout:40000});await pg.evaluate(()=>ADWAM.rest);
if(l==='en'){await pg.getByRole('button',{name:/English/}).click();await pg.waitForTimeout(1500)}
const go=async i=>{await pg.evaluate(i=>{const x=document.querySelectorAll('main > section')[i];scrollTo({top:x.offsetTop+(x.offsetHeight-innerHeight)/2,behavior:'instant'})},i);await pg.waitForTimeout(900)};
for(const i of [0,1,2,4,7,9]){await go(i);if(i===7){await pg.evaluate(()=>{document.querySelector('.sw[data-c="green"]').click();document.querySelector('.shape:nth-child(6)').click()});await pg.waitForTimeout(1800);console.log(k,await pg.textContent('#cname'))}
await pg.evaluate(i=>ADWAM.snap(i,.5),i);console.log(k,i,await pg.evaluate(()=>{const a=ADWAM.state();return [a.place,a.level].join(" ")}));await pg.screenshot({path:D+k+i+'.png'})}
console.log(k,await pg.evaluate(()=>[document.documentElement.lang,document.documentElement.scrollWidth<=innerWidth,[...document.querySelectorAll('a[href*="apk"],a[href*="releases"]')].map(a=>a.href).filter((x,i,a)=>a.indexOf(x)===i).join(' ')].join(' | ')),'problems:',bad)}));
await br.close()})()

