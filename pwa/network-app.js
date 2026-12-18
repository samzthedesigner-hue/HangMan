import {Game,MAX_WRONG} from "./core.js";
import {CATEGORY_NAMES} from "./words.js";
import {createHostPeer,acceptHostAnswer,createGuestPeer,send,closePeer} from "./network.js";
const root=document.getElementById("network-screen"),toastEl=document.getElementById("toast");
let net=null,timer=null,handshakeTimer=null,toastTimer=null;
if("serviceWorker" in navigator)navigator.serviceWorker.register("./sw.js").catch(()=>{});
const esc=s=>String(s??"").replace(/[&<>"']/g,c=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]));
function toast(s){toastEl.textContent=s;toastEl.classList.add("show");clearTimeout(toastTimer);toastTimer=setTimeout(()=>toastEl.classList.remove("show"),2500);}
function button(label,action,cls){return '<button class="btn '+(cls||'')+'" data-action="'+action+'">'+label+'</button>';}
function show(title,body){root.innerHTML='<div class="page-title"><a class="back" href="./" style="text-decoration:none">‹</a>'+title+'</div>'+body+'<a class="btn" href="./?fallback=passplay">Switch to Pass and Play</a>';}
function fallback(message){clearTimeout(timer);clearTimeout(handshakeTimer);net=null;root.innerHTML='<div class="page-title"><a class="back" href="./" style="text-decoration:none">‹</a>Local multiplayer unavailable</div><div class="panel"><p>'+esc(message)+'</p><p class="subtle">You can still play together on this device. Pass and Play needs no Bluetooth, Wi-Fi, hotspot or internet connection.</p></div><a class="btn primary" href="./?fallback=passplay">Continue with Pass and Play</a><a class="btn" href="./">Back to Hangman menu</a>';}
function nameValue(){return (document.getElementById("player-name")?.value||"Player").trim().slice(0,16)||"Player";}
function start(){
 if(!window.RTCPeerConnection){fallback("This browser does not provide the WebRTC connection feature required for PWA-to-PWA local multiplayer.");return;}
 show("Local Wi-Fi / Hotspot",'<p class="subtle">Connect 2–4 devices on the same Wi-Fi network or one player’s hotspot. No account, matchmaking server or internet connection is used. Exchange the connection codes between devices to pair them.</p>'+button("Host a game","host","primary")+button("Join a game","join"));
}
function hostSetup(){show("Host a game",'<label class="subtle">Your player name</label><input id="player-name" class="field" maxlength="16" value="Player">'+button("Create lobby","start-host","primary"));}
function joinSetup(){show("Join a game",'<label class="subtle">Your player name</label><input id="player-name" class="field" maxlength="16" value="Player"><h3 class="section-head">Host invite code</h3><textarea id="offer-code" class="copybox" placeholder="Paste the host invite code"></textarea>'+button("Create answer code","make-answer","primary"));}
async function startHost(){
 if(!window.RTCPeerConnection){toast("WebRTC is not supported by this browser.");return;}
 net={role:"host",name:nameValue(),names:[nameValue()],peers:[],pending:null,invite:"",started:false,over:false,recorded:false,game:null,wrong:[],alive:[],cur:0,category:"",note:""};
 lobby();
}
async function makeInvite(){
 if(!net||net.role!=="host"||net.pending||net.names.length>=4)return;
 try{let peer;peer=await createHostPeer(m=>hostMessage(peer,m),()=>hostDisconnected(peer));net.pending=peer;net.invite=peer.code;lobby();}
 catch(e){fallback("Could not create a local connection invite: "+e.message);}
}
async function acceptAnswer(){
 const code=document.getElementById("answer-code")?.value.trim();
 if(!code||!net?.pending){toast("Paste the player's answer code first.");return;}
 try{await acceptHostAnswer(net.pending,code);net.peers.push(net.pending);net.pending=null;net.invite="";lobby();toast("Connection accepted. Waiting for the player…");}
 catch(e){toast("Invalid or expired answer code.");}
}
async function makeAnswer(){
 if(!window.RTCPeerConnection){toast("WebRTC is not supported by this browser.");return;}
 const offer=document.getElementById("offer-code")?.value.trim();if(!offer){toast("Paste the host invite code first.");return;}
 const name=nameValue();
 net={role:"client",name,peer:null,channel:null,myIndex:-1,names:[],state:null,result:null,over:false,recorded:false};
 try{
  let peer;peer=await createGuestPeer(offer,m=>clientMessage(m),()=>clientClosed(),ch=>{net.channel=ch;send(ch,{t:"hello",name});});
  net.peer=peer;net.channel=peer.channel||null;net.answer=peer.code;
  show("Your answer code",'<p class="subtle">Copy this code and send it back to the host. Keep this page open while the host accepts it.</p><textarea id="answer-display" class="copybox" readonly>'+esc(peer.code)+'</textarea>'+button("Copy answer code","copy-answer","primary")+'<div class="panel" id="connection-status">Waiting for the host to accept your answer…</div>'+button("Cancel","leave"));
  handshakeTimer=setTimeout(()=>fallback("The host did not establish a connection in time. Check that both devices are on the same Wi-Fi/hotspot, then try again or use Pass and Play."),35000);
 }catch(e){fallback("Could not join the local multiplayer session: "+e.message);}
}
function lobby(){
 if(!net)return;const host=net.role==="host";
 const rows=net.names.map((n,i)=>'<div class="row"><span>'+(i===0?'👑 ':'')+esc(n)+'</span><strong>'+(i===0?'Host':'Player '+(i+1))+'</strong></div>').join("");
 let content='<p class="subtle">Players ('+net.names.length+'/4)</p>'+rows;
 if(host){
  content+='<h3 class="section-head">Connect another player</h3>'+button(net.pending?'Invite pending':'Create invite code','create-invite',net.pending?'':'primary');
  if(net.invite)content+='<textarea id="invite-display" class="copybox" readonly>'+esc(net.invite)+'</textarea>'+button("Copy invite code","copy-invite","small")+'<p class="subtle">Send the invite code to one player. They return an answer code. Create a separate invite for each additional player.</p>';
  if(net.pending)content+='<h3 class="section-head">Player answer code</h3><textarea id="answer-code" class="copybox" placeholder="Paste answer code here"></textarea>'+button("Accept player","accept-answer","primary");
  content+='<h3 class="section-head">Choose a category</h3><div class="menu-actions">'+CATEGORY_NAMES.map(c=>button(esc(c),'category')).join("")+'</div><p class="subtle">Choose a category to start once at least two players have joined. Maximum four players.</p>';
 }else content+='<div class="panel">Connected as '+esc(net.name)+'. Waiting for the host to start the game…</div>';
 content+=button("Leave lobby","leave");
 show(host?"Host lobby":"Game lobby",content);
}
function broadcast(m){if(net?.role==="host")net.peers.forEach(p=>send(p.channel,m));}
function hostMessage(peer,m){
 if(!net||net.role!=="host")return;
 if(m.t==="hello"){
  if(net.started||net.names.length>=4){send(peer.channel,{t:"full"});closePeer(peer);return;}
  let name=String(m.name||"Player").trim().slice(0,16)||"Player",base=name,k=2;while(net.names.includes(name))name=base+k++;
  peer.name=name;peer.index=net.names.length;net.names.push(name);
  send(peer.channel,{t:"welcome",name,index:peer.index});broadcast({t:"lobby",names:net.names});lobby();return;
 }
 if(m.t==="guess"&&net.started&&!net.over&&peer.index===net.cur)guess(peer.index,m.c);
 if(m.t==="back_to_lobby"&&net.over)backToLobby();
}
function hostDisconnected(peer){
 if(!net||net.role!=="host")return;const i=net.peers.indexOf(peer);if(i<0)return;
 if(!net.started){net.peers.splice(i,1);if(peer.index!=null)net.names.splice(peer.index,1);net.peers.forEach((p,j)=>p.index=j+1);broadcast({t:"lobby",names:net.names});lobby();return;}
 if(net.over||peer.index==null)return;net.alive[peer.index]=false;net.note=peer.name+" left";
 if(net.alive.filter(Boolean).length<=1){finish(net.alive.findIndex(Boolean),"is the last one standing!");return;}
 if(net.cur===peer.index)net.cur=nextAlive(net.cur);pushState();
}
function clientMessage(m){
 if(!net||net.role!=="client")return;
 if(m.t==="welcome"){clearTimeout(handshakeTimer);net.myIndex=m.index;const el=document.getElementById("connection-status");if(el)el.textContent="Connected as "+m.name+". Waiting for the host…";}
 else if(m.t==="lobby"){net.names=m.names||[];net.over=false;net.started=false;lobby();}
 else if(m.t==="start"||m.t==="state"){net.state=m;net.names=m.names||net.names;net.started=true;net.over=false;renderGame();}
 else if(m.t==="end"){net.result=m;net.over=true;recordResult(m);renderGame();}
 else if(m.t==="full"){toast("The lobby is full or the match has started.");leave();}
}
function clientClosed(){if(net?.role==="client")fallback("The connection to the host was lost.");}
function startMatch(category){
 if(net.names.length<2){toast("At least two players are needed.");return;}
 net.category=category;net.game=new Game(1);net.game.next(category);net.wrong=net.names.map(()=>0);net.alive=net.names.map(()=>true);
 net.cur=Math.floor(Math.random()*net.names.length);net.started=true;net.over=false;net.recorded=false;net.note="";
 const state=stateMessage("start");broadcast(state);renderGame();armTimer();
}
function mask(){return [...net.game.word].map(ch=>/[\p{L}]/u.test(ch)&&!net.game.guessed.includes(ch)?"_":ch).join("");}
function stateMessage(t){return {t,names:net.names,wrong:net.wrong,alive:net.alive,cur:net.cur,mask:mask(),g:net.game.guessed.join(""),cat:net.category,note:net.note||""};}
function aliveCount(){return net.alive.filter(Boolean).length;}
function nextAlive(i){for(let k=1;k<=net.alive.length;k++){const j=(i+k)%net.alive.length;if(net.alive[j])return j;}return i;}
function armTimer(){clearTimeout(timer);if(net.started&&!net.over&&aliveCount()>1)timer=setTimeout(()=>{if(!net||net.over)return;net.note=net.names[net.cur]+" ran out of time";net.cur=nextAlive(net.cur);pushState();},30000);}
function pushState(){broadcast(stateMessage("state"));renderGame();armTimer();}
function guess(idx,ch){
 if(!net.started||net.over||idx!==net.cur||!net.alive[idx])return;ch=String(ch||"").toUpperCase().slice(0,1);
 if(!/^[A-Z]$/.test(ch)||net.game.guessed.includes(ch))return;net.game.guessed.push(ch);
 if(net.game.word.includes(ch)){if(!mask().includes("_")){finish(idx,"solved the word!");return;}}
 else{net.wrong[idx]++;if(net.wrong[idx]>=MAX_WRONG){net.alive[idx]=false;if(aliveCount()<=1){finish(net.alive.findIndex(Boolean),"is the last one standing!");return;}}net.cur=nextAlive(idx);}
 net.note="";pushState();
}
function finish(w,why){
 clearTimeout(timer);net.over=true;const winner=w<0?"Nobody":net.names[w];
 net.result={t:"end",names:net.names,wrong:net.wrong,alive:net.alive,cur:net.cur,mask:net.game.word,g:net.game.guessed.join(""),cat:net.category,w:winner,word:net.game.word,why};
 broadcast(net.result);recordResult(net.result);renderGame();
}
function recordResult(r){
 if(net.recorded)return;net.recorded=true;const winner=r.w||"Nobody";
 try{const old=JSON.parse(localStorage.getItem("hangman-store")||"{}");old.mpPlayed=(old.mpPlayed||0)+1;if(winner===net.name)old.mpWon=(old.mpWon||0)+1;old.history=[{t:"local",p:r.names,w:winner,word:r.word||r.mask,cat:r.cat,d:Date.now()},...(old.history||[])].slice(0,100);localStorage.setItem("hangman-store",JSON.stringify(old));}catch{}
}
function renderGame(){
 if(!net)return;const host=net.role==="host",s=host?(net.over?net.result:stateMessage("state")):(net.over?net.result:net.state);if(!s)return;
 const mine=host?0:net.myIndex,can=!net.over&&mine===s.cur&&s.alive?.[mine];
 const shown=net.over?(s.word||s.mask):(s.mask||"");
 const tiles=[...shown].map(ch=>ch===" "?'<span class="tile space"></span>':'<span class="tile '+(ch!=="_"?'shown':'')+'">'+(ch==="_"?"":esc(ch))+'</span>').join("");
 const rows=["QWERTYUIOP","ASDFGHJKL","ZXCVBNM"];
 const people=(s.names||[]).map((n,i)=>'<span>'+esc(n)+' '+(s.alive?.[i]?'♥'.repeat(Math.max(0,6-(s.wrong?.[i]||0)))+'♡'.repeat(s.wrong?.[i]||0):'✖')+'</span>').join("　");
 const keys=rows.map(row=>'<div class="key-row">'+[...row].map(ch=>{const used=(s.g||"").includes(ch),good=(s.mask||"").includes(ch);return '<button class="key '+(used?(good?'good':'bad'):'')+'" data-key="'+ch+'" '+(!can||used?'disabled':'')+'>'+ch+'</button>';}).join("")+'</div>').join("");
 const gallowsStage=Math.min(6,s.wrong?.[s.cur]||0);
 const svg='<div class="gallows-wrap"><svg class="gallows" viewBox="0 0 230 270"><path d="M35 252H190M68 252V24H166M68 52L96 24M166 24V56" stroke="#8d6e63" stroke-width="8" fill="none" stroke-linecap="round"/>'+(gallowsStage>=1?'<path d="M166 56V70" stroke="#d7ccc8" stroke-width="4"/><circle cx="166" cy="91" r="21" stroke="#f2f2f7" stroke-width="5" fill="none"/>':'')+(gallowsStage>=2?'<path d="M166 112V174" stroke="#f2f2f7" stroke-width="5"/>':'')+(gallowsStage>=3?'<path d="M166 125L132 153" stroke="#f2f2f7" stroke-width="5"/>':'')+(gallowsStage>=4?'<path d="M166 125L200 153" stroke="#f2f2f7" stroke-width="5"/>':'')+(gallowsStage>=5?'<path d="M166 174L137 222" stroke="#f2f2f7" stroke-width="5"/>':'')+(gallowsStage>=6?'<path d="M166 174L195 222" stroke="#f2f2f7" stroke-width="5"/>':'')+'</svg></div>';
 let body='<div class="category">'+esc(s.cat||"")+'</div><div class="game-info">'+(net.over?'Match complete':esc(s.names?.[s.cur]||"Player")+"'s turn")+(s.note?' · '+esc(s.note):'')+'</div><div class="lives">'+people+'</div>'+svg+'<div class="word-tiles">'+tiles+'</div><div class="keyboard">'+keys+'</div>';
 if(net.over)body+='<div class="panel"><h3>🏆 '+esc(s.w||"Nobody")+' wins</h3><p>'+esc(s.why||'')+'<br>The word was '+esc(s.word||s.mask)+'</p></div>'+button(host?"Back to lobby":"Request rematch","back-lobby","primary");
 else body+=button("Leave game","leave");
 show("Wi-Fi / Hotspot game",body);
}
function backToLobby(){clearTimeout(timer);net.started=false;net.over=false;net.recorded=false;net.game=null;net.wrong=[];net.alive=[];net.result=null;broadcast({t:"lobby",names:net.names});lobby();}
function leave(){
 clearTimeout(timer);clearTimeout(handshakeTimer);if(net){if(net.role==="host"){net.peers.forEach(closePeer);if(net.pending)closePeer(net.pending);}else{send(net.channel,{t:"back_to_lobby"});closePeer(net.peer);}}
 net=null;start();
}
async function copy(id){const el=document.getElementById(id);if(!el)return;try{await navigator.clipboard.writeText(el.value);toast("Copied");}catch{el.select();toast("Select and copy the code.");}}
root.addEventListener("click",e=>{
 const key=e.target.closest("[data-key]");if(key){if(net?.role==="host")guess(0,key.dataset.key);else if(net?.myIndex===net?.state?.cur)send(net.channel,{t:"guess",c:key.dataset.key});return;}
 const b=e.target.closest("[data-action]");if(!b)return;const a=b.dataset.action;
 if(a==="host")hostSetup();else if(a==="join")joinSetup();else if(a==="start-host")startHost();else if(a==="make-answer")makeAnswer();else if(a==="create-invite")makeInvite();else if(a==="accept-answer")acceptAnswer();else if(a==="copy-invite")copy("invite-display");else if(a==="copy-answer")copy("answer-display");else if(a==="category")startMatch(b.textContent);else if(a==="back-lobby"){if(net.role==="host")backToLobby();else send(net.channel,{t:"back_to_lobby"});}else if(a==="leave")leave();
});
start();
