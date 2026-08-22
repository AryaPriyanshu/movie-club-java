"use client";

import { ChangeEvent, FormEvent, useEffect, useMemo, useState } from "react";
import NotificationBell from "../../components/NotificationBell";
import { useRouter } from "next/navigation";
import Image from "next/image";

type User = { id:number; username:string; email:string; bio?:string|null; avatarUrl?:string|null; emailVerified?:boolean };

export default function ProfilePage(){
  const router=useRouter();
  const [token,setToken]=useState(""); const [user,setUser]=useState<User|null>(null);
  const [username,setUsername]=useState(""); const [email,setEmail]=useState(""); const [bio,setBio]=useState(""); const [avatarUrl,setAvatarUrl]=useState("");
  const [avatarFile,setAvatarFile]=useState<File|null>(null); const [preview,setPreview]=useState("");
  const [saving,setSaving]=useState(false); const [message,setMessage]=useState("");
  const [deleteOpen,setDeleteOpen]=useState(false); const [deletePassword,setDeletePassword]=useState(""); const [deleteConfirmation,setDeleteConfirmation]=useState(""); const [deleteBusy,setDeleteBusy]=useState(false);

  useEffect(()=>{ localStorage.removeItem("movieclub-token"); fetch("/backend/api/v1/me",{cache:"no-store"}).then(async r=>{if(!r.ok)throw new Error(); return r.json()}).then((u:User)=>{setToken("cookie-session");setUser(u);setUsername(u.username);setEmail(u.email);setBio(u.bio||"");setAvatarUrl(u.avatarUrl||"")}).catch(()=>router.replace("/"));},[router]);
  useEffect(()=>()=>{if(preview)URL.revokeObjectURL(preview)},[preview]);

  const imageSrc=useMemo(()=>preview||avatarUrl,[preview,avatarUrl]);
  function chooseAvatar(e:ChangeEvent<HTMLInputElement>){const file=e.target.files?.[0]||null;if(!file)return;if(file.size>5*1024*1024){setMessage("Profile picture must be 5 MB or smaller.");return;}setAvatarFile(file);if(preview)URL.revokeObjectURL(preview);setPreview(URL.createObjectURL(file));setMessage("");}

  async function save(e:FormEvent){
    e.preventDefault(); if(!token)return; setSaving(true);setMessage("");
    try{
      let nextAvatar=avatarUrl;
      if(avatarFile){const form=new FormData();form.append("file",avatarFile);const upload=await fetch("/backend/api/v1/me/avatar",{method:"POST",body:form});const uj=await upload.json().catch(()=>null);if(!upload.ok)throw new Error(uj?.message||uj?.detail||`Could not upload profile picture (${upload.status})`);nextAvatar=uj.avatarUrl||"";}
      const r=await fetch("/backend/api/v1/me",{method:"PUT",headers:{"Content-Type":"application/json"},body:JSON.stringify({username,email,bio,avatarUrl:nextAvatar})});
      const j=await r.json().catch(()=>null); if(!r.ok)throw new Error(j?.message||j?.detail||`Could not update profile (${r.status})`);
      setUser(j);setMessage(j.emailVerified===false?"Profile updated. Verify your new email before your next login. Returning home…":"Profile updated. Returning home…");setTimeout(()=>{router.push("/")},900);
    }catch(e){setMessage(e instanceof Error?e.message:"Could not update profile")}finally{setSaving(false)}
  }

  async function removeAvatar(){if(!token)return;setSaving(true);setMessage("");try{const r=await fetch("/backend/api/v1/me/avatar",{method:"DELETE"});const j=await r.json().catch(()=>null);if(!r.ok)throw new Error(j?.message||j?.detail||"Could not remove profile picture");setAvatarUrl("");setAvatarFile(null);if(preview)URL.revokeObjectURL(preview);setPreview("");setUser(j);}catch(e){setMessage(e instanceof Error?e.message:"Could not remove profile picture")}finally{setSaving(false)}}


  async function deleteAccount(){
    if(!token)return;
    if(deleteConfirmation!=="DELETE"||!deletePassword){setMessage("Enter your password and type DELETE to confirm.");return;}
    setDeleteBusy(true);setMessage("");
    try{
      const r=await fetch("/backend/api/v1/me",{method:"DELETE",headers:{"Content-Type":"application/json"},body:JSON.stringify({password:deletePassword,confirmation:deleteConfirmation})});
      const j=await r.json().catch(()=>null);
      if(!r.ok)throw new Error(j?.message||j?.detail||`Could not delete account (${r.status})`);
      window.dispatchEvent(new Event("movieclub-auth-changed"));router.replace("/");
    }catch(e){setMessage(e instanceof Error?e.message:"Could not delete account");}
    finally{setDeleteBusy(false);}
  }

  if(!user)return <main className="profilePage"><div className="shell clubDetailLoading">Loading profile…</div></main>;
  return <main className="profilePage">
    <nav className="nav shell"><button className="brand" onClick={()=>router.push("/")}><span className="brandMark">M</span><span>Movie Club</span></button><div className="navLinks"><button onClick={()=>router.push("/")}>Discover</button><button onClick={()=>router.push("/clubs")}>Clubs</button></div><div className="navUserTools"><NotificationBell /></div></nav>
    <section className="shell profileHero"><div className="profileEditorAvatar">{imageSrc?<Image src={imageSrc} alt={`${username}'s profile`} width={112} height={112} unoptimized/>:username.charAt(0).toUpperCase()}</div><div><div className="eyebrow">YOUR MOVIE IDENTITY</div><h1>Edit profile</h1><p>Keep your Movie Club identity up to date.</p></div></section>
    <section className="shell profileEditorCard"><form className="authForm" onSubmit={save}>
      <label>Username<input value={username} onChange={e=>setUsername(e.target.value)} minLength={3} maxLength={50} required/></label>
      <label>Email<input type="email" value={email} onChange={e=>setEmail(e.target.value)} required/></label>
      <label>Bio<textarea className="clubTextarea" value={bio} onChange={e=>setBio(e.target.value)} maxLength={500} placeholder="Tell other movie lovers a little about your taste…"/></label>
      <div className="avatarUploadField"><div><strong>Profile picture</strong><span>JPG, PNG, WebP or GIF · up to 5 MB</span></div><div className="avatarUploadActions"><label className="clubSecondary avatarPicker">Choose image<input type="file" accept="image/jpeg,image/png,image/webp,image/gif" onChange={chooseAvatar}/></label>{imageSrc&&<button type="button" className="dangerButton" onClick={removeAvatar} disabled={saving}>Remove</button>}</div></div>
      {message&&<div className={message.startsWith("Profile updated")?"profileSuccess":"clubsError"}>{message}</div>}
      <div className="profileEditorActions"><button type="button" className="clubSecondary" onClick={()=>router.back()}>Cancel</button><button className="authSubmit" disabled={saving}>{saving?"Saving…":"Save profile"}</button></div>
    </form></section>
    <section className="shell dangerZone">
      <div><div className="eyebrow">DANGER ZONE</div><h2>Delete account</h2><p>Permanently delete your profile and personal data. Clubs you own will also be removed. This cannot be undone.</p></div>
      {!deleteOpen?<button type="button" className="dangerButton" onClick={()=>setDeleteOpen(true)}>Delete account</button>:(
        <div className="deleteAccountPanel">
          <label>Password<input type="password" value={deletePassword} onChange={e=>setDeletePassword(e.target.value)} placeholder="Your password" autoComplete="current-password"/></label>
          <label>Type DELETE to confirm<input value={deleteConfirmation} onChange={e=>setDeleteConfirmation(e.target.value)} placeholder="DELETE"/></label>
          <div className="deleteAccountActions"><button type="button" className="clubSecondary" onClick={()=>{setDeleteOpen(false);setDeletePassword("");setDeleteConfirmation("")}} disabled={deleteBusy}>Cancel</button><button type="button" className="dangerButton" onClick={deleteAccount} disabled={deleteBusy||deleteConfirmation!=="DELETE"||!deletePassword}>{deleteBusy?"Deleting…":"Permanently delete account"}</button></div>
        </div>
      )}
    </section>
  </main>
}
