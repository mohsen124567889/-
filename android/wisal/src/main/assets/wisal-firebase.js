(function(){
'use strict';
const cfg={apiKey:"AIzaSyBOTl7GjYPnYV62WeCcaIiYZwqhJgodq-8",authDomain:"webchat-e4b06.firebaseapp.com",databaseURL:"https://webchat-e4b06-default-rtdb.firebaseio.com",projectId:"webchat-e4b06",storageBucket:"webchat-e4b06.firebasestorage.app",messagingSenderId:"1046507368149",appId:"1:1046507368149:web:e919031d24e25ddf223c5c",measurementId:"G-CY2EMZ9KVS"};
if(!firebase.apps.length)firebase.initializeApp(cfg);
const auth=firebase.auth(),db=firebase.firestore();
// Android WebView compatibility: use long-polling instead of streaming transport.
// This avoids Firestore WebChannel internal-state assertions on some WebView builds.
db.settings({experimentalForceLongPolling:true,useFetchStreams:false});

let user=null,signup=false,profileListener=null,repairingProfile=false,creatingProfile=false;
const style=document.createElement('style');
style.textContent='#wisalAuth{min-height:100dvh;background:#f7f7f4;display:flex;align-items:center;justify-content:center;padding:22px}#wisalAuth .box{width:min(440px,100%);background:#fff;border:1px solid #e9e9e4;border-radius:25px;padding:24px;box-shadow:0 16px 45px #1111}#wisalAuth .logo{width:66px;height:66px;border-radius:21px;background:#fffc00;display:grid;place-items:center;font-size:32px;font-weight:950;margin:0 auto 14px}#wisalAuth h1{text-align:center;margin:0 0 5px}#wisalAuth p{text-align:center;color:#777;margin:0 0 18px}#wisalAuth input{width:100%;height:48px;border:1px solid #e8e8e2;border-radius:13px;padding:0 13px;margin:6px 0;background:#fbfbf8;outline:none}#wisalAuth .go{width:100%;height:49px;border-radius:14px;background:#fffc00;font-weight:850;margin-top:12px}#wisalAuth .switch{width:100%;padding:14px;font-weight:700}#wisalAuth .err{display:none;background:#fff0f0;color:#b22;padding:10px;border-radius:10px;margin-top:10px;font-size:12px}#wisalAuth .note{text-align:center;color:#888;font-size:11px;line-height:1.7;margin-top:9px}.wisalAvatarImg{width:100%;height:100%;border-radius:50%;object-fit:cover;display:block}';
document.head.appendChild(style);
const gate=document.createElement('div');gate.id='wisalAuth';gate.innerHTML='<div class="box"><div class="logo">و</div><h1>وِصال</h1><p>تواصل مع أصدقائك بأمان</p><div id="wSignFields" style="display:none"><input id="wName" placeholder="الاسم الظاهر" autocomplete="name"><input id="wUsername" placeholder="اسم المستخدم (إنجليزي)" autocomplete="username"></div><input id="wEmail" type="email" placeholder="البريد الإلكتروني" autocomplete="email"><input id="wPass" type="password" placeholder="كلمة المرور" autocomplete="current-password"><div class="err" id="wErr"></div><button class="go" id="wSubmit">تسجيل الدخول</button><button class="switch" id="wSwitch">إنشاء حساب جديد</button><button class="switch" id="wReset" style="font-size:12px;padding:4px;color:#777">نسيت كلمة المرور؟</button><div class="note">حسابك وبياناتك محفوظة في Firebase. لا تشارك كلمة مرورك مع أحد.</div></div>';
document.body.insertBefore(gate,document.body.firstChild);
const app=document.querySelector('.app');
function error(t){const e=document.getElementById('wErr');e.textContent=t;e.style.display='block'}
function friendly(e){const c=e.code||'';if(c.includes('email-already-in-use'))return'هذا البريد مسجل مسبقاً.';if(c.includes('invalid-email'))return'البريد الإلكتروني غير صحيح.';if(c.includes('user-not-found')||c.includes('wrong-password')||c.includes('invalid-credential'))return'البريد أو كلمة المرور غير صحيحة.';if(c.includes('network-request-failed'))return'تحقق من اتصال الإنترنت.';if(c.includes('operation-not-allowed'))return'فعّل تسجيل الدخول بالبريد وكلمة المرور من Firebase Authentication.';return e.message||'تعذر إكمال العملية.'}
async function saveWisalProfile(u,data){
 const username=data.username.toLowerCase(),uname=db.collection('wisalUsernames').doc(username),profile=db.collection('wisalUsers').doc(u.uid);
 await db.runTransaction(async tx=>{
  const found=await tx.get(uname);
  if(found.exists&&found.data().uid!==u.uid)throw new Error('اسم المستخدم مستخدم، اختر اسماً آخر.');
  if(!found.exists)tx.set(uname,{uid:u.uid,createdAt:firebase.firestore.FieldValue.serverTimestamp()});
  tx.set(profile,{uid:u.uid,displayName:data.displayName,displayNameLower:data.displayName.toLowerCase(),username,usernameLower:username,avatarUrl:data.avatarUrl||'',createdAt:firebase.firestore.FieldValue.serverTimestamp(),updatedAt:firebase.firestore.FieldValue.serverTimestamp()},{merge:true});
 });
}
function pendingProfile(){try{return JSON.parse(localStorage.getItem('wisal_pending_profile')||'null')}catch(e){return null}}

document.getElementById('wReset').onclick=async()=>{const email=document.getElementById('wEmail').value.trim();if(!email)return error('أدخل بريدك الإلكتروني أولاً.');try{await auth.sendPasswordResetEmail(email);error('أرسلنا رابط إعادة تعيين كلمة المرور إلى بريدك.');document.getElementById('wErr').style.background='#eefaf2';document.getElementById('wErr').style.color='#167a45'}catch(e){error(friendly(e))}};
document.getElementById('wSwitch').onclick=()=>{signup=!signup;document.getElementById('wSignFields').style.display=signup?'block':'none';document.getElementById('wSubmit').textContent=signup?'إنشاء الحساب':'تسجيل الدخول';document.getElementById('wSwitch').textContent=signup?'لديك حساب؟ تسجيل الدخول':'إنشاء حساب جديد';document.getElementById('wErr').style.display='none';document.getElementById('wPass').autocomplete=signup?'new-password':'current-password'};
document.getElementById('wSubmit').onclick=async()=>{
 const email=document.getElementById('wEmail').value.trim().toLowerCase(),pass=document.getElementById('wPass').value;
 const name=document.getElementById('wName').value.trim(),username=document.getElementById('wUsername').value.trim().toLowerCase().replace(/^@/,'');
 document.getElementById('wErr').style.display='none';
 const alreadyAuthenticated=auth.currentUser&&auth.currentUser.email===email;
 if(!email||(!pass&&!alreadyAuthenticated))return error('أدخل البريد الإلكتروني وكلمة المرور.');
 if(!alreadyAuthenticated&&pass.length<6)return error('كلمة المرور يجب أن تكون 6 أحرف على الأقل.');
 const b=document.getElementById('wSubmit');b.disabled=true;b.textContent='يرجى الانتظار…';
 try{
  if(signup){
   if(name.length<2)throw new Error('اكتب اسماً ظاهراً صحيحاً.');
   if(!/^[a-z0-9._]{3,20}$/.test(username))throw new Error('اسم المستخدم من 3 إلى 20 حرفاً إنجليزياً أو رقماً أو نقطة.');
   creatingProfile=true;
   const pending={email,displayName:name,username,avatarUrl:''};
   try{localStorage.setItem('wisal_pending_profile',JSON.stringify(pending))}catch(e){}
   // إذا كان حساب Auth موجوداً من محاولة سابقة، أكمل ملفه بدلاً من إنشاء حساب مكرر.
   let account=auth.currentUser;
   if(!account||account.email!==email)account=(await auth.createUserWithEmailAndPassword(email,pass)).user;
   await saveWisalProfile(account,pending);
   try{localStorage.removeItem('wisal_pending_profile')}catch(e){}
  }else await auth.signInWithEmailAndPassword(email,pass);
 }catch(e){error(friendly(e))}
 finally{creatingProfile=false;b.disabled=false;b.textContent=signup?'إنشاء الحساب':'تسجيل الدخول'}
};
function toastSafe(t){if(typeof window.toast==='function')window.toast(t);else alert(t)}
function updateProfile(p){
 const avatar=p.avatarUrl||'';
 const name=document.getElementById('profileDisplayName'),handle=document.getElementById('profileUsername'),mail=document.getElementById('profileEmail');
 if(name)name.textContent=p.displayName||'مستخدم وِصال';if(handle)handle.textContent='@'+(p.username||'');if(mail)mail.textContent=user&&user.email||'';
 const av=document.getElementById('profileAvatar');if(av){if(avatar)av.innerHTML='<img class="wisalAvatarImg" alt="الصورة الشخصية" src="'+escapeHtml(avatar)+'">';else av.textContent=(p.displayName||'و').slice(0,1)}
 const header=document.querySelector('#mainHeader .avatar');if(header){if(avatar)header.innerHTML='<img class="wisalAvatarImg" alt="" src="'+escapeHtml(avatar)+'">';else header.textContent=(p.displayName||'و').slice(0,1)}
}
auth.onAuthStateChanged(async u=>{
 user=u;
 if(!u){if(profileListener)profileListener();gate.style.display='flex';if(app)app.style.display='none';return}
 if(profileListener)profileListener();
 const ref=db.collection('wisalUsers').doc(u.uid);
 profileListener=ref.onSnapshot(async s=>{
  if(s.exists){
   gate.style.display='none';if(app)app.style.display='block';updateProfile(s.data());
   if(!s.data().displayNameLower&&s.data().displayName){ref.update({displayNameLower:s.data().displayName.toLowerCase(),updatedAt:firebase.firestore.FieldValue.serverTimestamp()}).catch(()=>{})}
   try{localStorage.removeItem('wisal_pending_profile')}catch(e){}
   setTimeout(()=>{if(typeof window.renderChats==='function')window.renderChats();if(typeof window.renderFriends==='function')window.renderFriends()},0);
   return;
  }
  if(creatingProfile||repairingProfile)return;
  const pending=pendingProfile();
  if(pending&&(pending.email||'').toLowerCase()===(u.email||'').toLowerCase()){
   repairingProfile=true;
   try{await saveWisalProfile(u,pending);try{localStorage.removeItem('wisal_pending_profile')}catch(e){}}
   catch(err){gate.style.display='flex';if(app)app.style.display='none';signup=true;document.getElementById('wSignFields').style.display='block';document.getElementById('wEmail').value=u.email||'';document.getElementById('wSubmit').textContent='إكمال الحساب';error('حسابك محفوظ. أكمل بيانات ملفك الشخصي ثم أعد المحاولة: '+friendly(err))}
   finally{repairingProfile=false}
   return;
  }
  gate.style.display='flex';if(app)app.style.display='none';signup=true;
  document.getElementById('wSignFields').style.display='block';
  document.getElementById('wEmail').value=u.email||'';
  document.getElementById('wSubmit').textContent='إكمال الحساب';
  error('حسابك محفوظ، لكن ملفك الشخصي غير مكتمل. أدخل الاسم واسم المستخدم لإكماله.');
 },e=>toastSafe('تعذر تحميل الملف: '+friendly(e)));
});
window.wisalRequestPasswordReset=async()=>{try{const email=(auth.currentUser&&auth.currentUser.email)||document.getElementById('wEmail')?.value?.trim();if(!email)throw new Error('لا يوجد بريد إلكتروني مرتبط بالحساب.');await auth.sendPasswordResetEmail(email);toastSafe('تم إرسال رابط إعادة تعيين كلمة المرور إلى بريدك.')}catch(e){toastSafe('تعذر إرسال الرابط: '+friendly(e))}};
window.wisalSignOut=async()=>{if(confirm('هل تريد تسجيل الخروج؟'))await auth.signOut()};
window.wisalEditProfile=async()=>{
 if(!user)return;const ref=db.collection('wisalUsers').doc(user.uid),snap=await ref.get(),p=snap.data()||{};
 const name=prompt('الاسم الظاهر',p.displayName||'');if(name===null)return;if(name.trim().length<2)return toastSafe('الاسم قصير جداً');
 await ref.update({displayName:name.trim(),displayNameLower:name.trim().toLowerCase(),updatedAt:firebase.firestore.FieldValue.serverTimestamp()});
 const picker=document.getElementById('wisalAvatarPicker');if(picker)picker.click();else{const input=document.createElement('input');input.type='file';input.accept='image/jpeg,image/png,image/webp';input.onchange=()=>window.wisalUploadAvatar(input.files[0]);input.click()}
};
window.wisalUploadAvatar=async file=>{
 if(!file||!user)return;
 if(!/^image\/(jpeg|png|webp)$/.test(file.type)||file.size>1500*1024)return toastSafe('اختر صورة JPG أو PNG أو WEBP أقل من 1.5 ميجابايت.');
 try{
  toastSafe('جارٍ رفع الصورة وحفظها في حسابك…');
  const form=new FormData();form.append('file',file);form.append('upload_preset','wisal_upload');
  const response=await fetch('https://api.cloudinary.com/v1_1/xhbsoupf/image/upload',{method:'POST',body:form});
  const result=await response.json();
  if(!response.ok||!result.secure_url)throw new Error(result.error&&result.error.message||'تعذر رفع الصورة إلى التخزين.');
  await db.collection('wisalUsers').doc(user.uid).update({avatarUrl:result.secure_url,updatedAt:firebase.firestore.FieldValue.serverTimestamp()});
  toastSafe('تم حفظ الصورة في حسابك وستظهر على أجهزتك الأخرى.');
 }catch(e){toastSafe('تعذر حفظ الصورة: '+friendly(e))}
};
window.wisalSearchUser=async value=>{
 const username=value.trim().toLowerCase().replace(/^@/,'');if(username.length<3)return toastSafe('اكتب اسم مستخدم من 3 أحرف على الأقل.');
 try{const s=await db.collection('wisalUsers').where('usernameLower','==',username).limit(1).get(),box=document.getElementById('friendList');if(s.empty){box.innerHTML='<div class="empty">لم يتم العثور على مستخدم بهذا الاسم.</div>';return}
 const p=s.docs[0].data();if(p.uid===user.uid){box.innerHTML='<div class="empty">هذا حسابك.</div>';return}
 box.innerHTML='<div class="card row"><div class="avatar">'+(p.displayName||'و').slice(0,1)+'</div><div class="usertext"><b>'+escapeHtml(p.displayName||'مستخدم')+'</b><span class="muted">@'+escapeHtml(p.username)+'</span></div><button class="btn" onclick="wisalSendFriendRequest(\''+p.uid+'\')">إضافة</button></div>';
 }catch(e){toastSafe('تعذر البحث: '+friendly(e))}
};
window.wisalSendFriendRequest=async uid=>{
 try{const id=user.uid+'_'+uid;await db.collection('wisalFriendRequests').doc(id).set({fromUid:user.uid,toUid:uid,status:'pending',createdAt:firebase.firestore.FieldValue.serverTimestamp()});toastSafe('تم إرسال طلب الصداقة')}catch(e){toastSafe('تعذر إرسال الطلب: '+friendly(e))}
};
function escapeHtml(s){return String(s).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]))}
window.renderFriends=function(){
 const box=document.getElementById('friendList');if(box)box.innerHTML='<div class="empty">ابحث عن اسم المستخدم لإرسال طلب صداقة.</div>';
 const input=document.querySelector('#friends .search input');if(input){input.placeholder='اسم المستخدم الدقيق';input.onkeydown=e=>{if(e.key==='Enter')window.wisalSearchUser(input.value)}}
};
window.renderChats=function(){const list=document.getElementById('chatList'),empty=document.getElementById('chatEmpty');if(list)list.innerHTML='<div class="empty">لا توجد محادثات بعد. أضف صديقاً لبدء التواصل.</div>';if(empty)empty.style.display='none'};
document.addEventListener('DOMContentLoaded',()=>{const input=document.querySelector('#friends .search input');if(input){input.placeholder='اسم المستخدم الدقيق';input.onkeydown=e=>{if(e.key==='Enter')window.wisalSearchUser(input.value)}}});
window.wisalSocialContext=()=>({user:user,db:db,auth:auth});
})();
window.renderMoreProfile=async function(){
 const c=window.wisalSocialContext&&window.wisalSocialContext();if(!c||!c.user||!c.db)return;
 try{
  const uid=c.user.uid;
  const results=await Promise.all([
   c.db.collection('wisalUsers').doc(uid).get(),
   c.db.collection('wisalFriends').doc(uid).collection('items').get(),
   c.db.collection('wisalGroups').where('memberUids','array-contains',uid).get(),
   c.db.collection('wisalChats').where('memberUids','array-contains',uid).get()
  ]);
  const p=results[0].data()||{},name=p.displayName||c.user.displayName||'Chat User',username=p.username||'ChatUser';
  const n=document.getElementById('moreDisplayName'),u=document.getElementById('moreUsername'),h=document.getElementById('headerAvatar');
  if(n)n.textContent=name;if(u)u.textContent='@'+username;
  const dn=document.getElementById('profileDisplayName'),du=document.getElementById('profileUsername'),em=document.getElementById('profileEmail');
  if(dn)dn.textContent=name;if(du)du.textContent='@'+username;if(em)em.textContent=c.user.email||'حساب Chat';
  if(h){if(p.avatarUrl)h.innerHTML='<img alt="" src="'+String(p.avatarUrl).replace(/"/g,'&quot;')+'" style="width:100%;height:100%;object-fit:cover;border-radius:50%">';else h.textContent=(name||'C').slice(0,1)}
  const values={profileChatCount:results[3].size,profileFriendCount:results[1].size,profileGroupCount:results[2].size};
  Object.keys(values).forEach(id=>{const el=document.getElementById(id);if(el)el.textContent=String(values[id])});
 }catch(e){['profileChatCount','profileFriendCount','profileGroupCount'].forEach(id=>{const el=document.getElementById(id);if(el)el.textContent='—'})}
};
