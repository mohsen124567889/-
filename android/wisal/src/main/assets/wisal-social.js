(function(){
'use strict';
let ctx=()=>window.wisalSocialContext&&window.wisalSocialContext(),friendsUnsub=null,requestsUnsub=null,messagesUnsub=null,activeChat=null,chatListUnsub=null,searchTimer=null;
function me(){const c=ctx();return c&&c.user}
function db(){const c=ctx();return c&&c.db}
function note(t){if(window.toast)window.toast(t);else alert(t)}
function esc(s){return String(s||'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]))}
function chatKey(a,b){return [a,b].sort().join('_')}
function ensureFriendLayout(){
 const box=document.getElementById('friendList');if(!box)return;
 box.innerHTML='<div class="section">طلبات الصداقة</div><div id="wisalIncoming"><div class="empty">لا توجد طلبات جديدة.</div></div><div class="section">نتائج البحث</div><div id="wisalSearchResults" class="muted">ابحث باسم المستخدم لإضافته.</div><div class="section">أصدقائي</div><div id="wisalFriendsList"><div class="empty">لم تضف أصدقاء بعد.</div></div>';
 const input=document.querySelector('#friends .search input');if(input){input.placeholder='ابحث باسم المستخدم أو الاسم';input.oninput=()=>{clearTimeout(searchTimer);searchTimer=setTimeout(()=>window.wisalSearchUser(input.value),350)};input.onkeydown=e=>{if(e.key==='Enter'){clearTimeout(searchTimer);window.wisalSearchUser(input.value)}}}
}
window.renderFriends=function(){
 const u=me(),d=db();if(!u||!d)return;
 ensureFriendLayout();
 if(requestsUnsub)requestsUnsub();
 requestsUnsub=d.collection('wisalFriendRequests').where('toUid','==',u.uid).onSnapshot(async snap=>{
  const pending=snap.docs.filter(x=>x.data().status==='pending'),box=document.getElementById('wisalIncoming');if(!box)return;
  if(!pending.length){box.innerHTML='<div class="empty">لا توجد طلبات جديدة.</div>';return}
  const rows=await Promise.all(pending.map(async x=>{const p=x.data(),us=await d.collection('wisalUsers').doc(p.fromUid).get(),v=us.data()||{};return '<div class="card row"><div class="avatar">'+esc((v.displayName||'و').slice(0,1))+'</div><div class="usertext"><b>'+esc(v.displayName||'مستخدم')+'</b><span class="muted">@'+esc(v.username||'')+'</span></div><button class="btn" onclick="wisalAcceptRequest(\''+x.id+'\')">قبول</button><button class="btn red" onclick="wisalRejectRequest(\''+x.id+'\')">رفض</button></div>'}));
  box.innerHTML=rows.join('');
 },e=>note('تعذر تحميل طلبات الصداقة: '+e.message));
 if(friendsUnsub)friendsUnsub();
 friendsUnsub=d.collection('wisalFriends').doc(u.uid).collection('items').onSnapshot(snap=>{
  const box=document.getElementById('wisalFriendsList');if(!box)return;
  if(snap.empty){box.innerHTML='<div class="empty">لم تضف أصدقاء بعد.</div>';return}
  box.innerHTML=snap.docs.map(x=>{const p=x.data(),av=p.avatarUrl?'<img class="wisalAvatarImg" alt="" src="'+esc(p.avatarUrl)+'">':esc((p.displayName||'ص').slice(0,1));return '<div class="card row" data-friend-uid="'+esc(p.friendUid)+'" data-friend-name="'+esc(p.displayName||'صديق')+'" data-friend-chat="'+esc(p.chatId)+'"><div class="avatar">'+av+'</div><div class="usertext"><b>'+esc(p.displayName||'صديق')+'</b><span class="muted">@'+esc(p.username||'')+'</span></div><span class="tag">مراسلة</span></div>'}).join('');
  box.querySelectorAll('[data-friend-uid]').forEach(el=>el.addEventListener('click',()=>window.openWisalChat(el.dataset.friendUid,el.dataset.friendName,(el.dataset.friendName||'ص').slice(0,1),el.dataset.friendChat)));
 },e=>note('تعذر تحميل الأصدقاء: '+e.message));
};
window.wisalSearchUser=async value=>{
 const u=me(),d=db();if(!u||!d)return;
 const username=value.trim().toLowerCase().replace(/^@/,'');if(username.length<3)return note('اكتب اسم مستخدم من 3 أحرف على الأقل.');
 const box=document.getElementById('wisalSearchResults');if(box)box.textContent='جارٍ البحث…';
 try{
  const [byUser,byName]=await Promise.all([
   d.collection('wisalUsers').orderBy('usernameLower').startAt(username).endAt(username+'\uf8ff').limit(10).get(),
   d.collection('wisalUsers').orderBy('displayNameLower').startAt(username).endAt(username+'\uf8ff').limit(10).get()
  ]);
  const found=new Map();byUser.docs.concat(byName.docs).forEach(doc=>found.set(doc.id,doc.data()));
  const profiles=Array.from(found.values()).filter(p=>p.uid!==u.uid);
  if(!profiles.length){if(box)box.innerHTML='<div class="empty">لم يتم العثور على مستخدم بهذا الاسم.</div>';return}
  const cards=await Promise.all(profiles.map(async p=>{
   const outgoing=await d.collection('wisalFriendRequests').doc(u.uid+'_'+p.uid).get();
   const incoming=await d.collection('wisalFriendRequests').doc(p.uid+'_'+u.uid).get();
   let label='إضافة';if(outgoing.exists&&outgoing.data().status==='pending')label='تم الإرسال';if(incoming.exists&&incoming.data().status==='pending')label='قبول الطلب';if(outgoing.exists&&outgoing.data().status==='accepted')label='صديق';
   const avatar=p.avatarUrl?'<img class="wisalAvatarImg" alt="" src="'+esc(p.avatarUrl)+'">':esc((p.displayName||'و').slice(0,1));
   return '<div class="card row"><div class="avatar">'+avatar+'</div><div class="usertext"><b>'+esc(p.displayName||'مستخدم')+'</b><span class="muted">@'+esc(p.username||'')+'</span></div><button class="btn" '+(label==='صديق'||label==='تم الإرسال'?'disabled':'')+' onclick="wisalAddFriend(\''+p.uid+'\')">'+label+'</button></div>';
  }));
  if(box)box.innerHTML=cards.join('');
 }catch(e){if(box)box.innerHTML='<div class="empty">تعذر البحث. '+esc(e.message)+'</div>'}
};
window.wisalAddFriend=async target=>{
 const u=me(),d=db();if(!u||!d)return;
 try{
  const incoming=d.collection('wisalFriendRequests').doc(target+'_'+u.uid),inc=await incoming.get();
  if(inc.exists&&inc.data().status==='pending'){await window.wisalAcceptRequest(incoming.id);return}
  const id=u.uid+'_'+target,ref=d.collection('wisalFriendRequests').doc(id),old=await ref.get();
  if(old.exists&&old.data().status==='pending')return note('طلب الصداقة مرسل مسبقاً.');
  if(old.exists&&old.data().status==='accepted')return note('أنتم أصدقاء بالفعل.');
  if(old.exists&&old.data().status==='rejected')await ref.update({status:'pending'});
  else await ref.set({fromUid:u.uid,toUid:target,status:'pending',createdAt:firebase.firestore.FieldValue.serverTimestamp()});
  note('تم إرسال طلب الصداقة');
 }catch(e){note('تعذر إرسال الطلب: '+e.message)}
};
window.wisalAcceptRequest=async requestId=>{
 const u=me(),d=db();if(!u||!d)return;
 try{
  const reqRef=d.collection('wisalFriendRequests').doc(requestId),req=await reqRef.get();if(!req.exists||req.data().toUid!==u.uid||req.data().status!=='pending')return note('هذا الطلب لم يعد متاحاً.');
  const sender=req.data().fromUid,otherSnap=await d.collection('wisalUsers').doc(sender).get(),selfSnap=await d.collection('wisalUsers').doc(u.uid).get(),other=otherSnap.data()||{},self=selfSnap.data()||{},id=chatKey(u.uid,sender);
  const batch=d.batch();batch.update(reqRef,{status:'accepted'});
  batch.set(d.collection('wisalFriends').doc(u.uid).collection('items').doc(sender),{uid:u.uid,friendUid:sender,chatId:id,displayName:other.displayName||'صديق',username:other.username||'',avatarUrl:other.avatarUrl||'',createdAt:firebase.firestore.FieldValue.serverTimestamp()});
  batch.set(d.collection('wisalFriends').doc(sender).collection('items').doc(u.uid),{uid:sender,friendUid:u.uid,chatId:id,displayName:self.displayName||'صديق',username:self.username||'',avatarUrl:self.avatarUrl||'',createdAt:firebase.firestore.FieldValue.serverTimestamp()});
  batch.set(d.collection('wisalChats').doc(id),{memberUids:[u.uid,sender].sort(),createdAt:firebase.firestore.FieldValue.serverTimestamp(),lastMessage:'بدأت المحادثة'});
  await batch.commit();note('تم قبول الصداقة ويمكنكما بدء المحادثة.');
 }catch(e){note('تعذر قبول الطلب: '+e.message)}
};
window.wisalRejectRequest=async id=>{try{const u=me(),d=db();await d.collection('wisalFriendRequests').doc(id).update({status:'rejected'});note('تم رفض الطلب')}catch(e){note('تعذر رفض الطلب: '+e.message)}};
window.renderChats=function(){
 const u=me(),d=db(),list=document.getElementById('chatList'),empty=document.getElementById('chatEmpty');if(!u||!d||!list)return;
 if(chatListUnsub)chatListUnsub();
 chatListUnsub=d.collection('wisalFriends').doc(u.uid).collection('items').onSnapshot(snap=>{
  if(snap.empty){list.innerHTML='<div class="empty">لا توجد محادثات بعد. ابحث عن أصدقاء وأرسل طلب صداقة.</div>';if(empty)empty.style.display='none';return}
  list.innerHTML=snap.docs.map(x=>{const p=x.data(),av=p.avatarUrl?'<img class="wisalAvatarImg" alt="" src="'+esc(p.avatarUrl)+'">':esc((p.displayName||'ص').slice(0,1));return '<div class="card row" data-friend-uid="'+esc(p.friendUid)+'" data-friend-name="'+esc(p.displayName||'صديق')+'" data-friend-chat="'+esc(p.chatId)+'"><div class="avatar">'+av+'</div><div class="usertext"><b>'+esc(p.displayName||'صديق')+'</b><span class="muted">اضغط لفتح المحادثة</span></div><button class="icon"><svg><use href="#i-chat"/></svg></button></div>'}).join('');
  list.querySelectorAll('[data-friend-uid]').forEach(el=>el.addEventListener('click',()=>window.openWisalChat(el.dataset.friendUid,el.dataset.friendName,(el.dataset.friendName||'ص').slice(0,1),el.dataset.friendChat)));
  const storyBox=document.getElementById('storyFriends');
  if(storyBox)storyBox.innerHTML=snap.docs.map(x=>{const p=x.data(),av=p.avatarUrl?'<img alt="" src="'+esc(p.avatarUrl)+'">':esc((p.displayName||'ص').slice(0,1));return '<button class="story" data-story-uid="'+esc(p.friendUid)+'"><span class="story-avatar">'+(p.avatarUrl?av:'<b>'+av+'</b>')+'</span><small>'+esc(p.displayName||'صديق')+'</small></button>'}).join('');
  if(storyBox)storyBox.querySelectorAll('[data-story-uid]').forEach(el=>el.onclick=()=>{const p=snap.docs.find(x=>x.data().friendUid===el.dataset.storyUid)?.data();if(p)window.openWisalChat(p.friendUid,p.displayName||'صديق',(p.displayName||'ص').slice(0,1),p.chatId)});
  if(empty)empty.style.display='none';
 },e=>{list.innerHTML='<div class="empty">تعذر تحميل الدردشات: '+esc(e.message)+'</div>'});
};
window.openWisalChat=function(friendUid,name,avatar,chatId){
 const u=me(),d=db();if(!u||!d)return;
 activeChat=chatId;document.getElementById('roomName').textContent=name;document.getElementById('roomAvatar').textContent=avatar||'ص';
 document.getElementById('messages').innerHTML='';
 if(messagesUnsub)messagesUnsub();
 messagesUnsub=d.collection('wisalChats').doc(chatId).collection('messages').orderBy('createdAt','asc').onSnapshot(snap=>{
  const area=document.getElementById('messages');area.innerHTML='';
  snap.docs.forEach(x=>{const m=x.data(),el=document.createElement('div');el.className='bubble'+(m.senderUid===u.uid?' mine':'');el.textContent=m.text||'';area.appendChild(el)});
  area.scrollTop=area.scrollHeight;
 },e=>note('تعذر تحميل الرسائل: '+e.message));
 if(typeof showPage==='function')showPage('room');
};
window.sendMessage=async function(){
 const u=me(),d=db(),input=document.getElementById('message'),text=input.value.trim();if(!text)return;if(!u||!d||!activeChat)return note('افتح محادثة مع أحد أصدقائك أولاً.');
 input.value='';
 try{const chatRef=d.collection('wisalChats').doc(activeChat),msgRef=chatRef.collection('messages').doc(),batch=d.batch();batch.set(msgRef,{senderUid:u.uid,text:text,type:'text',createdAt:firebase.firestore.FieldValue.serverTimestamp()});batch.update(chatRef,{lastMessage:text,lastMessageAt:firebase.firestore.FieldValue.serverTimestamp()});await batch.commit()}
 catch(e){input.value=text;note('تعذر إرسال الرسالة: '+e.message)}
};
window.openChat=function(name,avatar){note('للمراسلة الفعلية، افتح قائمة الأصدقاء واختر صديقاً تمت الموافقة على طلبه.')};

window.renderSearch=function(){
 const best=document.getElementById('bestFriends'),recent=document.getElementById('recentList'),input=document.getElementById('searchInput');
 if(best)best.innerHTML='';
 if(recent)recent.innerHTML='<div class="empty">ابحث باسم المستخدم للعثور على حساب حقيقي.</div>';
 if(input){input.placeholder='اسم المستخدم أو الاسم الظاهر';input.oninput=()=>{clearTimeout(searchTimer);searchTimer=setTimeout(()=>window.wisalSearchFromSearch(input.value),350)};input.onkeydown=e=>{if(e.key==='Enter'){clearTimeout(searchTimer);window.wisalSearchFromSearch(input.value)}}}
};
window.filterSearch=function(){};
window.wisalSearchFromSearch=async value=>{
 const u=me(),d=db(),box=document.getElementById('recentList'),username=value.trim().toLowerCase().replace(/^@/,'');
 if(!u||!d||!box)return;if(username.length<3){box.innerHTML='<div class="empty">اكتب 3 أحرف على الأقل.</div>';return}
 box.innerHTML='<div class="empty">جارٍ البحث…</div>';
 try{
 const [byUser,byName]=await Promise.all([
  d.collection('wisalUsers').orderBy('usernameLower').startAt(username).endAt(username+'\uf8ff').limit(10).get(),
  d.collection('wisalUsers').orderBy('displayNameLower').startAt(username).endAt(username+'\uf8ff').limit(10).get()
 ]);
 const found=new Map();byUser.docs.concat(byName.docs).forEach(doc=>found.set(doc.id,doc.data()));
 const profiles=Array.from(found.values()).filter(p=>p.uid!==u.uid);
 if(!profiles.length){box.innerHTML='<div class="empty">لا يوجد مستخدم بهذا الاسم.</div>';return}
 box.innerHTML=profiles.map((p,i)=>'<div class="card row"><div class="avatar">'+(p.avatarUrl?'<img class="wisalAvatarImg" alt="" src="'+esc(p.avatarUrl)+'">':esc((p.displayName||'و').slice(0,1)))+'</div><div class="usertext"><b>'+esc(p.displayName||'مستخدم')+'</b><span class="muted">@'+esc(p.username||'')+'</span></div><button class="btn" data-uid="'+esc(p.uid)+'">إضافة</button></div>').join('');
 box.querySelectorAll('button[data-uid]').forEach(b=>b.onclick=()=>window.wisalAddFriend(b.dataset.uid));
 }catch(e){box.innerHTML='<div class="empty">تعذر البحث: '+esc(e.message)+'</div>'}
};
window.openChat=function(){note('اختر صديقاً من قائمة الأصدقاء لبدء محادثة حقيقية.')};
})();