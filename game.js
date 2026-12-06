(() => {
const canvas = document.getElementById('game');
const ctx = canvas.getContext('2d');
const scoreEl = document.getElementById('score');
const speedEl = document.getElementById('speed');
const bestEl = document.getElementById('best');
const overlay = document.getElementById('overlay');
const titleEl = document.getElementById('overlay-title');
const textEl = document.getElementById('overlay-text');
const startBtn = document.getElementById('start-btn');
const crashEl = document.getElementById('crash');
const pauseBtn = document.getElementById('pause-btn');

let W=360,H=640,dpr=1, running=false, paused=false, gameOver=false;
let score=0, speed=5, roadOffset=0, spawnTimer=0, coinTimer=0, last=0;
let best=Number(localStorage.getItem('anestyRacingBest')||0);
let lane=1, playerX=0, enemies=[], coins=[], particles=[];
let left=false,right=false;
bestEl.textContent=best;

function resize(){
  const r=canvas.getBoundingClientRect(); dpr=Math.min(devicePixelRatio||1,2);
  W=r.width; H=r.height; canvas.width=Math.floor(W*dpr); canvas.height=Math.floor(H*dpr);
  ctx.setTransform(dpr,0,0,dpr,0,0);
  playerX=laneCenter(lane);
}
function road(){return {left:W*.12,right:W*.88,width:W*.76}}
function laneCenter(i){const r=road();return r.left+r.width*(i+.5)/3}
function roundedRect(x,y,w,h,r,color){ctx.fillStyle=color;ctx.beginPath();ctx.roundRect(x,y,w,h,r);ctx.fill()}
function drawCar(x,y,w,h,color,isPlayer=false){
  // Shadow
  ctx.fillStyle='#0007';ctx.beginPath();ctx.ellipse(x+w/2,y+h*.88,w*.65,h*.16,0,0,Math.PI*2);ctx.fill();
  roundedRect(x,y,w,h,Math.max(5,w*.2),color);
  roundedRect(x+w*.14,y+h*.17,w*.72,h*.27,5,isPlayer?'#a9f1ff':'#c6d8e8');
  roundedRect(x+w*.18,y+h*.52,w*.64,h*.19,4,isPlayer?'#087eaa':'#24354c');
  ctx.fillStyle='#fff4c1';ctx.fillRect(x+w*.12,y+h*.04,w*.18,h*.06);ctx.fillRect(x+w*.70,y+h*.04,w*.18,h*.06);
  ctx.fillStyle='#ff425c';ctx.fillRect(x+w*.12,y+h*.87,w*.18,h*.07);ctx.fillRect(x+w*.70,y+h*.87,w*.18,h*.07);
  if(isPlayer){ctx.fillStyle='#09243b';ctx.font=`bold ${Math.max(7,w*.18)}px Arial`;ctx.textAlign='center';ctx.fillText('A',x+w/2,y+h*.46)}
}
function drawRoad(dt){
  const r=road();
  ctx.fillStyle='#183d2e';ctx.fillRect(0,0,W,H);
  // roadside stripes
  for(let y=-50+(roadOffset%70);y<H;y+=70){ctx.fillStyle='#2d6845';ctx.fillRect(0,y,r.left-5,35);ctx.fillRect(r.right+5,y,W-r.right,35)}
  ctx.fillStyle='#303947';ctx.fillRect(r.left,0,r.width,H);
  ctx.fillStyle='#e7e9ee';ctx.fillRect(r.left,0,5,H);ctx.fillRect(r.right-5,0,5,H);
  ctx.fillStyle='#d5d9df';
  for(let i=1;i<3;i++)for(let y=-65+(roadOffset%65);y<H;y+=65)ctx.fillRect(r.left+r.width*i/3-2,y,4,34);
  roadOffset=(roadOffset+speed*dt*.06)%65;
}
function drawBackground(){
  ctx.fillStyle='#8bc9e8';ctx.fillRect(0,0,W,H*.25);
  // distant hills
  ctx.fillStyle='#407b69';ctx.beginPath();ctx.moveTo(0,H*.25);ctx.lineTo(W*.2,H*.13);ctx.lineTo(W*.42,H*.25);ctx.lineTo(W*.7,H*.12);ctx.lineTo(W,H*.25);ctx.fill();
}
function spawnEnemy(){
  const l=Math.floor(Math.random()*3);
  enemies.push({lane:l,y:-100,color:['#f04e61','#f5a623','#8b75f5','#e8edf5'][Math.floor(Math.random()*4)],w:W*.13,h:W*.24});
}
function spawnCoin(){coins.push({lane:Math.floor(Math.random()*3),y:-30,r:W*.025})}
function moveLane(dir){if(!running||paused)return;lane=Math.max(0,Math.min(2,lane+dir))}
function start(){
  score=0;speed=5;lane=1;enemies=[];coins=[];particles=[];spawnTimer=0;coinTimer=0;roadOffset=0;
  gameOver=false;paused=false;running=true;playerX=laneCenter(lane);
  overlay.classList.add('hidden');crashEl.classList.add('hidden');pauseBtn.textContent='Ⅱ';last=performance.now();
}
function end(){
  running=false;gameOver=true;crashEl.classList.remove('hidden');
  if(score>best){best=score;localStorage.setItem('anestyRacingBest',best);bestEl.textContent=best}
  titleEl.innerHTML='FIN DE<br><span>COURSE</span>';
  textEl.textContent=`Ton score : ${score}. ${score>=best?'Nouveau record !':'Essaie de battre ton record !'}`;
  startBtn.textContent='REJOUER';
  overlay.classList.remove('hidden');
}
function togglePause(){
  if(!running)return;
  paused=!paused;pauseBtn.textContent=paused?'▶':'Ⅱ';
  if(paused){titleEl.innerHTML='PAUSE';textEl.textContent='Reprends quand tu es prêt.';startBtn.textContent='REPRENDRE';overlay.classList.remove('hidden')}
  else{overlay.classList.add('hidden');last=performance.now()}
}
function update(dt){
  speed=Math.min(13,5+score/180);
  score+=Math.floor(dt*speed*.035);
  scoreEl.textContent=score;speedEl.textContent=Math.round(speed*12);
  const target=laneCenter(lane);playerX+=(target-playerX)*Math.min(1,dt*.018);
  spawnTimer+=dt;if(spawnTimer>Math.max(520,1150-score*1.2)){spawnEnemy();spawnTimer=0}
  coinTimer+=dt;if(coinTimer>1150){spawnCoin();coinTimer=0}
  const carW=W*.13,carH=W*.24,py=H*.76;
  enemies.forEach(e=>e.y+=speed*dt*.085);
  coins.forEach(c=>c.y+=speed*dt*.085);
  enemies=enemies.filter(e=>e.y<H+100);coins=coins.filter(c=>c.y<H+40);
  for(const e of enemies){
    const ex=laneCenter(e.lane)-carW/2;
    if(Math.abs(playerX-(ex))<carW*.78 && Math.abs(py-e.y)<carH*.75){end();return}
  }
  for(let i=coins.length-1;i>=0;i--){
    const c=coins[i],cx=laneCenter(c.lane);
    if(Math.abs(playerX+carW/2-cx)<carW*.65 && Math.abs(py+carH/2-c.y)<carH*.7){score+=25;coins.splice(i,1)}
  }
}
function render(){
  drawBackground();drawRoad(16);
  const carW=W*.13,carH=W*.24,py=H*.76;
  // coins
  coins.forEach(c=>{const x=laneCenter(c.lane);ctx.fillStyle='#ffd34e';ctx.beginPath();ctx.arc(x,c.y,c.r*1.7,0,Math.PI*2);ctx.fill();ctx.strokeStyle='#fff0a1';ctx.lineWidth=2;ctx.stroke();ctx.fillStyle='#9b6410';ctx.font='bold 11px Arial';ctx.textAlign='center';ctx.fillText('$',x,c.y+4)});
  enemies.forEach(e=>drawCar(laneCenter(e.lane)-carW/2,e.y,carW,carH,e.color));
  drawCar(playerX,py,carW,carH,'#16c9f4',true);
}
function loop(t){
  const dt=Math.min(40,t-last||16);last=t;
  if(running&&!paused)update(dt);
  render();
  requestAnimationFrame(loop);
}
startBtn.addEventListener('click',()=>{if(paused&&running){paused=false;overlay.classList.add('hidden');pauseBtn.textContent='Ⅱ';last=performance.now()}else start()});
pauseBtn.addEventListener('click',togglePause);
document.getElementById('left-btn').addEventListener('pointerdown',e=>{e.preventDefault();moveLane(-1)});
document.getElementById('right-btn').addEventListener('pointerdown',e=>{e.preventDefault();moveLane(1)});
window.addEventListener('keydown',e=>{if(['ArrowLeft','a','A'].includes(e.key))moveLane(-1);if(['ArrowRight','d','D'].includes(e.key))moveLane(1);if(e.key==='Escape'||e.key===' ')togglePause()});
window.addEventListener('resize',resize);
resize();requestAnimationFrame(loop);
})();