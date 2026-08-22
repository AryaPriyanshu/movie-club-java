"use client";

import { FormEvent, MouseEvent as ReactMouseEvent, useCallback, useEffect, useMemo, useRef, useState } from "react";
import { useParams, useRouter } from "next/navigation";
import NotificationBell from "../../../../components/NotificationBell";

type User={id:number;username:string;email:string;avatarUrl?:string|null};
type Club={id:number;name:string;slug:string;description:string;memberCount:number;createdBy:number;visibility:"PUBLIC"|"INVITE_ONLY";watchRoomAccess:"MEMBERS"|"INVITE_ONLY"};
type WatchNight={id:number;clubId:number;nominationId:number;title:string;scheduledFor:string;status:"SCHEDULED"|"LIVE";};
type Member={sessionId:string;userId:number;username:string;role:"HOST"|"MODERATOR"|"MEMBER";mic?:boolean;camera?:boolean;sharing?:boolean};
type ChatMessage={id?:number;type?:string;userId?:number;username?:string;body:string;createdAt?:string};
type BannedMember={userId:number;username:string;createdAt:string};
type SignalMessage={type:string;from?:string;sdp?:RTCSessionDescriptionInit;candidate?:RTCIceCandidateInit;message?:string;members?:Member[];self?:string;body?:string;id?:number;userId?:number;username?:string;createdAt?:string};
type MemberMenuState={member:Member;top:number;left:number}|null;

function VideoTile({stream,label,muted=false,screen=false}:{stream:MediaStream;label:string;muted?:boolean;screen?:boolean}){
  const ref=useRef<HTMLVideoElement|null>(null);
  useEffect(()=>{if(ref.current){ref.current.srcObject=stream;ref.current.play().catch(()=>undefined)}},[stream]);
  return <div className={screen?"videoTile screenTile":"videoTile"}><video ref={ref} autoPlay playsInline muted={muted}/><span>{label}</span></div>;
}

