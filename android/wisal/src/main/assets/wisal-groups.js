(function(){
'use strict';
const ctx=()=>window.wisalSocialContext&&window.wisalSocialContext();
let unsubGroups=null,unsubGroupMessages=null,activeGroupId=null;
function esc(v){return String(v||'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]))}
function say(t){if(window.toast)window.toast(t);else alert(t)}
function db(){const c=ctx();return c&&c.db}
function me(){const c=ctx();return c&&c.user}
window.prepareGroupCreate=async function(){
 const u=me(),d=db(),box=document.getElementById('groupInviteList');if(!u||!d||!box){if(box)box.innerHTML='<div class="empty">سجّل الدخول أولاً.</div>';return}
 box.innerHTML='<div class="empty">جارٍ تحميل أصدقائك...</div>';
 try{
  const snap=await d.collection('wisalFriends').doc(u.uid).collection('items').get();
  if(snap.empty){box.innerHTML='<div class="empty">أضف أصدقاء أولاً، أو أنشئ مجموعة خاصة بك.</div>';return}
  box.innerHTML=snap.docs.map(doc=>{const p=doc.data();return '<label class="setting-toggle"><span>'+esc(p.displayName||'صديق')+' <small class="muted">@'+esc(p.username||'')+'</small></span><input type="checkbox" class="group-member-choice" value="'+esc(p.friendUid||doc.id)+'"></label>'}).join('');
 }catch(e){box.innerHTML='<div class="empty">تعذر تحميل الأصدقاء: '+esc(e.message)+'</div>'}
};
window.createWisalGroup=async function(){
 const u=me(),d=db(),name=(document.getElementById('newGroupName')?.value||'').trim();
 if(!u||!d)return say('سجّل الدخول أولاً.');
 if(name.length<2)return say('اكتب اسم المجموعة (حرفين على الأقل).');
 const selected=Array.from(document.querySelectorAll('.group-member-choice:checked')).map(x=>x.value);
 const memberUids=Array.from(new Set([u.uid,...selected]));
 try{
  const ref=await d.collection('wisalGroups').add({name,createdBy:u.uid,memberUids,createdAt:firebase.firestore.FieldValue.serverTimestamp(),updatedAt:firebase.firestore.FieldValue.serverTimestamp(),lastMessage:'تم إنشاء المجموعة'});
  document.getElementById('newGroupName').value='';
  if(window.closeSheet)closeSheet('groupCreateSheet');
  say('تم إنشاء المجموعة');
  if(window.renderGroups)renderGroups();
  window.openWisalGroup(ref.id,name);
 }catch(e){say('تعذر إنشاء المجموعة: '+e.message+' — تأكد من نشر قواعد Firestore المحدثة.')}
};
window.renderGroups=function(){
 const u=me(),d=db(),box=document.getElementById('groupsList');if(!u||!d||!box)return;
 if(unsubGroups)unsubGroups();
 unsubGroups=d.collection('wisalGroups').where('memberUids','array-contains',u.uid).onSnapshot(snap=>{
  if(snap.empty){box.innerHTML='<div class="empty">لا توجد مجموعات بعد. أنشئ مجموعة وابدأ جمع أصدقائك.</div>';return}
  box.innerHTML=snap.docs.map(doc=>{const g=doc.data();return '<button class="card row group-row" data-group-id="'+esc(doc.id)+'" data-group-name="'+esc(g.name||'مجموعة')+'"><span class="group-avatar"><svg><use href="#i-groups"/></svg></span><span class="usertext"><b>'+esc(g.name||'مجموعة')+'</b><span class="muted">'+(g.memberUids||[]).length+' أعضاء · '+esc(g.lastMessage||'ابدأ المحادثة')+'</span></span><span class="muted">‹</span></button>'}).join('');
  box.querySelectorAll('[data-group-id]').forEach(el=>el.addEventListener('click',()=>window.openWisalGroup(el.dataset.groupId,el.dataset.groupName)));
 },e=>{box.innerHTML='<div class="empty">تعذر تحميل المجموعات: '+esc(e.message)+'</div>'});
};
window.openWisalGroup=function(id,name){
 const u=me(),d=db();if(!u||!d)return;
 activeGroupId=id;
 document.getElementById('groupRoomName').textContent=name||'مجموعة';
 const area=document.getElementById('groupMessages');area.innerHTML='';
 if(unsubGroupMessages)unsubGroupMessages();
 unsubGroupMessages=d.collection('wisalGroups').doc(id).collection('messages').orderBy('createdAt','asc').onSnapshot(snap=>{
  area.innerHTML='';
  snap.docs.forEach(doc=>{const m=doc.data(),el=document.createElement('div');el.className='bubble'+(m.senderUid===u.uid?' mine':'');el.textContent=(m.senderName?m.senderName+': ':'')+(m.text||'');area.appendChild(el)});
  area.scrollTop=area.scrollHeight;
 },e=>say('تعذر تحميل رسائل المجموعة: '+e.message));
 if(window.showPage)showPage('groupRoom');
};
window.sendGroupMessage=async function(){
 const u=me(),d=db(),input=document.getElementById('groupMessage'),text=(input.value||'').trim();
 if(!text)return;if(!u||!d||!activeGroupId)return say('افتح مجموعة أولاً.');
 input.value='';
 try{
  const ref=d.collection('wisalGroups').doc(activeGroupId),batch=d.batch(),msg=ref.collection('messages').doc();
  batch.set(msg,{senderUid:u.uid,senderName:u.displayName||u.email||'مستخدم',text,type:'text',createdAt:firebase.firestore.FieldValue.serverTimestamp()});
  batch.update(ref,{lastMessage:text,updatedAt:firebase.firestore.FieldValue.serverTimestamp()});
  await batch.commit();
 }catch(e){input.value=text;say('تعذر إرسال الرسالة: '+e.message)}
};
})();
