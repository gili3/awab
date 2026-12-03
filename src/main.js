import*as T from 'three';
import{EffectComposer}from 'three/examples/jsm/postprocessing/EffectComposer.js';
import{RenderPass}from 'three/examples/jsm/postprocessing/RenderPass.js';
import{UnrealBloomPass}from 'three/examples/jsm/postprocessing/UnrealBloomPass.js';
import{OutputPass}from 'three/examples/jsm/postprocessing/OutputPass.js';
const $=i=>document.getElementById(i),R=Math.random,LN=2.4,X=i=>(i-2)*LN,cl=(v,a,b)=>Math.max(a,Math.min(b,v));
// ---------- save + i18n ----------
const TX={en:{play:'PLAY',again:'RETRY',menu:'MENU',score:'SCORE',best:'BEST',coins:'COINS',over:'GAME OVER',hint:'Drag to steer • auto-fire',lang:'العربية',on:'Sound: ON',off:'Sound: OFF',fire:'Fire rate',armor:'Armor',max:'MAX',ql:'Quality',hi:'High',lo:'Low',boss:'BOSS DOWN!'},
ar:{play:'ابدأ',again:'إعادة',menu:'القائمة',score:'النقاط',best:'الأفضل',coins:'عملات',over:'انتهت اللعبة',hint:'اسحب للتوجيه • النار تلقائية',lang:'English',on:'الصوت: تشغيل',off:'الصوت: إيقاف',fire:'سرعة النار',armor:'الدرع',max:'الأقصى',ql:'الجودة',hi:'عالية',lo:'منخفضة',boss:'تم تدمير الزعيم!'}};
const S={best:0,coins:0,snd:1,up:{f:0,a:0},q:1,lang:navigator.language.startsWith('ar')?'ar':'en'};
try{Object.assign(S,JSON.parse(localStorage.rr2||'{}'))}catch{}
const UC=k=>100*(S.up[k]+1),save=()=>{try{localStorage.rr2=JSON.stringify(S)}catch{}},vib=m=>navigator.vibrate&&navigator.vibrate(m);
function tr(){const t=TX[S.lang];document.documentElement.dir=S.lang=='ar'?'rtl':'ltr';document.querySelectorAll('[data-t]').forEach(e=>e.textContent=t[e.dataset.t]);
$('lang').textContent=t.lang;$('uq').textContent=t.ql+': '+(S.q?t.hi:t.lo);for(const[k,n]of[['f','fire'],['a','armor']])$('u'+k).textContent=t[n]+' '+S.up[k]+'/5 • '+(S.up[k]>=5?t.max:UC(k)+' 🪙');$('snd').textContent=S.snd?t.on:t.off;$('best').textContent=t.best+' '+S.best+'  •  '+S.coins+' 🪙'}
// ---------- renderer / post ----------
const ren=new T.WebGLRenderer({canvas:$('c'),antialias:false,powerPreference:'high-performance'});
ren.setPixelRatio(Math.min(devicePixelRatio,2));ren.toneMapping=T.ACESFilmicToneMapping;
const sc=new T.Scene();sc.background=new T.Color(0x0a1230);sc.fog=new T.Fog(0x0a1230,35,120);
const cam=new T.PerspectiveCamera(70,1,.1,220),comp=new EffectComposer(ren);comp.addPass(new RenderPass(sc,cam));
const bl=new UnrealBloomPass(new T.Vector2(1,1),.75,.5,.9);comp.addPass(bl);comp.addPass(new OutputPass());
let bf=70;function fit(){const w=innerWidth,h=innerHeight,a=w/h;ren.setSize(w,h);comp.setSize(w,h);cam.aspect=a;bf=cl(2*Math.atan(6.6/(a*15.8))*57.3,50,82)}addEventListener('resize',fit);fit();
sc.add(new T.HemisphereLight(0x8ab4ff,0x201830,1.3));const sun=new T.DirectionalLight(0xffe0b0,2.4);sun.position.set(-6,12,8);sc.add(sun);
// ---------- world ----------
const gb=new T.BoxGeometry(1,1,1),gw=new T.CylinderGeometry(.42,.42,.3,12).rotateZ(Math.PI/2);
const mt=(c,o)=>new T.MeshStandardMaterial({color:c,metalness:.6,roughness:.3,...o}),bas=(c,k=2)=>new T.MeshBasicMaterial({color:new T.Color(c).multiplyScalar(k)});
const glass=mt(0x0a1530,{metalness:.9,roughness:.1}),tire=mt(0x111111,{metalness:0,roughness:.9}),tail=bas(0xff2030),head=bas(0xfff2b0),shM=new T.MeshBasicMaterial({color:0,transparent:true,opacity:.45});
const rc=document.createElement('canvas');rc.width=256;rc.height=512;{const q=rc.getContext('2d');q.fillStyle='#23262f';q.fillRect(0,0,256,512);
for(let i=0;i<3000;i++){q.fillStyle=R()<.5?'rgba(255,255,255,.04)':'rgba(0,0,0,.13)';q.fillRect(R()*256,R()*512,2,2)}
q.fillStyle='#eee';for(let i=1;i<5;i++)for(let y=0;y<512;y+=128)q.fillRect(i*51.2-2,y,4,64);q.fillStyle='#ffc629';q.fillRect(0,0,5,512);q.fillRect(251,0,5,512)}
const rt=new T.CanvasTexture(rc);rt.wrapS=rt.wrapT=T.RepeatWrapping;rt.repeat.set(1,12.5);rt.anisotropy=4;rt.colorSpace=T.SRGBColorSpace;
const road=new T.Mesh(new T.PlaneGeometry(12,200),new T.MeshStandardMaterial({map:rt,roughness:.75,metalness:.2}));road.rotation.x=-Math.PI/2;road.position.z=-90;sc.add(road);
const gnd=new T.Mesh(new T.PlaneGeometry(300,220),mt(0x070b18,{metalness:0,roughness:1}));gnd.rotation.x=-Math.PI/2;gnd.position.set(0,-.05,-90);sc.add(gnd);
const scen=[];const neon=[0x40a0ff,0xff3fa0,0x40ffd0,0xffc629];
for(const s of[-1,1]){const r=new T.Mesh(gb,bas(s<0?0x40a0ff:0xff3fa0,2.5));r.scale.set(.25,.4,200);r.position.set(s*6.2,.2,-90);sc.add(r)}
for(let i=0;i<60;i++){const s=i&1?1:-1,h=4+R()*26,w=3+R()*4,m=new T.Mesh(gb,mt(0x121a33,{emissive:neon[i&3],emissiveIntensity:.25,roughness:.8}));
m.scale.set(w,h,w);m.position.set(s*(11+R()*28),h/2,-i*3.4);scen.push(m);sc.add(m)}
for(let i=0;i<16;i++){const s=i&1?1:-1,m=new T.Mesh(gb,bas(neon[(i>>1)&3],2.2));m.scale.set(.3,2.4,.3);m.position.set(s*7.2,1.2,-(i>>1)*24);scen.push(m);sc.add(m)}
function mk(w,h,l,col,stripe){const g=new T.Group(),b=new T.Mesh(gb,mt(col));b.scale.set(w,h*.5,l);b.position.y=.5+h*.25;g.add(b);
const c=new T.Mesh(gb,glass);c.scale.set(w*.8,h*.4,l*.45);c.position.set(0,.5+h*.7,l*.05);g.add(c);
if(stripe){const s=new T.Mesh(gb,bas(0xffffff,1));s.scale.set(.35,.02,l);s.position.set(0,.5+h*.5+.01,0);g.add(s)}
for(const s of[-1,1]){const t=new T.Mesh(gb,tail);t.scale.set(w*.28,.16,.06);t.position.set(s*w*.32,.5+h*.3,l/2);g.add(t);const d=new T.Mesh(gb,head);d.scale.copy(t.scale);d.position.set(s*w*.32,.5+h*.3,-l/2);g.add(d);
for(const z of[-1,1]){const k=new T.Mesh(gw,tire);k.position.set(s*w/2,.42,z*l*.33);g.add(k)}}
const sh=new T.Mesh(gb,shM);sh.scale.set(w*1.3,.02,l*1.2);sh.position.y=.03;g.add(sh);g.userData={w,l};sc.add(g);return g}
// ---------- particles ----------
const N=600,pp=new Float32Array(N*3).fill(-99),pc=new Float32Array(N*3),pv=new Float32Array(N*3);let pi=0;
const pg=new T.BufferGeometry();pg.setAttribute('position',new T.BufferAttribute(pp,3));pg.setAttribute('color',new T.BufferAttribute(pc,3));
const sp0=document.createElement('canvas');sp0.width=sp0.height=32;{const q=sp0.getContext('2d'),g=q.createRadialGradient(16,16,0,16,16,16);g.addColorStop(0,'#fff');g.addColorStop(1,'#0000');q.fillStyle=g;q.fillRect(0,0,32,32)}
const pts=new T.Points(pg,new T.PointsMaterial({size:.7,map:new T.CanvasTexture(sp0),vertexColors:true,transparent:true,depthWrite:false,blending:T.AdditiveBlending}));pts.frustumCulled=false;sc.add(pts);
function emit(x,y,z,n,col,v){const c=new T.Color(col);for(let k=0;k<n;k++){const i=pi++%N*3,a=R()*6.28,u=R()*v;pp[i]=x;pp[i+1]=y;pp[i+2]=z;pv[i]=Math.cos(a)*u;pv[i+1]=R()*v*.8;pv[i+2]=Math.sin(a)*u;pc[i]=c.r*2;pc[i+1]=c.g*2;pc[i+2]=c.b*2}}
// ---------- audio ----------
let A,eng,eg,nb,nx=0,stp=0;
function aud(){if(A){A.state=='suspended'&&A.resume();return}try{A=new AudioContext()}catch{return}eng=A.createOscillator();eng.type='sawtooth';const f=A.createBiquadFilter();f.frequency.value=260;eg=A.createGain();eg.gain.value=0;eng.connect(f);f.connect(eg);eg.connect(A.destination);eng.start();
nb=A.createBuffer(1,A.sampleRate,A.sampleRate);const d=nb.getChannelData(0);for(let i=0;i<d.length;i++)d[i]=R()*2-1}
function tone(f,d,ty,v,f2,at=0){if(!A||!S.snd)return;const o=A.createOscillator(),g=A.createGain(),n=A.currentTime+at;o.type=ty;o.frequency.setValueAtTime(f,n);f2&&o.frequency.exponentialRampToValueAtTime(f2,n+d);g.gain.setValueAtTime(v,n);g.gain.exponentialRampToValueAtTime(.001,n+d);o.connect(g);g.connect(A.destination);o.start(n);o.stop(n+d)}
function noise(d,v,fc){if(!A||!S.snd)return;const s=A.createBufferSource(),f=A.createBiquadFilter(),g=A.createGain(),n=A.currentTime;s.buffer=nb;f.frequency.setValueAtTime(fc,n);f.frequency.exponentialRampToValueAtTime(80,n+d);g.gain.setValueAtTime(v,n);g.gain.exponentialRampToValueAtTime(.001,n+d);s.connect(f);f.connect(g);g.connect(A.destination);s.start(n,0,d)}
const BASS=[55,55,82,55,65,65,98,73],ARP=[220,262,330,392];
function music(){if(!A||!S.snd||st!='play')return;if(nx<A.currentTime)nx=A.currentTime;while(nx<A.currentTime+.12){const a=nx-A.currentTime;tone(BASS[stp>>1&7],.18,'sawtooth',.05,0,a);if(stp&1)tone(ARP[stp>>1&3]*(stp&8?2:1),.1,'square',.02,0,a);stp++;nx+=.14}}
// ---------- fx ----------
const PAL=[0x0a1230,0x2a0a30,0x0a2a2a,0x301a08],tc=new T.Color(),v3=new T.Vector3(),RG=[],rgg=new T.RingGeometry(.6,1,32).rotateX(-Math.PI/2),stk=[],stm=new T.MeshBasicMaterial({color:0x9fc4ff,transparent:true,opacity:0,depthWrite:false});
for(let i=0;i<36;i++){const m=new T.Mesh(gb,stm);m.position.set((R()<.5?-1:1)*(6.8+R()*10),.3+R()*5,-R()*120);m.scale.set(.05,.05,1);stk.push(m);sc.add(m)}
{const n=300,a=new Float32Array(n*3);for(let i=0;i<n;i++){a[i*3]=(R()-.5)*300;a[i*3+1]=12+R()*60;a[i*3+2]=-60-R()*140}const g=new T.BufferGeometry();g.setAttribute('position',new T.BufferAttribute(a,3));sc.add(new T.Points(g,new T.PointsMaterial({size:1.6,color:0xffffff,sizeAttenuation:false,fog:false,transparent:true,opacity:.8})))}
function ring(x,z,col,sz){const m=new T.Mesh(rgg,new T.MeshBasicMaterial({color:new T.Color(col).multiplyScalar(2),transparent:true,opacity:.9,blending:T.AdditiveBlending,depthWrite:false,side:T.DoubleSide}));m.position.set(x,.15,z);m.userData={s:sz,a:0};sc.add(m);RG.push(m)}
function flash(c,o){const f=$('fl');f.style.transition='none';f.style.background=c;f.style.opacity=o;f.offsetWidth;f.style.transition='opacity .4s';f.style.opacity=0}
function pop(txt,p,col){v3.copy(p);v3.y+=1.5;v3.project(cam);if(v3.z>1)return;const d=document.createElement('div');d.className='pp';d.textContent=txt;d.style.color=col;d.style.left=(v3.x*.5+.5)*innerWidth+'px';d.style.top=(-v3.y*.5+.5)*innerHeight+'px';document.body.appendChild(d);setTimeout(()=>d.remove(),800)}
// ---------- state ----------
let ts=1,boss=null,nbs=800,bn=0,EB=[],st='menu',mh=100,pw={sh:0,ms:0},P=[],sp=22,score=0,coins=0,hp=100,inv=0,t=0,shake=0,spT=2,cT=1,fire=0,px=0,vx=0,tx=0,E=[],B=[],C=[],drag=null,sh=0;const keys={};
const pl=mk(1.7,1,3.6,0x168bff,1);
const shm=new T.Mesh(new T.SphereGeometry(2.6,20,14),new T.MeshBasicMaterial({color:0x40ffd0,transparent:true,opacity:.22,depthWrite:false}));shm.position.y=1;shm.visible=false;pl.add(shm);
const gp=new T.OctahedronGeometry(.7),pm=[bas(0x40ffd0,2.5),bas(0xff3fa0,2.5)];
const TY=[{w:1.7,h:1,l:3.4,hp:3,vf:.4,c:[0xd93636,0x1fb5a8,0xe8ecf8,0x7a4fd0]},{w:1.6,h:.9,l:3.2,hp:2,vf:.65,c:[0xffc629,0xff7a1a]},{w:2,h:1.8,l:5.2,hp:9,vf:.3,c:[0x2a3550,0x8a93a8]}];
const gc=new T.CylinderGeometry(.45,.45,.12,16).rotateX(Math.PI/2),cm=bas(0xffc629,2),bm=bas(0xffe070,2.5);
const rm=a=>{for(const o of a)sc.remove(o.m||o)};
function reset(){rm(E);rm(B);rm(C);rm(P);rm(EB);if(boss)sc.remove(boss.m);boss=null;nbs=800;bn=0;EB=[];$('bbw').classList.add('hide');E=[];B=[];C=[];P=[];mh=100+S.up.a*20;hp=mh;pw.sh=pw.ms=0;shm.visible=false;score=0;coins=0;inv=0;px=tx=vx=0;sp=28;spT=1.5;cT=1;fire=0;shake=0;pl.visible=true;hud()}
function spawn(lv){const l=R()*5|0;if(E.some(e=>e.lane==l&&e.m.position.z<-55))return;const r=R(),k=lv>1.5&&r>.8?2:lv>.5&&r<.3?1:0,d=TY[k],m=mk(d.w,d.h,d.l,d.c[R()*d.c.length|0]);m.position.set(X(l),0,-95);
E.push({m,lane:l,hp:d.hp*(1+lv*.2),vf:d.vf,w:d.w,l:d.l,big:k==2,pop:0})}
function coin(x,z){const m=new T.Mesh(gc,cm);m.position.set(x,.9,z);sc.add(m);C.push(m)}
function kill(e){score+=e.big?100:50;emit(e.m.position.x,.8,e.m.position.z,e.big?60:34,0xff7a20,e.big?14:9);emit(e.m.position.x,.8,e.m.position.z,12,0xffe070,12);shake=Math.max(shake,e.big?.7:.4);noise(.4,.35,1800);ring(e.m.position.x,e.m.position.z,0xff7a20,e.big?7:4);pop('+'+(e.big?100:50),e.m.position,'#ffd040');
for(let i=0;i<(e.big?5:2);i++)coin(e.m.position.x+(R()-.5)*2,e.m.position.z-i*2);
if(R()<(e.big?.7:.14)){const ty=R()*2|0,m=new T.Mesh(gp,pm[ty]);m.position.set(e.m.position.x,1,e.m.position.z);m.userData.ty=ty;sc.add(m);P.push(m)}
sc.remove(e.m);e.dead=1}
function killBoss(bo){const p=bo.m.position;score+=500;boss=null;nbs=score+1200;bn++;$('bbw').classList.add('hide');
emit(p.x,1.5,p.z,90,0xff7a20,18);emit(p.x,1.5,p.z,40,0xffe070,14);shake=1.4;ts=.3;flash('#fff',.7);ring(p.x,p.z,0xff7a20,14);ring(p.x,p.z,0xffe070,9);pop('+500',p,'#ffe070');noise(1,.5,2600);vib([60,40,120]);
for(let i=0;i<12;i++)coin(p.x+(R()-.5)*5,p.z+i*1.5);
{const m=new T.Mesh(gp,pm[0]);m.position.set(p.x,1,p.z+4);m.userData.ty=0;sc.add(m);P.push(m)}
sc.remove(bo.m);hud()}
function hurt(d){if(inv>0)return;if(pw.sh>0){pw.sh=0;inv=.8;shake=.5;noise(.3,.3,2000);tone(600,.2,'sine',.1,200);flash('#40ffd0',.3);ring(px,0,0x40ffd0,6);emit(px,1,0,30,0x40ffd0,12);hud();return}hp-=d;inv=.8;shake=1;vib(40);noise(.3,.4,900);tone(120,.25,'sawtooth',.12,50);flash('#ff2030',.45);emit(px,1,0,24,0xfff0a0,10);hud();if(hp<=0)die()}
function die(){st='over';ts=.4;flash('#ff2030',.6);ring(px,0,0xff5020,8);pl.visible=false;emit(px,1,0,90,0xff5020,18);noise(.8,.6,2400);vib(150);S.best=Math.max(S.best,score|0);save();
$('fs').textContent=score|0;$('fc').textContent='+'+coins+' 🪙';$('fb').textContent=TX[S.lang].best+' '+S.best;$('hud').classList.add('hide');$('over').classList.remove('hide');tr()}
function hud(){$('hp').style.width=Math.max(0,hp/mh*100)+'%';$('hp').style.background=hp<mh*.3?'#ff354d':'';$('sc').textContent=score|0;$('co').textContent=coins+' 🪙';$('pu').textContent=(pw.sh>0?'🛡 '+Math.ceil(pw.sh)+'s  ':'')+(pw.ms>0?'🔱 '+Math.ceil(pw.ms)+'s':'')}
function start(){aud();reset();st='play';$('menu').classList.add('hide');$('over').classList.add('hide');$('hud').classList.remove('hide')}
function menu(){st='menu';$('over').classList.add('hide');$('hud').classList.add('hide');$('menu').classList.remove('hide');tr()}
$('play').onclick=start;$('again').onclick=start;$('home').onclick=menu;
$('lang').onclick=()=>{S.lang=S.lang=='ar'?'en':'ar';save();tr()};$('snd').onclick=()=>{S.snd^=1;save();tr();aud()};
for(const k of['f','a'])$('u'+k).onclick=()=>{const l=S.up[k];if(l>=5||S.coins<UC(k))return;S.coins-=UC(k);S.up[k]++;save();tr();tone(660,.1,'sine',.1,1320)};
$('uq').onclick=()=>{S.q^=1;save();qual();tr()};
function qual(){bl.enabled=!!S.q;const r=Math.min(devicePixelRatio,S.q?2:1);ren.setPixelRatio(r);comp.setPixelRatio(r);fit()}
addEventListener('pointerdown',e=>{aud();drag={x:e.clientX,p:tx}});addEventListener('pointermove',e=>{if(drag)tx=cl(drag.p+(e.clientX-drag.x)/innerWidth*15,-5,5)});
addEventListener('pointerup',()=>drag=null);addEventListener('keydown',e=>keys[e.key]=1);addEventListener('keyup',e=>keys[e.key]=0);
document.addEventListener('visibilitychange',()=>{if(document.hidden&&st=='play')menu()});
// ---------- update ----------
function scenery(dt,v){rt.offset.y+=v*dt/16;for(const m of scen){m.position.z+=v*dt;if(m.position.z>12)m.position.z-=204}}
function upd(dt){t+=dt;sp=Math.min(62,28+score*.012);score+=dt*sp*.2;const lv=score/400;
if(keys.ArrowLeft||keys.a)tx-=18*dt;if(keys.ArrowRight||keys.d)tx+=18*dt;tx=cl(tx,-5,5);
const n=px+(tx-px)*Math.min(1,dt*10);vx=(n-px)/dt;px=n;pl.position.x=px;pl.rotation.z=-vx*.012;pl.rotation.y=-vx*.025;inv-=dt;pl.visible=inv<=0||(t*20|0)%2==0;
pw.sh=Math.max(0,pw.sh-dt);pw.ms=Math.max(0,pw.ms-dt);shm.visible=pw.sh>0;
if((fire-=dt)<=0){fire=.2*(1-.07*S.up.f);for(const o of pw.ms>0?[-.8,0,.8]:[0]){const m=new T.Mesh(gb,bm);m.scale.set(.2,.2,1.4);m.position.set(px+o,1,-2.2);sc.add(m);B.push({m,life:1.2})}tone(900,.06,'square',.03,300);emit(px,1,-2.4,2,0xffe070,3)}
if((spT-=dt)<=0){spT=Math.max(.7,2-lv*.12)*(.8+R()*.4);if(!boss)spawn(lv)}
if((cT-=dt)<=0){cT=1.2;const l=R()*5|0;for(let i=0;i<4;i++)coin(X(l),-85-i*3.2)}
for(const b of B){b.m.position.z-=95*dt;b.life-=dt;if(b.life<=0){b.dead=1;sc.remove(b.m);continue}
 for(const e of E)if(!e.dead&&Math.abs(b.m.position.x-e.m.position.x)<e.w/2+.2&&Math.abs(b.m.position.z-e.m.position.z)<e.l/2){e.hp--;e.pop=.12;emit(b.m.position.x,1,b.m.position.z,5,0xffd040,6);b.dead=1;sc.remove(b.m);if(e.hp<=0)kill(e);break}}
if(!boss&&score>=nbs){const d=mk(3.4,2.2,6,0x8a1030,1);d.position.set(0,0,-90);boss={m:d,hp:40+bn*20,max:40+bn*20,t:0,f:2,pop:0,w:3.4,l:6};$('bbw').classList.remove('hide');tone(90,.8,'sawtooth',.15,40);vib(80)}
if(boss){const bo=boss,p=bo.m.position;p.z=Math.min(-34,p.z+sp*.5*dt);bo.t+=dt;p.x=Math.sin(bo.t*.8)*4.2;bo.pop=Math.max(0,bo.pop-dt);bo.m.scale.setScalar(1+bo.pop);
 if((bo.f-=dt)<=0){bo.f=Math.max(.6,1.2-bn*.1);const m=new T.Mesh(gb,bas(0xff2030,2.5));m.scale.set(.5,.5,1.6);m.position.set(px,1,p.z+3.5);sc.add(m);EB.push(m);tone(200,.15,'square',.05,80)}
 for(const b of B)if(!b.dead&&Math.abs(b.m.position.x-p.x)<bo.w/2+.2&&Math.abs(b.m.position.z-p.z)<bo.l/2){bo.hp--;bo.pop=.06;b.dead=1;sc.remove(b.m);emit(b.m.position.x,1,b.m.position.z,5,0xffd040,6);if(bo.hp<=0){killBoss(bo);break}}
 if(boss)$('bb').style.width=boss.hp/boss.max*100+'%'}
for(let i=EB.length-1;i>=0;i--){const m=EB[i];m.position.z+=(sp+40)*dt;if(Math.abs(m.position.x-px)<1.1&&Math.abs(m.position.z)<2){hurt(15);sc.remove(m);EB.splice(i,1);continue}if(m.position.z>10){sc.remove(m);EB.splice(i,1)}}
for(const e of E){if(e.dead)continue;const p=e.m.position;p.z+=sp*e.vf*dt;e.pop=Math.max(0,e.pop-dt);e.m.scale.setScalar(1+e.pop);
 for(const o of E)if(o!==e&&!o.dead&&o.lane==e.lane&&o.m.position.z>p.z){const lim=o.m.position.z-(o.l+e.l)/2-1;if(p.z>lim)p.z=lim}
 if(Math.abs(px-p.x)<(1.7+e.w)/2-.15&&Math.abs(p.z)<(3.6+e.l)/2-.3){hurt(25);kill(e);continue}if(p.z>14){e.dead=1;sc.remove(e.m)}}
for(let i=C.length-1;i>=0;i--){const m=C[i];m.position.z+=sp*dt;m.rotation.y+=dt*5;
 if(Math.abs(m.position.x-px)<1.2&&Math.abs(m.position.z)<2.2){coins++;S.coins++;tone(880,.08,'sine',.1,1400);emit(m.position.x,1,m.position.z,6,0xffc629,6);sc.remove(m);C.splice(i,1);hud();continue}
 if(m.position.z>10){sc.remove(m);C.splice(i,1)}}
for(let i=P.length-1;i>=0;i--){const m=P[i];m.position.z+=sp*dt;m.rotation.y+=dt*3;m.rotation.x+=dt*2;if(Math.abs(m.position.x-px)<1.4&&Math.abs(m.position.z)<2.4){if(m.userData.ty)pw.ms=10;else pw.sh=15;tone(500,.15,'triangle',.12,1200);flash(m.userData.ty?'#ff3fa0':'#40ffd0',.25);ring(m.position.x,m.position.z,m.userData.ty?0xff3fa0:0x40ffd0,5);pop(m.userData.ty?'🔱':'🛡',m.position,'#fff');emit(m.position.x,1,m.position.z,16,m.userData.ty?0xff3fa0:0x40ffd0,9);sc.remove(m);P.splice(i,1);hud();continue}if(m.position.z>10){sc.remove(m);P.splice(i,1)}}
E=E.filter(e=>!e.dead);B=B.filter(b=>!b.dead);
emit(px+(R()-.5)*1.2,.5,2,1,hp<30?0x888888:0x4090ff,2);if(((t*60)|0)%4==0)hud()}
// ---------- loop ----------
let last=performance.now();
function loop(now){const rd=Math.min(.05,(now-last)/1000)||.016,dt=rd*ts;ts+=(1-ts)*Math.min(1,rd*2.5);last=now;
if(st=='play'){upd(dt);scenery(dt,sp)}else{scenery(dt,st=='menu'?18:6);t+=dt;px+=(Math.sin(t*.6)*3-px)*dt;pl.position.x=st=='menu'?px:pl.position.x}
for(let i=0;i<N*3;i+=3){pp[i]+=pv[i]*dt;pp[i+1]+=pv[i+1]*dt;pp[i+2]+=pv[i+2]*dt+(st=='play'?sp*dt:0);const f=Math.pow(.05,dt);pc[i]*=f;pc[i+1]*=f;pc[i+2]*=f;pv[i+1]-=9*dt;if(pp[i+1]<0){pp[i+1]=-99}}
{const vv=st=='play'?sp:st=='menu'?18:6;stm.opacity=cl((vv-20)/60,0,.4);for(const m of stk){m.position.z+=vv*2.4*dt;m.scale.z=vv*.25;if(m.position.z>14){m.position.z=-120;m.position.x=(R()<.5?-1:1)*(6.8+R()*10);m.position.y=.3+R()*5}}
for(let i=RG.length-1;i>=0;i--){const m=RG[i],u=m.userData;u.a+=dt*2.2;m.position.z+=(st=='play'?sp:0)*dt;m.scale.setScalar(1+u.a*u.s);m.material.opacity=Math.max(0,.9*(1-u.a));if(u.a>=1){sc.remove(m);m.material.dispose();RG.splice(i,1)}}
tc.set(PAL[st=='play'?(score/1500|0)%4:0]);sc.background.lerp(tc,Math.min(1,dt*.6));sc.fog.color.copy(sc.background);bl.strength=.75+(st=='play'?cl((sp-28)*.012,0,.4):0)}
pg.attributes.position.needsUpdate=pg.attributes.color.needsUpdate=true;
shake*=Math.pow(.01,dt);const sx=(R()-.5)*shake*.6,sy=(R()-.5)*shake*.6,cx=pl.position.x*.5;cam.position.set(cx+sx,9+sy,13);cam.lookAt(cx,0,-10);
cam.fov=bf+(sp-28)*.12+(st=='play'?0:-4);cam.updateProjectionMatrix();
if(eg){eg.gain.value=st=='play'&&S.snd?.05:0;eng.frequency.value=48+sp*2.2}music();comp.render();requestAnimationFrame(loop)}
qual();tr();pl.position.z=0;requestAnimationFrame(loop);