export default function WatchRoomPage(){
  const {slug}=useParams<{slug:string}>();
  const router=useRouter();
  const [club,setClub]=useState<Club|null>(null); const [user,setUser]=useState<User|null>(null); const [watchNight,setWatchNight]=useState<WatchNight|null>(null);
  const [members,setMembers]=useState<Member[]>([]); const [selfId,setSelfId]=useState(""); const [messages,setMessages]=useState<ChatMessage[]>([]); const [draft,setDraft]=useState("");
  const [status,setStatus]=useState("Connecting…"); const [error,setError]=useState(""); const [notice,setNotice]=useState("");
  const [localCamera,setLocalCamera]=useState<MediaStream|null>(null); const [screenStream,setScreenStream]=useState<MediaStream|null>(null); const [remoteStreams,setRemoteStreams]=useState<Record<string,MediaStream>>({});
  const [micOn,setMicOn]=useState(false); const [cameraOn,setCameraOn]=useState(false); const [sharing,setSharing]=useState(false); const [fullscreen,setFullscreen]=useState(false); const [controlsVisible,setControlsVisible]=useState(true);
  const [memberMenu,setMemberMenu]=useState<MemberMenuState>(null); const [banned,setBanned]=useState<BannedMember[]>([]);

  const stageRef=useRef<HTMLDivElement|null>(null); const wsRef=useRef<WebSocket|null>(null); const peersRef=useRef<Map<string,RTCPeerConnection>>(new Map()); const controlsTimerRef=useRef<number|null>(null);
  const iceServersRef=useRef<RTCIceServer[]>([{urls:["stun:stun.l.google.com:19302","stun:stun1.l.google.com:19302"]}]);
  const micSendersRef=useRef<Map<string,RTCRtpSender>>(new Map()); const videoSendersRef=useRef<Map<string,RTCRtpSender>>(new Map()); const screenAudioSendersRef=useRef<Map<string,RTCRtpSender>>(new Map());
  const audioRef=useRef<MediaStreamTrack|null>(null); const cameraRef=useRef<MediaStreamTrack|null>(null); const screenRef=useRef<MediaStreamTrack|null>(null); const screenAudioRef=useRef<MediaStreamTrack|null>(null); const disposedRef=useRef(false);

  const send=useCallback((payload:unknown)=>{const ws=wsRef.current;if(ws?.readyState===WebSocket.OPEN)ws.send(JSON.stringify(payload))},[]);
  const sendMediaState=useCallback(()=>send({type:"media",mic:Boolean(audioRef.current&&audioRef.current.readyState==="live"),camera:Boolean(cameraRef.current&&cameraRef.current.readyState==="live"),sharing:Boolean(screenRef.current&&screenRef.current.readyState==="live")}),[send]);
  const effectiveVideo=useCallback(()=>screenRef.current||cameraRef.current,[]);

  const cleanupMedia=useCallback(()=>{
    [audioRef.current,cameraRef.current,screenRef.current,screenAudioRef.current].forEach(track=>{if(track&&track.readyState!=="ended")track.stop()});
    audioRef.current=null;cameraRef.current=null;screenRef.current=null;screenAudioRef.current=null;setMicOn(false);setCameraOn(false);setSharing(false);setLocalCamera(null);setScreenStream(null);
  },[]);
  const cleanupAll=useCallback(()=>{
    if(disposedRef.current)return;disposedRef.current=true;cleanupMedia();peersRef.current.forEach(pc=>pc.close());peersRef.current.clear();micSendersRef.current.clear();videoSendersRef.current.clear();screenAudioSendersRef.current.clear();setRemoteStreams({});
    const ws=wsRef.current;wsRef.current=null;if(ws&&ws.readyState<2)ws.close(1000,"Leaving room");
  },[cleanupMedia]);

  const syncPeerTracks=useCallback(async(target:string,pc:RTCPeerConnection)=>{
    const syncSender=async(map:Map<string,RTCRtpSender>,track:MediaStreamTrack|null)=>{
      const sender=map.get(target);
      if(sender){await sender.replaceTrack(track);return;}
      if(track)map.set(target,pc.addTrack(track,new MediaStream([track])));
    };
    await syncSender(micSendersRef.current,audioRef.current);
    await syncSender(videoSendersRef.current,effectiveVideo());
    await syncSender(screenAudioSendersRef.current,screenAudioRef.current);
  },[effectiveVideo]);

  const peer=useCallback((target:string)=>{
    let pc=peersRef.current.get(target);if(pc)return pc;
    pc=new RTCPeerConnection({iceServers:iceServersRef.current});
    if(audioRef.current)micSendersRef.current.set(target,pc.addTrack(audioRef.current,new MediaStream([audioRef.current]))); const video=effectiveVideo();if(video)videoSendersRef.current.set(target,pc.addTrack(video,new MediaStream([video])));if(screenAudioRef.current)screenAudioSendersRef.current.set(target,pc.addTrack(screenAudioRef.current,new MediaStream([screenAudioRef.current])));
    pc.onicecandidate=e=>{if(e.candidate)send({type:"ice",target,candidate:e.candidate.toJSON()})};
    pc.ontrack=e=>{setRemoteStreams(current=>{const stream=current[target]||new MediaStream();if(!stream.getTracks().some(t=>t.id===e.track.id))stream.addTrack(e.track);e.track.onended=()=>setRemoteStreams(now=>{const next={...now};const existing=next[target];if(existing){existing.removeTrack(e.track);if(existing.getTracks().length===0)delete next[target]}return next});return {...current,[target]:stream}})};
    pc.onconnectionstatechange=()=>{if(["failed","closed","disconnected"].includes(pc!.connectionState)){setRemoteStreams(current=>{const next={...current};delete next[target];return next});micSendersRef.current.delete(target);videoSendersRef.current.delete(target);screenAudioSendersRef.current.delete(target)}};
    peersRef.current.set(target,pc);return pc;
  },[effectiveVideo,send]);

  const makeOffer=useCallback(async(target:string)=>{const pc=peer(target);try{await syncPeerTracks(target,pc);const offer=await pc.createOffer();await pc.setLocalDescription(offer);send({type:"offer",target,sdp:offer})}catch{/* stale negotiation; next media/membership update retries */}},[peer,send,syncPeerTracks]);
  const renegotiate=useCallback(async()=>{for(const id of peersRef.current.keys())await makeOffer(id)},[makeOffer]);
  const handleSignal=useCallback(async(msg:SignalMessage)=>{const from=msg.from;if(!from)return;const pc=peer(from);try{if(msg.type==="offer"&&msg.sdp){await pc.setRemoteDescription(msg.sdp);await syncPeerTracks(from,pc);const answer=await pc.createAnswer();await pc.setLocalDescription(answer);send({type:"answer",target:from,sdp:answer})}if(msg.type==="answer"&&msg.sdp)await pc.setRemoteDescription(msg.sdp);if(msg.type==="ice"&&msg.candidate)await pc.addIceCandidate(msg.candidate)}catch{/* malformed/stale signal */}},[peer,send,syncPeerTracks]);

  useEffect(()=>{
    disposedRef.current=false;let closed=false;localStorage.removeItem("movieclub-token");
    const release=()=>cleanupAll();window.addEventListener("pagehide",release);window.addEventListener("beforeunload",release);
    (async()=>{try{
      const [clubRes,meRes]=await Promise.all([
        fetch(`/backend/api/v1/clubs/slug/${encodeURIComponent(slug)}`,{cache:"no-store"}),
        fetch("/backend/api/v1/me",{cache:"no-store"})
      ]);
      if(meRes.status===401){router.replace("/");return;}
      if(!clubRes.ok||!meRes.ok)throw new Error("Could not enter this Watch Room");
      const c:Club=await clubRes.json();const me:User=await meRes.json();if(closed)return;setClub(c);setUser(me);
      const iceResponse=await fetch("/backend/api/v1/watch-room/ice-config",{cache:"no-store"});
      if(iceResponse.ok){const iceConfig=await iceResponse.json();if(Array.isArray(iceConfig?.iceServers)&&iceConfig.iceServers.length>0)iceServersRef.current=iceConfig.iceServers;}
      const eventRes=await fetch(`/backend/api/v1/clubs/${c.id}/watch-night/event`,{cache:"no-store"});
      if(eventRes.status===204)throw new Error("There is no active Watch Night room right now.");
      const eventJson=await eventRes.json().catch(()=>null);
      if(!eventRes.ok)throw new Error(eventJson?.message||eventJson?.detail||"Could not load the active Watch Night room.");
      const roomEvent:WatchNight=eventJson;setWatchNight(roomEvent);
      const history=await fetch(`/backend/api/v1/clubs/${c.id}/watch-room/${roomEvent.id}/messages`,{cache:"no-store"});
      if(!history.ok){const j=await history.json().catch(()=>null);throw new Error(j?.message||j?.detail||"You do not have access to this Watch Room.")}setMessages(await history.json());
      const configured=process.env.NEXT_PUBLIC_WS_URL;const wsProtocol=location.protocol==="https:"?"wss":"ws";const isLoopback=["localhost","127.0.0.1","::1","[::1]"].includes(location.hostname);const loopbackHost=location.hostname==="::1"?"[::1]":location.hostname;const wsBase=configured||(isLoopback?`${wsProtocol}://${loopbackHost}:8080`:`${wsProtocol}://${location.host}`);
      const ws=new WebSocket(`${wsBase}/ws/watch-room?clubId=${c.id}&watchNightId=${roomEvent.id}`);wsRef.current=ws;
      ws.onopen=()=>{setStatus(roomEvent.status==="LIVE"?"Live":"Waiting");setError("");sendMediaState()};
      ws.onclose=()=>{if(!disposedRef.current){setStatus("Disconnected");setError("Realtime connection closed. Your camera, microphone, and screen share were released for privacy.");cleanupAll()}};
      ws.onerror=()=>setError("Realtime connection failed. Make sure the backend is running and WebSocket access is available.");
      ws.onmessage=async event=>{const msg:SignalMessage=JSON.parse(event.data);
        if(msg.type==="members"){const list=msg.members||[];setMembers(list);setSelfId(msg.self||"");const meInRoom=list.find(m=>m.sessionId===msg.self);if(meInRoom&&(meInRoom.role==="HOST"||meInRoom.role==="MODERATOR")){fetch(`/backend/api/v1/clubs/${c.id}/watch-room/${roomEvent.id}/bans`,{cache:"no-store"}).then(r=>r.ok?r.json():[]).then(setBanned).catch(()=>undefined)}else setBanned([]);for(const m of list){if(m.sessionId!==msg.self&&msg.self&&msg.self<m.sessionId&&!peersRef.current.has(m.sessionId))await makeOffer(m.sessionId)}return;}
        if(["offer","answer","ice"].includes(msg.type)){await handleSignal(msg);return;}
        if(msg.type==="chat"||msg.type==="system")setMessages(current=>[...current,{id:msg.id,type:msg.type,userId:msg.userId,username:msg.username,body:msg.body||"",createdAt:msg.createdAt}]);
        if(msg.type==="error")setError(msg.message||"Action blocked");
        if(msg.type==="removed"){setError(msg.message||"You were removed from this room.");cleanupAll();window.setTimeout(()=>router.replace(`/clubs/${slug}`),900)}
        if(msg.type==="room-ended"){setNotice(msg.message||"This Watch Night has ended.");cleanupAll();window.setTimeout(()=>router.replace(`/clubs/${slug}`),900)}
      };
    }catch(e){setError(e instanceof Error?e.message:"Could not enter Watch Room")}})();
    return()=>{closed=true;window.removeEventListener("pagehide",release);window.removeEventListener("beforeunload",release);if(controlsTimerRef.current!==null)window.clearTimeout(controlsTimerRef.current);cleanupAll()};
  },[cleanupAll,handleSignal,makeOffer,router,sendMediaState,slug]);

  useEffect(()=>{const changed=()=>{const active=document.fullscreenElement===stageRef.current;setFullscreen(active);setControlsVisible(true);if(controlsTimerRef.current!==null)window.clearTimeout(controlsTimerRef.current);if(active)controlsTimerRef.current=window.setTimeout(()=>setControlsVisible(false),2800)};document.addEventListener("fullscreenchange",changed);return()=>document.removeEventListener("fullscreenchange",changed)},[]);
  useEffect(()=>{if(!notice)return;const id=window.setTimeout(()=>setNotice(""),4500);return()=>window.clearTimeout(id)},[notice]);
  useEffect(()=>{if(!error)return;const id=window.setTimeout(()=>setError(""),6500);return()=>window.clearTimeout(id)},[error]);
  useEffect(()=>{if(!memberMenu)return;const close=(event:Event)=>{const target=event.target as HTMLElement|null;if(target?.closest(".roomMemberMenuPortal")||target?.closest(".actionMenuTrigger"))return;setMemberMenu(null)};const reposition=()=>setMemberMenu(null);document.addEventListener("pointerdown",close);window.addEventListener("resize",reposition);window.addEventListener("scroll",reposition,true);return()=>{document.removeEventListener("pointerdown",close);window.removeEventListener("resize",reposition);window.removeEventListener("scroll",reposition,true)}},[memberMenu]);
  const revealFullscreenControls=useCallback(()=>{setControlsVisible(true);if(controlsTimerRef.current!==null)window.clearTimeout(controlsTimerRef.current);if(document.fullscreenElement===stageRef.current)controlsTimerRef.current=window.setTimeout(()=>setControlsVisible(false),2800)},[]);
  async function toggleFullscreen(){try{if(document.fullscreenElement)await document.exitFullscreen();else if(stageRef.current)await stageRef.current.requestFullscreen()}catch{setError("Fullscreen mode could not be opened in this browser.")}}

  async function startMic(){try{setError("");const s=await navigator.mediaDevices.getUserMedia({audio:true});const track=s.getAudioTracks()[0];audioRef.current=track;track.onended=()=>{audioRef.current=null;setMicOn(false);sendMediaState()};setMicOn(true);await renegotiate();sendMediaState()}catch{setError("Microphone permission was not granted.")}}
  async function stopMic(){const track=audioRef.current;audioRef.current=null;if(track)track.stop();setMicOn(false);await renegotiate();sendMediaState()}
  async function toggleMic(){if(micOn)await stopMic();else await startMic()}

  async function startCamera(){try{setError("");const s=await navigator.mediaDevices.getUserMedia({video:true});const track=s.getVideoTracks()[0];cameraRef.current=track;track.onended=()=>{cameraRef.current=null;setCameraOn(false);setLocalCamera(null);sendMediaState()};setLocalCamera(new MediaStream([track]));setCameraOn(true);if(!sharing)await renegotiate();sendMediaState()}catch{setError("Camera permission was not granted.")}}
  async function stopCamera(){const track=cameraRef.current;cameraRef.current=null;if(track)track.stop();setCameraOn(false);setLocalCamera(null);if(!sharing)await renegotiate();sendMediaState()}
  async function toggleCamera(){if(cameraOn)await stopCamera();else await startCamera()}

  const stopScreen=useCallback(async()=>{const track=screenRef.current;const screenAudio=screenAudioRef.current;screenRef.current=null;screenAudioRef.current=null;if(track&&track.readyState!=="ended")track.stop();if(screenAudio&&screenAudio.readyState!=="ended")screenAudio.stop();setSharing(false);setScreenStream(null);await renegotiate();sendMediaState();setNotice("Screen sharing stopped.")},[renegotiate,sendMediaState]);
  async function toggleScreen(){if(sharing){await stopScreen();return;}try{setError("");const screen=await navigator.mediaDevices.getDisplayMedia({video:true,audio:true});const track=screen.getVideoTracks()[0];if(!track)throw new Error("No display video track");const screenAudio=screen.getAudioTracks()[0]||null;screenRef.current=track;screenAudioRef.current=screenAudio;setScreenStream(screen);setSharing(true);setNotice(screenAudio?"You are sharing your screen with tab/system audio.":"You are sharing your screen. This browser/source did not provide share audio.");track.onended=()=>{void stopScreen()};if(screenAudio)screenAudio.onended=()=>{if(screenAudioRef.current===screenAudio){screenAudioRef.current=null;void renegotiate()}};await renegotiate();sendMediaState()}catch{setError("Screen sharing was cancelled or blocked by the browser.")}}

  function sendDraft(){const body=draft.trim();if(!body)return;send({type:"chat",body});setDraft("")}
  function submit(e:FormEvent){e.preventDefault();sendDraft()}
  function openMemberMenu(event:ReactMouseEvent<HTMLButtonElement>,member:Member){const rect=event.currentTarget.getBoundingClientRect();const width=210;const estimatedHeight=160;const top=rect.bottom+8+estimatedHeight>window.innerHeight?Math.max(8,rect.top-estimatedHeight-8):rect.bottom+8;const left=Math.max(8,Math.min(window.innerWidth-width-8,rect.right-width));setMemberMenu({member,top,left})}
  function moderate(type:"kick"|"ban"|"promote"|"demote",member:Member){const label=type==="kick"?"remove":type==="ban"?"ban":type==="promote"?"make moderator":"remove moderator role from";if(!confirm(`${label.charAt(0).toUpperCase()+label.slice(1)} ${member.username}?`))return;send({type,userId:member.userId});setMemberMenu(null)}
  async function unbanMember(member:BannedMember){if(!club||!watchNight||!confirm(`Allow ${member.username} to join this Watch Room again?`))return;const r=await fetch(`/backend/api/v1/clubs/${club.id}/watch-room/${watchNight.id}/bans/${member.userId}`,{method:"DELETE"});if(r.ok)setBanned(current=>current.filter(x=>x.userId!==member.userId));else setError("Could not remove this room ban.")}
  function leaveRoom(){cleanupAll();router.push(`/clubs/${slug}`)}

  const self=members.find(m=>m.sessionId===selfId);const canModerate=self?.role==="HOST"||self?.role==="MODERATOR";const isHost=self?.role==="HOST";
  const remoteEntries=Object.entries(remoteStreams);const remoteSharer=remoteEntries.find(([id])=>members.find(m=>m.sessionId===id)?.sharing);const primary=screenStream?{id:"local",stream:screenStream,label:`${user?.username||"You"} · sharing screen`,muted:true}:remoteSharer?{id:remoteSharer[0],stream:remoteSharer[1],label:`${members.find(m=>m.sessionId===remoteSharer[0])?.username||"Club member"} · sharing screen`,muted:false}:null;
  const visibleRemote=primary?.id&&primary.id!=="local"?remoteEntries.filter(([id])=>id!==primary.id):remoteEntries;const cameraTiles=localCamera?[{id:"local-camera",stream:localCamera,label:`${user?.username||"You"} · you`,muted:true}]:[];
  const orderedMembers=useMemo(()=>[...members].sort((a,b)=>({HOST:0,MODERATOR:1,MEMBER:2}[a.role]-{HOST:0,MODERATOR:1,MEMBER:2}[b.role])||a.username.localeCompare(b.username)),[members]);

  return <main className="watchRoomPage">
    <nav className="shell watchRoomNav"><button className="brand" onClick={()=>router.push("/")}><span className="brandMark">M</span><span>Movie Club</span></button><div className="watchRoomNavMeta"><span className={status==="Live"?"liveDot live":"liveDot"}/><span>{status}</span><strong>{club?.name||"Watch Room"}</strong></div><NotificationBell/><button className="clubSecondary" onClick={leaveRoom}>Leave room</button></nav>
    <section className="shell watchRoomHero"><div><div className="eyebrow">LIVE WATCH NIGHT ROOM</div><h1>{club?.name||"Watch Room"}</h1><p>Chat, talk, use camera, and share your screen with club members while you watch together.</p><div className="watchRoomPrivacyLine"><span>{watchNight?.title||"Watch Night"}</span><span className={`privacyBadge ${club?.watchRoomAccess==="INVITE_ONLY"?"private":"public"}`}>{club?.watchRoomAccess==="INVITE_ONLY"?"🔒 Invite-only room":"◎ Members room"}</span></div></div><div className="watchRoomMemberCount">◉ {members.length} live</div></section>
    {(error||notice)&&<div className={error?"shell watchRoomAlert error":"shell watchRoomAlert"}><span>{error||notice}</span><button onClick={()=>{setError("");setNotice("")}}>×</button></div>}
    <section className="shell watchRoomGrid">
      <div className="watchStage" ref={stageRef} onMouseMove={revealFullscreenControls} onClick={fullscreen?revealFullscreenControls:undefined}>
        <div className={primary?"videoGrid sharingLayout":"videoGrid"} onDoubleClick={toggleFullscreen} title="Double-click to toggle fullscreen">
          {primary?<VideoTile stream={primary.stream} label={primary.label} muted={primary.muted} screen/>:cameraTiles.length===0&&visibleRemote.length===0?<div className="videoPlaceholder"><span>{user?.username?.charAt(0).toUpperCase()||"Y"}</span><strong>Camera is off</strong><small>Turn on your camera or share your screen when you&apos;re ready.</small></div>:null}
          {!primary&&cameraTiles.map(t=><VideoTile key={t.id} stream={t.stream} label={t.label} muted={t.muted}/>)}
          {!primary&&visibleRemote.map(([id,stream])=><VideoTile key={id} stream={stream} label={members.find(m=>m.sessionId===id)?.username||"Club member"}/>)}
          {primary&&localCamera&&<div className="cameraPip"><VideoTile stream={localCamera} label={`${user?.username||"You"} · camera`} muted/></div>}
        </div>
        <div className={fullscreen&&!controlsVisible?"roomControls fullscreenHidden":"roomControls"}><button className={micOn?"roomControl active":"roomControl"} onClick={toggleMic}>{micOn?"🎙 Mic on":"🎙 Mic off"}</button><button className={cameraOn?"roomControl active":"roomControl"} onClick={toggleCamera}>{cameraOn?"📹 Camera on":"📹 Camera off"}</button><button className={sharing?"roomControl sharing":"roomControl"} onClick={toggleScreen}>{sharing?"▣ Stop sharing":"▣ Share screen"}</button><button className={fullscreen?"roomControl active":"roomControl"} onClick={toggleFullscreen}>{fullscreen?"⤢ Exit fullscreen":"⛶ Fullscreen"}</button></div>
        <div className="watchRoomNotice"><strong>Your privacy controls are real device controls.</strong><span>Turning Mic or Camera off stops and releases that browser media track. When your browser offers it, shared tab/system audio is sent with the screen. DRM-protected video may appear blank.</span></div>
      </div>
      <aside className="roomSidePanel">
        <section className="roomMembersPanel"><div className="roomPanelHeader"><div><strong>People</strong><span>{members.length} in room</span></div></div><div className="roomMemberList">{orderedMembers.map(m=><div className="roomMember" key={m.sessionId}><div className="roomMemberAvatar">{m.username.charAt(0).toUpperCase()}</div><div className="roomMemberIdentity"><strong>{m.username}{m.sessionId===selfId?" (you)":""}</strong><span className={`roleBadge ${m.role.toLowerCase()}`}>{m.role==="HOST"?"Host":m.role==="MODERATOR"?"Moderator":"Member"}</span><span className="memberMediaState" title="Live media state">{m.sharing?"▣ Sharing":m.camera?"📹":""}{m.mic?" 🎙":""}</span></div>{canModerate&&m.sessionId!==selfId&&m.role!=="HOST"&&!(self?.role==="MODERATOR"&&m.role==="MODERATOR")&&<div className="actionMenu"><button className="actionMenuTrigger" aria-label={`Actions for ${m.username}`} aria-expanded={memberMenu?.member.userId===m.userId} onClick={e=>memberMenu?.member.userId===m.userId?setMemberMenu(null):openMemberMenu(e,m)}>•••</button></div>}</div>)}{canModerate&&banned.length>0&&<div className="roomBans"><div className="roomBansTitle">Banned from room</div>{banned.map(b=><div className="roomBan" key={b.userId}><span>{b.username}</span><button onClick={()=>unbanMember(b)}>Unban</button></div>)}</div>}</div></section>
        <section className="roomChat"><div className="roomChatHeader"><div><strong>Room chat</strong><span>Moderated live conversation</span></div></div><div className="roomMessages">{messages.map((m,i)=><div className={m.type==="system"?"roomSystemMessage":"roomMessage"} key={`${m.id||i}-${m.createdAt||i}`}>{m.type==="system"?m.body:<><div><strong>{m.username||"Member"}</strong><span>{m.createdAt?new Date(m.createdAt).toLocaleTimeString([],{hour:"2-digit",minute:"2-digit"}):""}</span></div><p>{m.body}</p></>}</div>)}</div><form className="roomChatComposer" onSubmit={submit}><textarea value={draft} onChange={e=>setDraft(e.target.value)} onKeyDown={e=>{if(e.key==="Enter"&&!e.shiftKey){e.preventDefault();sendDraft()}}} maxLength={4000} placeholder="Message the room…" aria-label="Room message"/><button className="primary">Send</button></form></section>
      </aside>
    </section>
    {memberMenu&&<div className="roomMemberMenuPortal" style={{top:memberMenu.top,left:memberMenu.left}} role="menu"><strong>{memberMenu.member.username}</strong><button onClick={()=>moderate("kick",memberMenu.member)}>Remove from room</button><button className="dangerText" onClick={()=>moderate("ban",memberMenu.member)}>Ban from room</button>{isHost&&memberMenu.member.role==="MEMBER"&&<button onClick={()=>moderate("promote",memberMenu.member)}>Make moderator</button>}{isHost&&memberMenu.member.role==="MODERATOR"&&<button onClick={()=>moderate("demote",memberMenu.member)}>Remove moderator</button>}</div>}
  </main>;
}
