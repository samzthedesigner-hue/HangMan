import { WORD_GROUPS, CATEGORY_NAMES } from "./words.js";

export const MAX_WRONG = 6, HINT_COST = 20, REVIVE_COST = 40;
export function multiplayerWinner(alive){const remaining=alive.map((v,i)=>v?i:-1).filter(i=>i>=0);return remaining.length===1?remaining[0]:remaining.length===0?-1:null;}
export const DIFFICULTIES = ["Easy", "Medium", "Hard", "Expert"];
export const KIND = ["everyday words", "a mix of words", "tougher words", "rare and long words"];
export const LIVES = [6, 6, 5, 4], FREE_HINTS = [3, 2, 1, 0], MULTIPLIERS = [1, 1.5, 2, 3];
export const MIX = [[50,50,0,0],[10,45,40,5],[0,15,55,30],[0,0,30,70]];
const recent = [];
const rand = n => Math.floor(Math.random()*n);
export function describeDifficulty(d) {
  const mult = MULTIPLIERS[d];
  return `${DIFFICULTIES[d]}: ${KIND[d]}\n${LIVES[d]} lives · ${FREE_HINTS[d]} free hints · rewards x${mult}`;
}
export function pickWord(category=null, diff=1) {
  const cat = category || CATEGORY_NAMES[rand(CATEGORY_NAMES.length)];
  const options = WORD_GROUPS.filter(g=>g.category===cat);
  const group = options[rand(options.length)];
  const mix=MIX[Math.max(0,Math.min(3,diff))], roll=rand(100);
  let want=1, acc=0;
  for(let t=0;t<4;t++){acc+=mix[t];if(roll<acc){want=t;break;}}
  let candidates=[];
  for(let d=0;d<=3 && !candidates.length;d++){
    for(const s of [-1,1]){
      const tier=want+s*d;
      if(tier>=0 && tier<=3) candidates=group.tiers[tier].filter(w=>!recent.includes(w));
      if(candidates.length || d===0) break;
    }
  }
  if(!candidates.length)candidates=group.tiers.flat();
  const word=candidates[rand(candidates.length)];
  recent.push(word); if(recent.length>40)recent.shift();
  return {category:cat,subcategory:group.subcategory,word:word.toUpperCase()};
}
export class Game {
  constructor(diff=1){this.category="";this.subcategory="";this.word="";this.guessed=[];this.wrong=0;this.hintsUsed=0;this.score=0;this.solved=0;this.diff=1;this.maxWrong=6;this.freeLeft=2;this.setDifficulty(diff);this.next();}
  static restore(data){if(!data||data.v!==1)return null;const g=Object.create(Game.prototype);Object.assign(g,data);return g;}
  setDifficulty(d){this.diff=Math.max(0,Math.min(3,Number(d)||0));this.maxWrong=LIVES[this.diff];this.freeLeft=FREE_HINTS[this.diff];}
  next(forcedCategory=null){const prev=this.word;let p=pickWord(forcedCategory,this.diff);for(let i=0;i<5&&p.word===prev;i++)p=pickWord(forcedCategory,this.diff);this.category=p.category;this.subcategory=p.subcategory;this.word=p.word;this.guessed=[];this.wrong=0;this.hintsUsed=0;}
  get letters(){return [...this.word].filter(c=>/\p{L}/u.test(c)).length;}
  get flawless(){return this.wrong===0&&this.hintsUsed===0;}
  get won(){return [...this.word].every(c=>!/[\p{L}]/u.test(c)||this.guessed.includes(c));}
  get lost(){return this.wrong>=this.maxWrong;}
  get stage(){return this.maxWrong===6?this.wrong:Math.ceil(this.wrong*6/this.maxWrong);}
  get roundScore(){return Math.round(Math.max(10,this.letters*10+(this.maxWrong-this.wrong)*5-this.hintsUsed*5)*MULTIPLIERS[this.diff]);}
  get roundCoins(){return Math.round((5+Math.floor(this.letters/3)+(this.flawless?5:0))*MULTIPLIERS[this.diff]);}
  guess(ch){ch=ch.toUpperCase();if(this.guessed.includes(ch))return 0;this.guessed.push(ch);if(this.word.includes(ch))return 1;this.wrong++;return 2;}
  hint(){const candidates=[...new Set([...this.word].filter(c=>/[\p{L}]/u.test(c)&&!this.guessed.includes(c)))];if(!candidates.length)return "";const c=candidates[rand(candidates.length)];this.guessed.push(c);this.hintsUsed++;if(this.freeLeft>0)this.freeLeft--;return c;}
  revive(){this.wrong=Math.max(0,this.maxWrong-3);}
  toJSON(){return {v:1,category:this.category,subcategory:this.subcategory,word:this.word,guessed:this.guessed,wrong:this.wrong,hintsUsed:this.hintsUsed,score:this.score,solved:this.solved,diff:this.diff,maxWrong:this.maxWrong,freeLeft:this.freeLeft};}
}
const DEFAULTS={coins:50,xp:0,solved:0,runs:0,bestScore:0,bestRun:0,flawlessTotal:0,totalScore:0,streak:0,bestStreak:0,mpPlayed:0,mpWon:0,sound:true,vib:true,diff:1,name:"Player",history:[],ach:"",m_solved:0,m_flawless:0,m_run:0,m_done:0,lastDay:-1};
export class Store {
  constructor(storage=globalThis.localStorage){this.storage=storage;this.data={...DEFAULTS};try{Object.assign(this.data,JSON.parse(storage?.getItem("hangman-store")||"{}"));}catch{}}
  save(){this.storage?.setItem("hangman-store",JSON.stringify(this.data));}
  get(k){return this.data[k]??DEFAULTS[k];}
  set(k,v){this.data[k]=v;this.save();}
  inc(k,n){this.set(k,(this.get(k)||0)+n);}
  best(k,v){if(v>this.get(k))this.set(k,v);}
  get coins(){return this.get("coins");}
  addCoins(n){this.set("coins",Math.max(0,this.coins+n));}
  get xp(){return this.get("xp");}
  get level(){let l=1;while(this.xp>=50*l*(l+1))l++;return l;}
  get levelFloor(){return 50*(this.level-1)*this.level;}
  get levelSize(){return 100*this.level;}
  get session(){try{return JSON.parse(this.storage?.getItem("hangman-session")||"null");}catch{return null;}}
  saveSession(g){this.storage?.setItem("hangman-session",JSON.stringify(g.toJSON()));}
  clearSession(){this.storage?.removeItem("hangman-session");}
  addHistory(item){this.data.history=[item,...this.data.history].slice(0,100);this.save();}
  dailyCheck(now=new Date()){
    const today=Math.floor(Date.UTC(now.getFullYear(),now.getMonth(),now.getDate())/86400000),last=this.get("lastDay");
    if(last>=today)return null;
    const streak=last===today-1?this.get("streak")+1:1;
    this.set("streak",streak);this.best("bestStreak",streak);this.set("lastDay",today);
    for(const k of ["m_solved","m_flawless","m_run","m_done"])this.set(k,0);
    let coins=10+2*Math.min(streak,10);const ms=[7,14,30,60,100],mc=[50,100,250,500,1000];for(let i=0;i<ms.length;i++)if(streak===ms[i])coins+=mc[i];
    this.addCoins(coins);return {streak,coins};
  }
  mval(i){return this.get(["m_solved","m_flawless","m_run"][i]);}
  has(i){return this.get("ach").includes(["first","ten","fifty","flaw","run5","str7","lvl5","rich"][i]+",");}
  checkRewards(){
    const missions=["Solve 5 words","Win a word with no mistakes or hints","Solve 3 words in a row"],mg=[5,1,3],mr=[20,15,25];
    const achievements=["First Word","10 Words","50 Words","Flawless Word","5 in a Row","7-Day Streak","Level 5","Saver (500 coins)"];
    const keys=["first","ten","fifty","flaw","run5","str7","lvl5","rich"];
    const tests=[()=>this.get("solved")>=1,()=>this.get("solved")>=10,()=>this.get("solved")>=50,()=>this.get("flawlessTotal")>=1,()=>this.get("bestRun")>=5,()=>this.get("bestStreak")>=7,()=>this.level>=5,()=>this.coins>=500];
    const out=[];let done=this.get("m_done");
    for(let i=0;i<3;i++)if(!(done&(1<<i))&&this.mval(i)>=mg[i]){done|=1<<i;this.addCoins(mr[i]);out.push(`Mission done: ${missions[i]} +${mr[i]} coins`);}
    this.set("m_done",done);let have=this.get("ach");
    for(let i=0;i<keys.length;i++)if(!have.includes(keys[i]+",")&&tests[i]()){have+=keys[i]+",";this.addCoins(25);out.push(`Achievement: ${achievements[i]} +25 coins`);}
    this.set("ach",have);return out;
  }
  reset(){this.data={...DEFAULTS};this.save();this.clearSession();}
}
export const MISSION_NAMES=["Solve 5 words","Win a word with no mistakes or hints","Solve 3 words in a row"];
export const MISSION_GOALS=[5,1,3],MISSION_REWARDS=[20,15,25];
export const ACHIEVEMENT_NAMES=["First Word","10 Words","50 Words","Flawless Word","5 in a Row","7-Day Streak","Level 5","Saver (500 coins)"];
