// Render latar tema Kaca (kota senja di tepi air) ke webp. Pakai: cd web && node ../tools/gen_frost_bg.cjs <outDir>
// Semua digambar prosedural (noise fraktal, siluet, jendela, riak air): tanpa foto pihak lain.
const { chromium } = require('playwright'); const fs = require('fs'); const path = require('path')
const W = 1800, H = 1200
const PAL = {
  light: { skyT: [88, 112, 150], skyM: [196, 150, 120], skyB: [255, 196, 130], sun: [255, 214, 150], cloudLit: [255, 226, 190], cloudShade: [92, 98, 128], far: [118, 108, 124], near: [52, 50, 64], win: .28, waterT: [92, 96, 120], waterB: [34, 38, 52], haze: [236, 178, 130], sx: .7, sy: 1 },
  dark: { skyT: [6, 12, 30], skyM: [26, 40, 78], skyB: [96, 92, 128], sun: [150, 140, 190], cloudLit: [120, 126, 170], cloudShade: [14, 20, 44], far: [24, 32, 58], near: [8, 12, 26], win: .9, waterT: [18, 26, 52], waterB: [4, 7, 16], haze: [70, 70, 112], sx: .7, sy: 1 },
  pagi: { skyT: [112, 150, 204], skyM: [186, 198, 218], skyB: [255, 214, 176], sun: [255, 232, 190], cloudLit: [255, 240, 226], cloudShade: [128, 144, 178], far: [150, 162, 186], near: [66, 78, 102], win: .12, waterT: [118, 148, 190], waterB: [40, 60, 92], haze: [255, 222, 190], sx: .22, sy: .92 },
  siang: { skyT: [44, 116, 208], skyM: [104, 168, 228], skyB: [190, 222, 245], sun: [255, 255, 235], cloudLit: [255, 255, 255], cloudShade: [128, 156, 196], far: [112, 144, 184], near: [48, 70, 104], win: .04, waterT: [70, 128, 186], waterB: [18, 50, 92], haze: [200, 226, 245], sx: .62, sy: .1 },
}
const page = `<canvas id=c width=${W} height=${H}></canvas><script>
const W=${W},H=${H},P=${JSON.stringify(PAL)};
function rng(s){return()=>(s=(s*1664525+1013904223)>>>0)/4294967296}
function mk(seed){const r=rng(seed),g=[];for(let i=0;i<257;i++)g.push(r());const p=[];for(let i=0;i<512;i++)p.push(Math.floor(g[i%256]*256));
 const f=t=>t*t*(3-2*t),L=(a,b,t)=>a+(b-a)*t,h=(x,y)=>g[(p[x&255]+y*57)&255 ? (p[(x&255)]+ (y&255)*31)%256 : 0];
 const n=(x,y)=>{const xi=Math.floor(x),yi=Math.floor(y),xf=f(x-xi),yf=f(y-yi);return L(L(h(xi,yi),h(xi+1,yi),xf),L(h(xi,yi+1),h(xi+1,yi+1),xf),yf)};
 return (x,y,o=6)=>{let a=.5,s=0,t=0;for(let i=0;i<o;i++){s+=a*n(x,y);t+=a;x*=2.03;y*=2.03;a*=.5}return s/t}}
const mix=(a,b,t)=>a.map((v,i)=>v+(b[i]-v)*t),rgb=(c,a=1)=>'rgba('+c.map(Math.round)+','+a+')';
function draw(mode){const c=document.getElementById('c'),x=c.getContext('2d'),q=P[mode],R=rng(mode=='dark'?9:5),HZ=H*.62;
 // langit
 const gs=x.createLinearGradient(0,0,0,HZ);gs.addColorStop(0,rgb(q.skyT));gs.addColorStop(.55,rgb(q.skyM));gs.addColorStop(1,rgb(q.skyB));x.fillStyle=gs;x.fillRect(0,0,W,HZ);
 const sg=x.createRadialGradient(W*q.sx,HZ*q.sy,0,W*q.sx,HZ*q.sy,W*.5);sg.addColorStop(0,rgb(q.sun,.9));sg.addColorStop(1,rgb(q.sun,0));x.fillStyle=sg;x.fillRect(0,0,W,HZ);
 // awan: noise fraktal, sisi bawah/arah matahari terang
 const nz=mk(3),img=x.getImageData(0,0,W,HZ|0),d=img.data;
 for(let j=0;j<HZ;j++){for(let i=0;i<W;i++){const u=i/W*3.2,v=j/H*5.5;let m=nz(u+nz(u*.7,v*.7,3)*.9,v*1.6,6);const band=Math.max(0,1-Math.abs(j/HZ-.38)*1.9);m=Math.max(0,(m-.46)*3.1)*(.35+band);if(m<=.01)continue;m=Math.min(1,m);
   const lit=Math.min(1,Math.max(0,.55+(j/HZ-.3)*.9+(1-Math.abs(i/W-.7))*.35-nz(u*2,v*2,3)*.5)),col=mix(q.cloudShade,q.cloudLit,lit),k=(j*W+i)*4,a=m*.92;
   d[k]=d[k]*(1-a)+col[0]*a;d[k+1]=d[k+1]*(1-a)+col[1]*a;d[k+2]=d[k+2]*(1-a)+col[2]*a}}
 x.putImageData(img,0,0);
 // kota: tiga lapis, makin dekat makin gelap dan tinggi
 const layers=[{col:mix(q.far,q.haze,.55),hmin:60,hmax:230,w:[34,70],a:1,win:0},{col:mix(q.far,q.near,.45),hmin:90,hmax:330,w:[40,86],a:1,win:.5},{col:q.near,hmin:110,hmax:440,w:[56,120],a:1,win:1}];
 for(const L of layers){let px=-30;while(px<W){const bw=L.w[0]+R()*(L.w[1]-L.w[0]),bh=L.hmin+Math.pow(R(),1.7)*(L.hmax-L.hmin);
   x.fillStyle=rgb(L.col,L.a);x.fillRect(px,HZ-bh,bw,bh+2);
   if(R()<.22){x.fillRect(px+bw*.4,HZ-bh-30-R()*50,bw*.12,60)} // antena
   if(L.win){const cols=Math.floor(bw/9),rows=Math.floor(bh/13);for(let r=0;r<rows;r++)for(let k=0;k<cols;k++)if(R()<q.win*L.win*.5){x.fillStyle='rgba(255,'+(196+R()*40|0)+','+(120+R()*60|0)+','+(.35+R()*.5)+')';x.fillRect(px+4+k*9,HZ-bh+6+r*13,4,6)}}
   px+=bw+R()*6}
  // kabut antar lapis
  const hz=x.createLinearGradient(0,HZ-300,0,HZ);hz.addColorStop(0,rgb(q.haze,0));hz.addColorStop(1,rgb(q.haze,.22));x.fillStyle=hz;x.fillRect(0,HZ-300,W,300)}
 // air
 const gw=x.createLinearGradient(0,HZ,0,H);gw.addColorStop(0,rgb(mix(q.waterT,q.haze,.35)));gw.addColorStop(.25,rgb(q.waterT));gw.addColorStop(1,rgb(q.waterB));x.fillStyle=gw;x.fillRect(0,HZ,W,H-HZ);
 const w2=mk(8);for(let j=HZ|0;j<H;j+=2){const t=(j-HZ)/(H-HZ);for(let i=0;i<W;i+=3){const v=w2(i/(260+t*500),j/(5+t*14),3);if(v>.56){x.fillStyle='rgba('+q.sun.map(Math.round)+','+(Math.min(.5,(v-.56)*2.2)*(1-t*.6)*(mode=='dark'?.45:.8))+')';x.fillRect(i,j,3+t*16,1.4)}else if(v<.4){x.fillStyle='rgba(0,0,0,'+((.4-v)*.5*(.4+t))+')';x.fillRect(i,j,3+t*16,1.4)}}}
 // pantulan kota: salinan terbalik, redup
 x.save();x.globalAlpha=.16;x.translate(0,HZ*2);x.scale(1,-1);x.drawImage(c,0,HZ-260,W,260,0,HZ,W,260);x.restore();
 // butir film + vinyet
 const g2=x.getImageData(0,0,W,H),dd=g2.data,r3=rng(77);for(let k=0;k<dd.length;k+=4){const n=(r3()-.5)*9;dd[k]+=n;dd[k+1]+=n;dd[k+2]+=n}x.putImageData(g2,0,0);
 const vg=x.createRadialGradient(W/2,H*.5,H*.35,W/2,H*.5,W*.75);vg.addColorStop(0,'rgba(0,0,0,0)');vg.addColorStop(1,'rgba(0,0,0,.35)');x.fillStyle=vg;x.fillRect(0,0,W,H);
 return c.toDataURL('image/png')}
window.draw=draw</script>`
;(async () => {
  const out = process.argv[2]; fs.mkdirSync(out, { recursive: true })
  const b = await chromium.launch(); const p = await b.newPage({ viewport: { width: W, height: H } }); await p.setContent(page)
  for (const m of ['light', 'dark', 'pagi', 'siang']) { const url = await p.evaluate((m) => window.draw(m), m); fs.writeFileSync(path.join(out, `frost-${m}.png`), Buffer.from(url.split(',')[1], 'base64')) }
  await b.close()
})()
