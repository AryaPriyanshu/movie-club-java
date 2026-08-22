"use client";

import { useEffect, useRef, useState } from "react";

type NotificationItem={id:number;type:string;title:string;body:string;href?:string|null;read:boolean;createdAt:string};

export default function NotificationBell(){
  const [items,setItems]=useState<NotificationItem[]>([]); const [count,setCount]=useState(0); const [open,setOpen]=useState(false); const [ready,setReady]=useState(false);
  const root=useRef<HTMLDivElement|null>(null);
  async function load(){try{const [listRes,countRes]=await Promise.all([fetch("/backend/api/v1/notifications",{cache:"no-store"}),fetch("/backend/api/v1/notifications/unread-count",{cache:"no-store"})]);if(listRes.status===401||countRes.status===401){setReady(false);setItems([]);setCount(0);return;}setReady(listRes.ok&&countRes.ok);if(listRes.ok)setItems(await listRes.json());if(countRes.ok)setCount((await countRes.json()).count||0);}catch{/* notification failure should never break navigation */}}
  useEffect(()=>{const initial=window.setTimeout(()=>{void load()},0);const timer=window.setInterval(load,30000);const close=(e:MouseEvent)=>{if(root.current&&!root.current.contains(e.target as Node))setOpen(false)};const authChanged=()=>void load();document.addEventListener("mousedown",close);window.addEventListener("movieclub-auth-changed",authChanged);return()=>{clearTimeout(initial);clearInterval(timer);document.removeEventListener("mousedown",close);window.removeEventListener("movieclub-auth-changed",authChanged)}},[]);
  async function openItem(item:NotificationItem){if(!item.read)await fetch(`/backend/api/v1/notifications/${item.id}/read`,{method:"POST"}).catch(()=>undefined);if(item.href)window.location.assign(item.href);else{setOpen(false);void load();}}
  async function readAll(){await fetch("/backend/api/v1/notifications/read-all",{method:"POST"}).catch(()=>undefined);setItems(v=>v.map(n=>({...n,read:true})));setCount(0)}
  if(!ready)return null;
  return <div className="notificationBell" ref={root}>
    <button className="notificationTrigger" aria-label="Notifications" aria-expanded={open} onClick={()=>{setOpen(v=>!v);if(!open)void load()}}>🔔{count>0&&<span className="notificationCount">{count>99?"99+":count}</span>}</button>
    {open&&<div className="notificationPopover">
      <div className="notificationHead"><div><strong>Notifications</strong><span>{count>0?`${count} unread`:"You’re all caught up"}</span></div>{count>0&&<button onClick={readAll}>Mark all read</button>}</div>
      <div className="notificationList">{items.length===0?<div className="notificationEmpty">No notifications yet.</div>:items.map(item=><button key={item.id} className={item.read?"notificationItem":"notificationItem unread"} onClick={()=>openItem(item)}><span className="notificationIcon">{item.type.includes("WATCH")?"▶":item.type.includes("REPLY")?"💬":"✦"}</span><span className="notificationCopy"><strong>{item.title}</strong><small>{item.body}</small><time>{new Date(item.createdAt).toLocaleString([], {dateStyle:"medium",timeStyle:"short"})}</time></span></button>)}</div>
    </div>}
  </div>
}
