function encode(value){return btoa(unescape(encodeURIComponent(JSON.stringify(value))));}
function decode(value){return JSON.parse(decodeURIComponent(escape(atob(value.trim()))));}
function gathered(pc,timeout=12000){if(pc.iceGatheringState==="complete")return Promise.resolve();return new Promise(resolve=>{const done=()=>{if(pc.iceGatheringState==="complete"){pc.removeEventListener("icegatheringstatechange",done);clearTimeout(timer);resolve();}};const timer=setTimeout(()=>{pc.removeEventListener("icegatheringstatechange",done);resolve();},timeout);pc.addEventListener("icegatheringstatechange",done);});}
function attach(channel,onMessage,onClose){channel.onmessage=e=>{try{onMessage(JSON.parse(e.data));}catch{}};channel.onclose=()=>onClose?.();channel.onerror=()=>onClose?.();}
export async function createHostPeer(onMessage,onClose){
 const pc=new RTCPeerConnection({iceServers:[]});const channel=pc.createDataChannel("hangman",{ordered:true});attach(channel,onMessage,onClose);
 const offer=await pc.createOffer();await pc.setLocalDescription(offer);await gathered(pc);
 return {pc,channel,code:encode(pc.localDescription)};
}
export async function acceptHostAnswer(peer,code){await peer.pc.setRemoteDescription(decode(code));}
export async function createGuestPeer(offerCode,onMessage,onClose,onOpen){
 const pc=new RTCPeerConnection({iceServers:[]});let channel;
 pc.ondatachannel=e=>{channel=e.channel;attach(channel,onMessage,onClose);channel.onopen=()=>onOpen?.(channel);};
 await pc.setRemoteDescription(decode(offerCode));const answer=await pc.createAnswer();await pc.setLocalDescription(answer);await gathered(pc);
 return {pc,code:encode(pc.localDescription),get channel(){return channel;}};
}
export function send(channel,message){if(channel&&channel.readyState==="open")channel.send(JSON.stringify(message));}
export function closePeer(peer){try{peer?.channel?.close();}catch{}try{peer?.pc?.close();}catch{}}
