import {Game,Store,DIFFICULTIES,LIVES,FREE_HINTS,MULTIPLIERS,describeDifficulty,MAX_WRONG,HINT_COST,REVIVE_COST,MISSION_NAMES,MISSION_GOALS,MISSION_REWARDS,ACHIEVEMENT_NAMES,multiplayerWinner} from "./core.js";
import {CATEGORY_NAMES,WORD_GROUPS} from "./words.js";

const $=s=>document.querySelector(s), screen=$("#screen"), store=new Store();
let game=null, mode="solo", busy=false, mp=null, toastTimer=null, introPlayed=false, deferredInstallPrompt=null;
const esc=s=>String(s??"").replace(/[&<>"']/g,c=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]));
function toast(s){const t=$("#toast");t.textContent=s;t.classList.add("show");clearTimeout(toastTimer);toastTimer=setTimeout(()=>t.classList.remove("show"),2400);}
function btn(label,action,cls=""){return `<button class="btn ${cls}" data-action="${action}">${label}</button>`;}
function page(title,body){screen.innerHTML=`<div class="page-title"><button class="back" data-action="menu">‹</button>${title}</div>${body}`;}
function levelInfo(){return `Lv ${store.level}　🪙 ${store.coins}　🔥 ${store.get("streak")}`;}
function progress(){return `<div class="progress"><i style="width:${Math.max(0,Math.min(100,(store.xp-store.levelFloor)/store.levelSize*100))}%"></i></div>`;}
function gallows(stage=0,won=false,lost=false){
 const parts=[`<path d="M35 252H190M68 252V24H166M68 52L96 24M166 24V56" stroke="#8d6e63" stroke-width="8" stroke-linecap="round" fill="none"/>`];
 if(stage>=1)parts.push(`<path d="M166 56V70" stroke="#d7ccc8" stroke-width="4"/><circle cx="166" cy="91" r="21" stroke="${lost?"#ff5a5f":"#f2f2f7"}" stroke-width="5" fill="none"/>`);
 if(stage>=2)parts.push(`<path d="M166 112V174" stroke="${lost?"#ff5a5f":"#f2f2f7"}" stroke-width="5" stroke-linecap="round"/>`);
 if(stage>=3)parts.push(`<path d="M166 125L132 153" stroke="${lost?"#ff5a5f":"#f2f2f7"}" stroke-width="5" stroke-linecap="round"/>`);
 if(stage>=4)parts.push(`<path d="M166 125L200 153" stroke="${lost?"#ff5a5f":"#f2f2f7"}" stroke-width="5" stroke-linecap="round"/>`);
 if(stage>=5)parts.push(`<path d="M166 174L137 222" stroke="${lost?"#ff5a5f":"#f2f2f7"}" stroke-width="5" stroke-linecap="round"/>`);
 if(stage>=6)parts.push(`<path d="M166 174L195 222" stroke="${lost?"#ff5a5f":"#f2f2f7"}" stroke-width="5" stroke-linecap="round"/>`);
 if(stage>=1){if(lost)parts.push('<path d="M157 84l7 7m0-7-7 7m14-7 7 7m0-7-7 7m-13 16q9-10 18 0" stroke="#ff5a5f" stroke-width="2.5" fill="none"/>');else parts.push('<circle cx="159" cy="88" r="2.5" fill="#f2f2f7"/><circle cx="173" cy="88" r="2.5" fill="#f2f2f7"/><path d="M158 101q8 8 16 0" stroke="#f2f2f7" stroke-width="2.5" fill="none"/>');}
 if(won)parts.push('<path d="M156 98q10 14 20 0" stroke="#3ddc97" stroke-width="3" fill="none"/>');
 return `<svg class="gallows" viewBox="0 0 230 270" role="img" aria-label="Hangman stage ${stage} of 6">${parts.join("")}</svg>`;
}
function renderMenu(){
 mode="solo";mp=null;busy=false;const saved=store.session;const savedGame=Game.restore(saved);
 screen.innerHTML=`<section class="hero">${gallows(introPlayed?6:0)}<h1>HANGMAN</h1><div class="profile-line">${levelInfo()}</div>${progress()}</section>
 <section class="menu-actions">${savedGame?btn(`▶ Continue　(${savedGame.solved} solved · ${savedGame.score} pts)`,"continue","primary"):""}${btn("New Game","new",savedGame?"":"primary")}${btn("👥　Multiplayer","multiplayer")}${btn("📊　Stats & History","stats")}${btn("🎯　Missions & Achievements","achievements")}${btn("📖　How to Play","guide")}${btn("⚙　Settings","settings")}</section>`;
 introPlayed=true;
}
function renderGame(){
 if(!game)return;
 mode="solo";
 const lives=Array.from({length:game.maxWrong},(_,i)=>i<game.maxWrong-game.wrong?"♥":"♡").join(" ");
 const info=`Score ${game.score}　·　Words ${game.solved}　·　${DIFFICULTIES[game.diff]}`;
 const tiles=[...game.word].map(ch=>ch===" "?'<span class="tile space"></span>':`<span class="tile ${(game.guessed.includes(ch)||game.lost)?"shown":""}">${(game.guessed.includes(ch)||game.lost)?esc(ch):""}</span>`).join("");
 const rows=["QWERTYUIOP","ASDFGHJKL","ZXCVBNM"];
 screen.innerHTML=`<div class="game-top"><button class="back" data-action="leave">‹</button><div class="category">${esc(game.category)}</div><div class="coins">🪙 ${store.coins}</div></div>
 <div class="game-info">${info}</div><div class="lives">${lives}</div><div class="gallows-wrap">${gallows(game.stage,game.won,game.lost)}</div>
 <div class="word-tiles">${tiles}</div><button class="btn hint" data-action="hint" ${game.won||game.lost?"disabled":""}>💡 Hint　(${game.freeLeft>0?game.freeLeft+" free":HINT_COST+" 🪙"})</button>
 <div class="keyboard">${rows.map(row=>`<div class="key-row">${[...row].map(ch=>{const used=game.guessed.includes(ch),good=used&&game.word.includes(ch);return `<button class="key ${used?(good?"good":"bad"):""}" data-key="${ch}" ${used||busy||game.won||game.lost?"disabled":""}>${ch}</button>`;}).join("")}</div>`).join("")}</div>`;
}
function saveGame(){store.saveSession(game);}
function onGuess(ch){
 if(!game||busy||game.won||game.lost)return;
 const r=game.guess(ch);if(!r)return;
 if(store.get("sound"))beep(r===1?660:220);if(r===2&&store.get("vib"))navigator.vibrate?.(45);
 saveGame();renderGame();
 if(game.won)finishWin();else if(game.lost)finishLose();
}
function beep(freq){try{const C=window.AudioContext||window.webkitAudioContext;if(!C)return;const c=new C(),o=c.createOscillator(),g=c.createGain();o.frequency.value=freq;o.connect(g);g.connect(c.destination);g.gain.value=.04;o.start();o.stop(c.currentTime+.12);o.onended=()=>c.close();}catch{}}
function finishWin(){
 busy=true;const pts=game.roundScore,coins=game.roundCoins,flawless=game.flawless;game.score+=pts;game.solved++;
 store.addCoins(coins);store.inc("xp",Math.floor(pts/2));store.inc("solved",1);store.inc("totalScore",pts);store.inc("m_solved",1);
 if(flawless){store.inc("flawlessTotal",1);store.inc("m_flawless",1);}
 store.best("bestRun",game.solved);store.best("m_run",game.solved);store.best("bestScore",game.score);saveGame();
 const rewards=store.checkRewards();renderGame();toast(`+${pts} pts　+${coins} 🪙`);
 if(rewards.length)setTimeout(()=>dialog("Rewards",rewards.join("\n")),500);
 setTimeout(()=>{if(!game||mode!=="solo")return;game.next();busy=false;saveGame();renderGame();},1700);
}
function finishLose(){
 busy=true;renderGame();
 const canRevive=store.coins>=REVIVE_COST;
 dialog("Game over",`The word was ${game.word}\nScore: ${game.score} · Words solved: ${game.solved}`,[
 ...(canRevive?[{label:`Revive · ${REVIVE_COST} 🪙`,run:()=>{store.addCoins(-REVIVE_COST);game.revive();busy=false;saveGame();renderGame();}}]:[]),
 {label:"New Game",run:()=>{endRun();game=new Game(store.get("diff"));busy=false;saveGame();renderGame();}},
 {label:"Menu",run:()=>{endRun();renderMenu();}}
 ]);
}
function endRun(){if(!game)return;store.inc("runs",1);store.addHistory({t:"solo",score:game.score,solved:game.solved,word:game.word,d:Date.now()});store.clearSession();}
function dialog(title,message,actions=[{label:"OK",run:()=>{}}]){
 const wrap=document.createElement("div");wrap.className="modal-backdrop";wrap.innerHTML=`<section class="modal"><h2>${esc(title)}</h2><p>${esc(message).replace(/\n/g,"<br>")}</p><div class="menu-actions">${actions.map((a,i)=>`<button class="btn ${i===0?"primary":""}" data-modal="${i}">${esc(a.label)}</button>`).join("")}</div></section>`;
 wrap.addEventListener("click",e=>{const b=e.target.closest("[data-modal]");if(!b)return;const a=actions[Number(b.dataset.modal)];wrap.remove();a.run();});document.body.append(wrap);
}
function newGame(){if(store.session)dialog("Start a new game?","Your unfinished game will be discarded.",[{label:"Discard",run:()=>{store.clearSession();game=new Game(store.get("diff"));saveGame();renderGame();}},{label:"Cancel",run:()=>{}}]);else{game=new Game(store.get("diff"));saveGame();renderGame();}}
function onHint(){
 if(!game||busy||game.won||game.lost)return;
 if(game.freeLeft<=0&&store.coins<HINT_COST){toast("Not enough coins. Solve words to earn more.");return;}
 if(game.freeLeft<=0){dialog("Buy a hint?",`Costs ${HINT_COST} coins. You have ${store.coins}.`,[{label:"Buy",run:useHint},{label:"Cancel",run:()=>{}}]);return;}useHint();
}
function useHint(){if(game.freeLeft<=0)store.addCoins(-HINT_COST);const c=game.hint();if(!c)return;beep(520);saveGame();renderGame();if(game.won)finishWin();}
function leaveGame(){dialog("Leave this game?","Your progress will be saved so you can continue later.",[{label:"Leave",run:()=>renderMenu()},{label:"Stay",run:()=>{}}]);}
function renderStats(){
 const rows=[["Level",store.level],["Coins",store.coins],["Words solved",store.get("solved")],["Runs played",store.get("runs")],["Best run score",store.get("bestScore")],["Best run (words)",store.get("bestRun")],["Flawless words",store.get("flawlessTotal")],["Total score",store.get("totalScore")],["Streak / best",store.get("streak")+" / "+store.get("bestStreak")],["Multiplayer matches (won)",store.get("mpPlayed")+" ("+store.get("mpWon")+")"]];
 page("Stats & History",rows.map(([a,b])=>`<div class="row"><span>${a}</span><strong>${b}</strong></div>`).join("")+`<h3 class="section-head">History</h3>`+(store.get("history").length?store.get("history").map(h=>`<div class="row"><span>${h.t==="solo"?`Solo run · ${h.solved} words<br><small>${new Date(h.d).toLocaleString()}</small>`:`${esc((h.p||[]).join(" vs "))}<br>🏆 ${esc(h.w)} · ${esc(h.word)}`} </span><strong>${h.t==="solo"?h.score+" pts":""}</strong></div>`).join(""):'<p class="muted">No games yet.</p>')+`<p class="list-note">Saved on this device only. Cloud backup needs an account.</p>`);
}
function renderAchievements(){
 const missions=MISSION_NAMES.map((n,i)=>{const done=!!(store.get("m_done")&(1<<i));return `<div class="row"><span>${done?"✅ ":""}${n}<br><small>+${MISSION_REWARDS[i]} 🪙</small></span><strong>${Math.min(store.mval(i),MISSION_GOALS[i])}/${MISSION_GOALS[i]}</strong></div>`;}).join("");
 const ach=ACHIEVEMENT_NAMES.map((n,i)=>`<div class="row"><span>${store.has(i)?"🏆":"🔒"} ${n}</span><strong>+25 🪙</strong></div>`).join("");
 page("Missions & Achievements",`<h3 class="section-head">Daily missions</h3>${missions}<h3 class="section-head">Achievements</h3>${ach}`);
}
function renderSettings(){
 page("Settings",`<div class="panel"><label class="switch">Sound effects <input id="sound" type="checkbox" ${store.get("sound")?"checked":""}></label><label class="switch">Vibration <input id="vib" type="checkbox" ${store.get("vib")?"checked":""}></label></div>
 <h3 class="section-head">Difficulty</h3><div class="chips">${DIFFICULTIES.map((d,i)=>`<button class="chip ${store.get("diff")===i?"active":""}" data-diff="${i}">${d}</button>`).join("")}</div><p class="subtle" id="diff-desc">${describeDifficulty(store.get("diff"))}</p><p class="subtle">Applies to new games. Multiplayer is always Medium.</p>
 <h3 class="section-head">Player name</h3><input id="player-name" class="field" maxlength="16" value="${esc(store.get("name"))}"><button class="btn" data-action="save-name">Save name</button>
 <h3 class="section-head">Progress</h3><button class="btn danger" data-action="reset">Reset all progress</button>`);
}
function renderGuide(){
 const diffs=DIFFICULTIES.map((_,i)=>`<p class="subtle">${describeDifficulty(i).replace(/\n/g,"<br>")}</p>`).join("");
 page("How to Play",`<h3 class="section-head">The goal</h3><p>Find the hidden word before the figure is fully hanged. The category (for example Cities) is shown at the top. Words with spaces show a gap between tiles.</p>
 <h3 class="section-head">What the key colours mean</h3><div class="row"><b class="key good">A</b><span>GREEN: the letter is in the word.</span></div><div class="row"><b class="key bad">Z</b><span>RED: the letter is not in the word. You lose a heart and the gallows draws another body part.</span></div><p>A pressed key keeps its colour and cannot be pressed again.</p>
 <h3 class="section-head">The screen</h3><p>Hearts show lives left. The gallows adds a body part for every wrong letter. Tiles show the word as letters are found. The top bar shows category and coins.</p>
 <h3 class="section-head">Winning and losing</h3><p>Win: earn points, coins and XP, then the next word starts automatically. Lose: the word is revealed. Revive costs ${REVIVE_COST} coins and gives 3 lives back.</p>
 <h3 class="section-head">Hints</h3><p>A hint reveals one random letter and never costs a life. Free hints depend on difficulty. After that each hint costs ${HINT_COST} coins. Each hint lowers that word's score by 5 points.</p>
 <h3 class="section-head">Difficulty</h3><p>Change it in Settings. It applies from your next New Game.</p>${diffs}
 <h3 class="section-head">Scoring and rewards</h3><p>Points: 10 per letter, plus 5 per life left, minus 5 per hint, multiplied by difficulty. Coins are earned on every win; flawless words give a bonus. XP is half your points.</p>
 <h3 class="section-head">Continue and New Game</h3><p>The game saves after every move, so Continue restores your current round. New Game asks before discarding an unfinished game.</p>
 <h3 class="section-head">Daily streak</h3><p>Open the game each day to keep your streak. Missing a day resets it. Daily coins grow with your streak, with bonus coins at 7, 14, 30, 60 and 100 days.</p>
 <h3 class="section-head">Missions and achievements</h3><p>Daily missions: solve 5 words, win one word with no mistakes or hints, and solve 3 words in a row. Achievements unlock automatically and pay 25 coins each.</p>
 <h3 class="section-head">Stats and history</h3><p>Your totals and last 100 games are saved on this device only.</p>
 <h3 class="section-head">Multiplayer (2 to 4 players)</h3><p>Everyone gets the same word. The host picks only the category. Each player has 6 lives. Hints are off. A correct letter keeps your turn; a wrong letter passes it. Win by solving the word or being the last player standing.</p>
 <h3 class="section-head">Ways to play together</h3><p>Pass and play: one device, passed around. Wi-Fi/hotspot network play requires a compatible browser connection. Bluetooth discovery is not exposed by iOS browsers.</p>
 <h3 class="section-head">Settings</h3><p>Sound, vibration, difficulty, player name and Reset progress.</p><h3 class="section-head">Good to know</h3><p>Solo play, saved progress and word selection work offline. Device-only progress is not synced to Android.</p>`);
}
function renderMultiplayer(){
 page("Multiplayer",`<p class="subtle">Play with 2–4 players. Everyone gets the same word, the host chooses the category, and each player has 6 lives.</p><div class="panel"><strong>Offline fallback</strong><p class="subtle">If local Wi-Fi/hotspot connection fails, or Bluetooth is unavailable in the browser, use Pass and Play on one device. It needs no connection.</p></div>${btn("Pass and Play · One device","passplay","primary")}${btn("Wi-Fi / Hotspot · Network play","network")}${btn("Bluetooth · Android APK only","bluetooth")}`);
}
function renderPassSetup(){
 page("Pass and Play",`<p class="subtle">One phone, passed around. Everyone gets the same word. Each player has 6 lives: solve the word to win, or be the last one standing. The host picks only the category.</p>
 <h3 class="section-head">Players</h3><div id="player-fields">${[0,1,2,3].map((i)=>`<input class="field player-field" maxlength="16" placeholder="Player ${i+1}${i>1?" (optional)":""}" value="${i===0?esc(store.get("name")):""}">`).join("")}</div><h3 class="section-head">Host: choose a category</h3><div class="menu-actions">${CATEGORY_NAMES.map(c=>btn(esc(c),"mpcat")).join("")}</div>`);
}
function startPassPlay(cat){
 const names=[...document.querySelectorAll(".player-field")].map(x=>x.value.trim()).filter(Boolean);
 if(names.length<2){toast("Enter at least 2 players");return;}
 mp={names,wrong:names.map(()=>0),alive:names.map(()=>true),cur:0,cat,game:new Game(1),finished:false};mp.game.next(cat);mp.game.wrong=0;renderMp();
}
function renderMp(){
 const g=mp.game,cur=mp.cur;
 const tiles=[...g.word].map(ch=>ch===" "?'<span class="tile space"></span>':`<span class="tile ${g.guessed.includes(ch)?"shown":""}">${g.guessed.includes(ch)?esc(ch):""}</span>`).join("");
 const rows=["QWERTYUIOP","ASDFGHJKL","ZXCVBNM"];
 page("Pass and Play",`<div class="game-top"><div class="category">${esc(mp.cat)}</div></div><div class="game-info">🎯 ${esc(mp.names[cur])}'s turn</div><div class="lives">${mp.names.map((n,i)=>`${esc(n)} ${mp.alive[i]?"♥".repeat(6-mp.wrong[i])+"♡".repeat(mp.wrong[i]):"✖"}`).join("　")}</div><div class="gallows-wrap">${gallows(Math.ceil(mp.wrong[cur]),false,false)}</div><div class="word-tiles">${tiles}</div><div class="keyboard">${rows.map(row=>`<div class="key-row">${[...row].map(ch=>`<button class="key ${g.guessed.includes(ch)?(g.word.includes(ch)?"good":"bad"):""}" data-mpkey="${ch}" ${g.guessed.includes(ch)||mp.finished?"disabled":""}>${ch}</button>`).join("")}</div>`).join("")}</div><p class="subtle">Correct letter keeps the turn. A wrong letter passes it.</p>`);
}
function mpGuess(ch){
 if(!mp||mp.finished)return;const g=mp.game;g.wrong=mp.wrong[mp.cur];const r=g.guess(ch);if(!r)return;mp.wrong[mp.cur]=g.wrong;
 if(g.won){mpEnd(mp.cur,"solved the word!");return;}if(r===1){renderMp();return;}
 if(mp.wrong[mp.cur]>=MAX_WRONG){mp.alive[mp.cur]=false;const winner=multiplayerWinner(mp.alive);if(winner!==null){mpEnd(winner,winner>=0?"is the last one standing!":"ran out of lives. Nobody survived.");return;}}
 let next=mp.cur;do{next=(next+1)%mp.names.length;}while(!mp.alive[next]);mp.cur=next;g.guessed=g.guessed;g.wrong=mp.wrong[next];renderMp();toast(mp.names[next]+"'s turn");
}
function mpEnd(w,why){
 mp.finished=true;const winner=w>=0?mp.names[w]:"Nobody";store.inc("mpPlayed",1);if(w===0)store.inc("mpWon",1);
 store.addHistory({t:"local",p:mp.names,w:winner,word:mp.game.word,cat:mp.cat,d:Date.now()});
 dialog(winner==="Nobody"?"Match over":`🏆 ${winner} wins`,`${winner==="Nobody"?"No player survived.":`${winner} ${why}`}\nThe word was ${mp.game.word}`,[{label:"Rematch",run:()=>startPassPlay(mp.cat)},{label:"Menu",run:()=>{mp=null;renderMenu();}}]);
}
function renderNetwork(){page("Wi-Fi / Hotspot",`<p class="subtle">Local multiplayer over the same Wi-Fi network or a player hotspot. Pair devices with a direct connection code; game data stays on the local network.</p>${btn("Open local network multiplayer","open-network","primary")}${btn("Back to multiplayer","multiplayer")}`);}
async function installHelp(){
 if(deferredInstallPrompt){deferredInstallPrompt.prompt();await deferredInstallPrompt.userChoice;deferredInstallPrompt=null;return;}
 const ua=navigator.userAgent||"";
 const ios=/iPad|iPhone|iPod/.test(ua)||(navigator.platform==="MacIntel"&&navigator.maxTouchPoints>1);
 const installed=window.matchMedia?.("(display-mode: standalone)").matches||navigator.standalone===true;
 if(installed){dialog("Hangman is installed","You are already using the installed Hangman app.",[{label:"OK",run:()=>{}}]);return;}
 dialog(ios?"Add Hangman to your iPhone":"Install Hangman",ios?"You are almost there:\n\n1. Open this page in Safari (not an in-app browser).\n2. Tap the Share button (square with an upward arrow).\n3. Scroll down and tap “Add to Home Screen”.\n4. Tap “Add”.\n\nApple requires this final confirmation; websites cannot trigger it automatically.":"Tap Install to add Hangman to your Home Screen. If the install prompt is not available, open this page in Chrome, tap ⋮, then choose “Install app” or “Add to Home screen”.",[{label:"Got it",run:()=>{}}]);
}
function resetAll(){dialog("Reset everything?","Coins, stats, history, settings and saved game will be erased.",[{label:"Reset",run:()=>{store.reset();game=null;renderMenu();toast("Progress reset");}},{label:"Cancel",run:()=>{}}]);}
screen.addEventListener("click",e=>{
 const key=e.target.closest("[data-key]");if(key){onGuess(key.dataset.key);return;}
 const mk=e.target.closest("[data-mpkey]");if(mk){mpGuess(mk.dataset.mpkey);return;}
 const b=e.target.closest("[data-action]");if(b){const a=b.dataset.action;switch(a){
 case"menu":renderMenu();break;case"new":newGame();break;case"continue":game=Game.restore(store.session);if(game){if(game.won){game.next();saveGame();}busy=false;renderGame();if(game.lost)finishLose();}break;
 case"leave":leaveGame();break;case"hint":onHint();break;case"multiplayer":renderMultiplayer();break;case"passplay":renderPassSetup();break;case"mpcat":startPassPlay(b.textContent);break;
 case"network":renderNetwork();break;case"open-network":location.href="./network.html";break;case"bluetooth":dialog("Bluetooth unavailable in the PWA","The Android APK uses Bluetooth Classic (RFCOMM), which browser PWAs cannot access. This does not change Bluetooth in the Android APK. Use Pass and Play on this device instead.",[{label:"Use Pass and Play",run:renderPassSetup},{label:"OK",run:()=>{}}]);break;
 case"stats":renderStats();break;case"achievements":renderAchievements();break;case"guide":renderGuide();break;case"settings":renderSettings();break;case"save-name":{const n=$("#player-name").value.trim();if(n){store.set("name",n.slice(0,16));toast("Saved");}break;}
 case"reset":resetAll();break;
 }return;}
 const d=e.target.closest("[data-diff]");if(d){store.set("diff",Number(d.dataset.diff));renderSettings();return;}
});
screen.addEventListener("change",e=>{if(e.target.id==="sound"||e.target.id==="vib")store.set(e.target.id,e.target.checked);});
$("#install-help").addEventListener("click",installHelp);
window.addEventListener("beforeinstallprompt",e=>{e.preventDefault();deferredInstallPrompt=e;});
window.addEventListener("appinstalled",()=>{deferredInstallPrompt=null;toast("Hangman installed");});
const daily=store.dailyCheck();if(daily)setTimeout(()=>dialog("Daily reward",`🔥 ${daily.streak}-day streak!\n+${daily.coins} coins`),300);
const launchParams=new URLSearchParams(location.search);
if(launchParams.get("fallback")==="passplay"){history.replaceState(null,"",location.pathname);renderPassSetup();toast("Network play unavailable. Pass and Play works offline.");}
else renderMenu();
if("serviceWorker" in navigator)window.addEventListener("load",()=>navigator.serviceWorker.register("./sw.js").catch(()=>{}));
