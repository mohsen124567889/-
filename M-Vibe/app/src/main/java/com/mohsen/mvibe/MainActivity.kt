package com.mohsen.mvibe

import android.net.Uri
import android.os.Bundle
import android.widget.VideoView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private val Bg = Color(0xFF08070D)
private val Panel = Color(0xFF15121D)
private val Purple = Color(0xFF9B5CFF)
private val Lilac = Color(0xFFE3D2FF)
private val Pink = Color(0xFFFF4F9A)

private data class ClipPost(val id:String,val uid:String,val username:String,val caption:String,val url:String,val likes:Long)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.BLACK
        window.navigationBarColor = android.graphics.Color.BLACK
        setContent { MvibeApp() }
    }
}

@Composable
private fun MvibeApp() {
    val auth=remember { FirebaseAuth.getInstance() }
    var current by remember { mutableStateOf(auth.currentUser) }
    var tab by remember { mutableStateOf(0) }
    var extraPage by remember { mutableStateOf("") }
    val drawerState=rememberDrawerState(DrawerValue.Closed)
    val scope=rememberCoroutineScope()
    DisposableEffect(auth) {
        val listener=FirebaseAuth.AuthStateListener { current=it.currentUser }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }
    MaterialTheme(colorScheme=darkColorScheme(primary=Purple,background=Bg,surface=Panel)) {
        if(current==null) AuthPage() else ModalNavigationDrawer(
            drawerState=drawerState,
            drawerContent={
                ModalDrawerSheet(drawerContainerColor=Panel,drawerContentColor=Color.White) {
                    Spacer(Modifier.height(30.dp))
                    Text("M-VIBE",Modifier.padding(horizontal=22.dp),color=Color.White,fontSize=26.sp,fontWeight=FontWeight.Black)
                    Text("@"+(current?.email?.substringBefore("@") ?: "mvibe"),Modifier.padding(start=22.dp,bottom=18.dp),color=Color.Gray,fontSize=12.sp)
                    HorizontalDivider(color=Color.DarkGray)
                    listOf("الأصدقاء","مكتبة الفيديوهات","الإشعارات","الإعدادات والخصوصية","مركز المساعدة").forEachIndexed { i,item ->
                        NavigationDrawerItem(label={Text(item)},selected=extraPage==item,onClick={extraPage=item;scope.launch{drawerState.close()}},
                            icon={Icon(listOf(Icons.Default.People,Icons.Default.VideoLibrary,Icons.Default.Notifications,Icons.Default.Settings,Icons.Default.HelpOutline)[i],null)},
                            colors=NavigationDrawerItemDefaults.colors(unselectedContainerColor=Color.Transparent,selectedContainerColor=Purple.copy(alpha=.22f),selectedTextColor=Lilac,unselectedTextColor=Color.White))
                    }
                    Spacer(Modifier.weight(1f))
                    NavigationDrawerItem(label={Text("تسجيل الخروج",color=Pink)},selected=false,onClick={auth.signOut()},icon={Icon(Icons.Default.Logout,null,tint=Pink)})
                    Spacer(Modifier.height(18.dp))
                }
            }
        ) {
            Scaffold(containerColor=Bg,bottomBar={
                Row(Modifier.fillMaxWidth().height(62.dp).background(Color.Black).navigationBarsPadding(),horizontalArrangement=Arrangement.SpaceAround,verticalAlignment=Alignment.CenterVertically) {
                    val labels=listOf("الملف الشخصي","صندوق الوارد","إنشاء","الأصدقاء","الرئيسية")
                    val icons=listOf(Icons.Default.Person,Icons.Default.Inbox,Icons.Default.AddBox,Icons.Default.People,Icons.Default.Home)
                    val destinations=listOf(4,3,2,1,0)
                    labels.forEachIndexed { i,label ->
                        val selected=tab==destinations[i] && extraPage.isEmpty()
                        Column(Modifier.weight(1f).fillMaxHeight().clickable { tab=destinations[i];extraPage="" },horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
                            if(i==2) Box(Modifier.size(width=34.dp,height=25.dp).clip(RoundedCornerShape(7.dp)).background(Brush.horizontalGradient(listOf(Color(0xFF25F4EE),Color.White,Color(0xFFFF2D55)))),contentAlignment=Alignment.Center) {
                                Icon(Icons.Default.Add,null,tint=Color.Black,modifier=Modifier.size(22.dp))
                            } else Icon(icons[i],null,tint=if(selected) Color.White else Color.LightGray,modifier=Modifier.size(23.dp))
                            Text(label,color=if(selected) Color.White else Color.Gray,fontSize=8.sp,maxLines=1)
                        }
                    }
                }
            }) { p ->
                Box(Modifier.fillMaxSize().background(Bg)) {
                    if(extraPage.isNotEmpty()) {
                        when(extraPage) {
                            "الأصدقاء" -> FriendsPage(Modifier.fillMaxSize())
                            "مكتبة الفيديوهات" -> VideoLibraryPage(Modifier.fillMaxSize())
                            "الإشعارات" -> NotificationsPage(Modifier.fillMaxSize())
                            "الإعدادات والخصوصية" -> SettingsPage(Modifier.fillMaxSize(),onLogout={auth.signOut()})
                            else -> HelpPage(Modifier.fillMaxSize())
                        }
                    } else when(tab) {
                        0 -> LiveFeed(Modifier.fillMaxSize())
                        1 -> FriendsPage(Modifier.fillMaxSize())
                        2 -> Publish(Modifier.fillMaxSize()) { tab=0;extraPage="" }
                        3 -> InboxPage(Modifier.fillMaxSize())
                        else -> Profile(Modifier.fillMaxSize()) { auth.signOut() }
                    }
                    if(extraPage.isEmpty() && tab==0) {
                        Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding().padding(top=8.dp),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically) {
                            Text("أتابعه",color=Color.White.copy(alpha=.72f),fontSize=16.sp,modifier=Modifier.clickable { })
                            Spacer(Modifier.width(24.dp))
                            Column(horizontalAlignment=Alignment.CenterHorizontally) {
                                Text("لك",color=Color.White,fontSize=18.sp,fontWeight=FontWeight.Bold)
                                Spacer(Modifier.height(4.dp));Box(Modifier.width(24.dp).height(2.dp).background(Color.White))
                            }
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick={extraPage="بحث"}) { Icon(Icons.Default.Search,null,tint=Color.White,modifier=Modifier.size(27.dp)) }
                            IconButton(onClick={scope.launch{drawerState.open()}}) { Icon(Icons.Default.Menu,null,tint=Color.White) }
                        }
                    } else if(extraPage.isEmpty() && tab==1) {
                        Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding().padding(16.dp),verticalAlignment=Alignment.CenterVertically) {
                            IconButton(onClick={extraPage="بحث"}) { Icon(Icons.Default.PersonAdd,null,tint=Color.White) }
                            Spacer(Modifier.weight(1f))
                            Text("الأصدقاء",color=Color.White,fontSize=20.sp,fontWeight=FontWeight.Bold)
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick={tab=3}) { Icon(Icons.Default.MailOutline,null,tint=Color.White) }
                        }
                    } else if(extraPage.isEmpty() && tab==4) {
                        IconButton(onClick={scope.launch{drawerState.open()}},modifier=Modifier.align(Alignment.TopStart).statusBarsPadding()) { Icon(Icons.Default.Menu,null,tint=Color.White) }
                    }
                    if(extraPage=="بحث") {
                        Discover(Modifier.fillMaxSize())
                        IconButton(onClick={extraPage=""},modifier=Modifier.align(Alignment.TopStart).statusBarsPadding()) { Icon(Icons.Default.ArrowBack,null,tint=Color.White) }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthPage() {
    val auth=remember { FirebaseAuth.getInstance() }
    val db=remember { FirebaseFirestore.getInstance() }
    val storage=remember { FirebaseStorage.getInstance() }
    val scope=rememberCoroutineScope()
    var email by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var signup by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var selectedPhoto by remember { mutableStateOf<Uri?>(null) }
    var passwordVisible by remember { mutableStateOf(false) }
    val photoPicker=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { selectedPhoto=it }
    fun friendlyError(e:Exception):String {
        val raw=e.message.orEmpty()
        return when {
            raw.contains("email-already-in-use",true) -> "هذا البريد مسجل مسبقاً. سجّل الدخول بدلاً من إنشاء حساب جديد."
            raw.contains("invalid-email",true) -> "صيغة البريد الإلكتروني غير صحيحة."
            raw.contains("weak-password",true) -> "كلمة المرور ضعيفة. استخدم 6 أحرف أو أكثر."
            raw.contains("user-not-found",true) || raw.contains("wrong-password",true) || raw.contains("invalid-credential",true) -> "البريد الإلكتروني أو كلمة المرور غير صحيحة."
            raw.contains("network",true) -> "تعذر الاتصال بالإنترنت. تحقق من اتصالك وحاول مجدداً."
            raw.contains("too-many-requests",true) -> "محاولات كثيرة. انتظر قليلاً ثم حاول مجدداً."
            raw.contains("operation-not-allowed",true) -> "تسجيل البريد غير مفعّل في Firebase Authentication."
            else -> "تعذر إكمال العملية. تحقق من اتصالك وإعدادات Firebase ثم حاول مجدداً."
        }
    }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF171020),Bg,Bg)))) {
        Column(Modifier.fillMaxSize().imePadding().padding(horizontal=24.dp).padding(top=28.dp,bottom=18.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
            Box(Modifier.size(78.dp).clip(RoundedCornerShape(25.dp)).background(Brush.linearGradient(listOf(Purple,Pink,Color(0xFF25D9E8)))),contentAlignment=Alignment.Center) {
                Text("MV",color=Color.White,fontSize=29.sp,fontWeight=FontWeight.Black)
            }
            Spacer(Modifier.height(12.dp))
            Text("M-VIBE",color=Color.White,fontSize=30.sp,fontWeight=FontWeight.ExtraBold)
            Text("شارك لحظاتك واكتشف عالمك",color=Lilac,fontSize=13.sp)
            Spacer(Modifier.height(22.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Panel.copy(alpha=.96f)).padding(20.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                Text(if(signup) "إنشاء حساب جديد" else "مرحباً بعودتك",color=Color.White,fontSize=22.sp,fontWeight=FontWeight.Bold)
                Text(if(signup) "أنشئ ملفك وابدأ مشاركة لحظاتك" else "سجّل الدخول للمتابعة إلى حسابك",color=Color.Gray,fontSize=12.sp,modifier=Modifier.padding(top=5.dp,bottom=17.dp))
                if(signup) {
                    Box(Modifier.size(88.dp).clip(CircleShape).background(Color(0xFF292235)).clickable(enabled=!busy) { photoPicker.launch("image/*") },contentAlignment=Alignment.Center) {
                        if(selectedPhoto!=null) coil.compose.AsyncImage(model=selectedPhoto,contentDescription="صورة الملف الشخصي",modifier=Modifier.fillMaxSize().clip(CircleShape))
                        else Column(horizontalAlignment=Alignment.CenterHorizontally) {
                            Icon(Icons.Default.AddAPhoto,null,tint=Lilac,modifier=Modifier.size(27.dp))
                            Text("الصورة",color=Color.Gray,fontSize=10.sp)
                        }
                    }
                    Text("إضافة صورة شخصية (اختياري)",color=Lilac,fontSize=11.sp,modifier=Modifier.padding(top=7.dp,bottom=12.dp))
                    OutlinedTextField(name,{name=it},Modifier.fillMaxWidth(),label={Text("اسم المستخدم")},singleLine=true,shape=RoundedCornerShape(13.dp),enabled=!busy)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(bio,{bio=it},Modifier.fillMaxWidth(),label={Text("نبذة عنك (اختياري)")},singleLine=true,shape=RoundedCornerShape(13.dp),enabled=!busy)
                    Spacer(Modifier.height(10.dp))
                }
                OutlinedTextField(email,{email=it},Modifier.fillMaxWidth(),label={Text("البريد الإلكتروني")},singleLine=true,shape=RoundedCornerShape(13.dp),enabled=!busy)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(pass,{pass=it},Modifier.fillMaxWidth(),label={Text("كلمة المرور")},singleLine=true,shape=RoundedCornerShape(13.dp),enabled=!busy,
                    visualTransformation=if(passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon={ IconButton(onClick={passwordVisible=!passwordVisible}) { Icon(if(passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,null,tint=Color.Gray) } })
                if(message.isNotBlank()) Text(message,color=Color(0xFFFF8BAE),fontSize=12.sp,modifier=Modifier.fillMaxWidth().padding(top=10.dp))
                Spacer(Modifier.height(17.dp))
                Button(enabled=!busy && email.contains("@") && pass.length>=6 && (!signup || name.trim().length>=3),onClick={
                    scope.launch {
                        busy=true;message=""
                        try {
                            val cleanEmail=email.trim().lowercase()
                            if(signup) {
                                val result=auth.createUserWithEmailAndPassword(cleanEmail,pass).await()
                                val account=result.user ?: error("تعذر إنشاء الحساب")
                                var photoUrl=""
                                if(selectedPhoto!=null) {
                                    val ref=storage.reference.child("profileImages/"+account.uid+"/avatar.jpg")
                                    ref.putFile(selectedPhoto!!).await()
                                    photoUrl=ref.downloadUrl.await().toString()
                                }
                                db.collection("users").document(account.uid).set(mapOf(
                                    "uid" to account.uid,"username" to name.trim(),"email" to cleanEmail,
                                    "bio" to bio.trim(),"photoUrl" to photoUrl,
                                    "createdAt" to FieldValue.serverTimestamp(),"updatedAt" to FieldValue.serverTimestamp()
                                )).await()
                            } else {
                                val result=auth.signInWithEmailAndPassword(cleanEmail,pass).await()
                                val account=result.user ?: error("تعذر تسجيل الدخول")
                                val ref=db.collection("users").document(account.uid)
                                val snap=ref.get().await()
                                if(!snap.exists()) ref.set(mapOf("uid" to account.uid,"username" to (account.displayName ?: cleanEmail.substringBefore("@")),"email" to cleanEmail,"photoUrl" to "" ,"createdAt" to FieldValue.serverTimestamp()),com.google.firebase.firestore.SetOptions.merge()).await()
                            }
                        } catch(e:Exception) {
                            message=friendlyError(e)
                            if(signup && auth.currentUser!=null) auth.signOut()
                        } finally { busy=false }
                    }
                },modifier=Modifier.fillMaxWidth().height(51.dp),shape=RoundedCornerShape(14.dp),colors=ButtonDefaults.buttonColors(containerColor=Purple)) {
                    if(busy) CircularProgressIndicator(Modifier.size(21.dp),color=Color.White,strokeWidth=2.dp)
                    else Text(if(signup) "إنشاء الحساب" else "تسجيل الدخول",fontWeight=FontWeight.Bold)
                }
                if(!signup) TextButton(enabled=!busy && email.contains("@"),onClick={
                    scope.launch { busy=true;message=""
                        try { auth.sendPasswordResetEmail(email.trim()).await();message="أرسلنا رابط إعادة تعيين كلمة المرور إلى بريدك." }
                        catch(e:Exception) { message=friendlyError(e) }
                        finally { busy=false }
                    }
                },modifier=Modifier.align(Alignment.End)) { Text("نسيت كلمة المرور؟",color=Lilac,fontSize=12.sp) }
                HorizontalDivider(color=Color.DarkGray,modifier=Modifier.padding(vertical=9.dp))
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text(if(signup) "لديك حساب بالفعل؟" else "ليس لديك حساب؟",color=Color.Gray,fontSize=12.sp)
                    TextButton(enabled=!busy,onClick={signup=!signup;message="";selectedPhoto=null}) {
                        Text(if(signup) "تسجيل الدخول" else "إنشاء حساب",color=Lilac,fontWeight=FontWeight.Bold)
                    }
                }
            }
            Text("بالمتابعة، أنت توافق على شروط الاستخدام وسياسة الخصوصية.",color=Color.Gray,fontSize=10.sp,modifier=Modifier.padding(top=15.dp))
        }
    }
}

@Composable
private fun LiveFeed(modifier:Modifier=Modifier) {
    val db=remember { FirebaseFirestore.getInstance() }
    var posts by remember { mutableStateOf<List<ClipPost>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var problem by remember { mutableStateOf("") }
    DisposableEffect(db) {
        val reg:ListenerRegistration=db.collection("posts").orderBy("createdAt",Query.Direction.DESCENDING).limit(60).addSnapshotListener { snap,e ->
            if(e!=null) problem=e.localizedMessage ?: "تعذر تحميل المنشورات"
            else posts=snap?.documents?.mapNotNull { d ->
                val uid=d.getString("uid") ?: return@mapNotNull null
                ClipPost(d.id,uid,d.getString("username") ?: "mvibe",d.getString("caption") ?: "",d.getString("videoUrl") ?: "",d.getLong("likes") ?: 0)
            } ?: emptyList()
            loading=false
        }
        onDispose { reg.remove() }
    }
    Box(modifier.fillMaxSize().background(Bg)) {
        if(posts.isNotEmpty()) {
            val pager=rememberPagerState(pageCount={posts.size})
            VerticalPager(state=pager,modifier=Modifier.fillMaxSize()) { i -> FeedPost(posts[i]) }
        } else Column(Modifier.align(Alignment.Center).padding(24.dp),horizontalAlignment=Alignment.CenterHorizontally) {
            Icon(Icons.Default.VideoLibrary,null,tint=Purple,modifier=Modifier.size(52.dp))
            Text(if(loading) "جارٍ تحميل الفيديوهات…" else "لا توجد فيديوهات منشورة",color=Color.White,fontWeight=FontWeight.Bold)
            Text(if(problem.isNotBlank()) problem else "كن أول من ينشر فيديو في M Vibe.",color=Lilac,fontSize=12.sp)
        }
        Text("لك",Modifier.align(Alignment.TopCenter).padding(top=12.dp),color=Color.White,fontSize=18.sp,fontWeight=FontWeight.Bold)
    }
}

@Composable
private fun FeedPost(post:ClipPost) {
    val user=FirebaseAuth.getInstance().currentUser ?: return
    val db=remember { FirebaseFirestore.getInstance() }
    val scope=rememberCoroutineScope()
    val context= LocalContext.current
    var liked by remember(post.id) { mutableStateOf(false) }
    var commentsOpen by remember { mutableStateOf(false) }
    var comment by remember { mutableStateOf("") }
    var comments by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(post.id) { liked=db.collection("posts").document(post.id).collection("likes").document(user.uid).get().await().exists() }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if(post.url.isNotBlank()) AndroidView(factory={ ctx -> VideoView(ctx).apply { setVideoURI(Uri.parse(post.url));setOnPreparedListener { it.isLooping=true;start() } } },modifier=Modifier.fillMaxSize())
        else Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF35145B),Bg,Color(0xFF21102C)))),contentAlignment=Alignment.Center) { Text("M VIBE",color=Lilac,fontSize=32.sp,fontWeight=FontWeight.Black) }
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth(.78f).padding(start=16.dp,bottom=24.dp)) {
            Text("@"+post.username,color=Color.White,fontWeight=FontWeight.Bold)
            Spacer(Modifier.height(7.dp));Text(post.caption,color=Color.White)
        }
        Column(Modifier.align(Alignment.BottomEnd).padding(end=12.dp,bottom=22.dp),horizontalAlignment=Alignment.CenterHorizontally) {
            Action(if(liked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,if(liked) Pink else Color.White,post.likes.toString()) {
                scope.launch { try {
                    val ref=db.collection("posts").document(post.id)
                    val like=ref.collection("likes").document(user.uid)
                    if(liked) { like.delete().await();ref.update("likes",FieldValue.increment(-1)).await() }
                    else { like.set(mapOf("uid" to user.uid,"createdAt" to FieldValue.serverTimestamp())).await();ref.update("likes",FieldValue.increment(1)).await() }
                    liked=!liked
                } catch(_:Exception) {} }
            }
            Action(Icons.Default.ChatBubble,Color.White,"تعليق") {
                commentsOpen=true
                db.collection("posts").document(post.id).collection("comments").orderBy("createdAt").limit(100).addSnapshotListener { s,_ -> comments=s?.documents?.map { it.getString("text") ?: "" } ?: emptyList() }
            }
            Action(Icons.Default.Share,Color.White,"مشاركة") {
                val intent=android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT,post.url)
                context.startActivity(android.content.Intent.createChooser(intent,"مشاركة الفيديو"))
            }
        }
    }
    if(commentsOpen) AlertDialog(onDismissRequest={commentsOpen=false},title={Text("التعليقات")},text={
        Column {
            LazyColumn(Modifier.heightIn(max=220.dp)) { items(comments) { Text(it,color=Lilac,modifier=Modifier.padding(5.dp)) } }
            OutlinedTextField(comment,{comment=it},Modifier.fillMaxWidth(),placeholder={Text("اكتب تعليقاً")})
        }
    },confirmButton={TextButton(onClick={
        if(comment.isNotBlank()) scope.launch { try {
            db.collection("posts").document(post.id).collection("comments").add(mapOf("uid" to user.uid,"text" to comment.trim(),"createdAt" to FieldValue.serverTimestamp())).await()
            comment=""
        } catch(_:Exception) {} }
    }) { Text("إرسال") }},containerColor=Panel)
}

@Composable
private fun Action(icon:androidx.compose.ui.graphics.vector.ImageVector,tint:Color,label:String,onClick:()->Unit) {
    Column(horizontalAlignment=Alignment.CenterHorizontally) {
        IconButton(onClick=onClick) { Icon(icon,null,tint=tint,modifier=Modifier.size(28.dp)) }
        Text(label,color=Color.White,fontSize=10.sp)
    }
}

@Composable
private fun Publish(modifier:Modifier=Modifier,onPublished:()->Unit) {
    val context=LocalContext.current
    val auth=remember { FirebaseAuth.getInstance() }
    val db=remember { FirebaseFirestore.getInstance() }
    val storage=remember { FirebaseStorage.getInstance() }
    val scope=rememberCoroutineScope()
    var uri by remember { mutableStateOf<Uri?>(null) }
    var caption by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri=it }
    Column(modifier.fillMaxSize().background(Bg).padding(18.dp)) {
        Text("إنشاء منشور",color=Color.White,fontSize=26.sp,fontWeight=FontWeight.Bold)
        Box(Modifier.fillMaxWidth().weight(1f).padding(vertical=14.dp).clip(RoundedCornerShape(20.dp)).background(Panel).clickable { picker.launch("video/*") },contentAlignment=Alignment.Center) {
            if(uri==null) Column(horizontalAlignment=Alignment.CenterHorizontally) { Icon(Icons.Default.VideoLibrary,null,tint=Purple,modifier=Modifier.size(54.dp));Text("اختر فيديو من المعرض",color=Color.White) }
            else AndroidView(factory={ VideoView(it).apply { setVideoURI(uri);setOnPreparedListener { p -> p.isLooping=true;start() } } },modifier=Modifier.fillMaxSize())
        }
        OutlinedTextField(caption,{caption=it},Modifier.fillMaxWidth(),label={Text("وصف الفيديو")},minLines=2)
        if(message.isNotBlank()) Text(message,color=Lilac,fontSize=12.sp)
        Button(enabled=uri!=null && !busy,onClick={
            scope.launch {
                busy=true;message="جارٍ رفع الفيديو…"
                try {
                    val u=auth.currentUser ?: throw IllegalStateException("سجّل الدخول")
                    val postRef=db.collection("posts").document()
                    val file=storage.reference.child("videos/"+u.uid+"/"+postRef.id+".mp4")
                    file.putFile(uri!!).await()
                    val url=file.downloadUrl.await().toString()
                    val profile=db.collection("users").document(u.uid).get().await()
                    val username=profile.getString("username") ?: (u.email?.substringBefore("@") ?: "mvibe")
                    postRef.set(mapOf("uid" to u.uid,"username" to username,"caption" to caption.trim(),"videoUrl" to url,"likes" to 0L,"createdAt" to FieldValue.serverTimestamp())).await()
                    message="تم نشر الفيديو";uri=null;caption="";onPublished()
                } catch(e:Exception) { message=e.localizedMessage ?: "فشل النشر؛ راجع إعدادات Firebase" }
                finally { busy=false }
            }
        },modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=Purple)) { Text(if(busy) "جارٍ النشر…" else "نشر الفيديو") }
    }
}

@Composable
private fun Discover(modifier:Modifier=Modifier) {
    val db=remember { FirebaseFirestore.getInstance() }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<String>>(emptyList()) }
    val history=listOf("مناظر طبيعية","السعودية","أغاني جديدة","تصميم","تقنية")
    LaunchedEffect(query) {
        if(query.trim().length>=2) db.collection("users").limit(100).get().addOnSuccessListener { snap ->
            results=snap.documents.mapNotNull { it.getString("username") }.filter { it.contains(query.trim(),true) }
        } else results=emptyList()
    }
    Column(modifier.fillMaxSize().background(Bg).padding(horizontal=18.dp, vertical=16.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text("بحث",color=Color.White,fontSize=25.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f))
            Icon(Icons.Default.Search,null,tint=Lilac,modifier=Modifier.size(24.dp))
        }
        OutlinedTextField(query,{query=it},Modifier.fillMaxWidth().padding(top=14.dp),placeholder={Text("ابحث عن فيديوهات أو أشخاص")},singleLine=true,shape=RoundedCornerShape(16.dp))
        if(query.isBlank()) {
            Text("عمليات البحث الأخيرة",color=Color.White,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=24.dp,bottom=10.dp))
            history.forEach { term ->
                Row(Modifier.fillMaxWidth().clickable { query=term }.padding(vertical=9.dp),verticalAlignment=Alignment.CenterVertically) {
                    Icon(Icons.Default.History,null,tint=Color.Gray)
                    Text(term,color=Color.White,modifier=Modifier.weight(1f).padding(horizontal=12.dp))
                    Icon(Icons.Default.ArrowOutward,null,tint=Color.Gray)
                }
            }
            Text("مقترحات لك",color=Color.White,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=22.dp,bottom=12.dp))
            listOf("ترند السعودية","مقاطع مضحكة","موسيقى جديدة","مناظر طبيعية","تقنية").forEachIndexed { i, term ->
                Row(Modifier.fillMaxWidth().clickable { query=term }.padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically) {
                    Box(Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)).background(Brush.linearGradient(listOf(Purple.copy(alpha=.7f),Panel))),contentAlignment=Alignment.Center) {
                        Icon(Icons.Default.Whatshot,null,tint=if(i==0) Pink else Lilac)
                    }
                    Text(term,color=Color.White,modifier=Modifier.weight(1f).padding(horizontal=12.dp))
                    Icon(Icons.Default.ChevronLeft,null,tint=Color.Gray)
                }
            }
        } else {
            Text("الحسابات",color=Lilac,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=18.dp,bottom=8.dp))
            if(results.isEmpty()) Text("لا توجد حسابات مطابقة حتى الآن",color=Color.Gray,modifier=Modifier.padding(12.dp))
            LazyColumn { items(results) { username ->
                Row(Modifier.fillMaxWidth().padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Purple,Pink))),contentAlignment=Alignment.Center) { Text(username.take(1).uppercase(),color=Color.White,fontWeight=FontWeight.Bold) }
                    Text("@"+username,color=Color.White,modifier=Modifier.padding(horizontal=12.dp))
                }
                HorizontalDivider(color=Color.DarkGray)
            } }
        }
    }
}

@Composable
private fun SectionTitle(title:String, subtitle:String="") {
    Column(Modifier.fillMaxWidth().padding(bottom=14.dp)) {
        Text(title,color=Color.White,fontSize=24.sp,fontWeight=FontWeight.Bold)
        if(subtitle.isNotBlank()) Text(subtitle,color=Color.Gray,fontSize=12.sp)
    }
}

@Composable
private fun FriendsPage(modifier:Modifier=Modifier) {
    val db=remember { FirebaseFirestore.getInstance() }
    val me=FirebaseAuth.getInstance().currentUser?.uid
    var users by remember { mutableStateOf<List<Pair<String,String>>>(emptyList()) }
    var search by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { db.collection("users").limit(100).get().addOnSuccessListener { snap ->
        users=snap.documents.filter { it.id!=me }.map { it.id to (it.getString("username") ?: "مستخدم") }
    } }
    Column(modifier.background(Bg).padding(horizontal=16.dp, vertical=14.dp)) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            Text("الأصدقاء",color=Color.White,fontSize=22.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f))
            Icon(Icons.Default.MailOutline,null,tint=Color.White)
        }
        Spacer(Modifier.height(18.dp))
        LazyColumn {
            item {
                Row(horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                    Column(horizontalAlignment=Alignment.CenterHorizontally,modifier=Modifier.width(66.dp)) {
                        Box(Modifier.size(62.dp).clip(CircleShape).background(Color(0xFF1687E8)),contentAlignment=Alignment.Center) {
                            Icon(Icons.Default.Add,null,tint=Color.White,modifier=Modifier.size(30.dp))
                        }
                        Text("إضافة",color=Color.White,fontSize=11.sp,modifier=Modifier.padding(top=6.dp))
                    }
                    users.take(8).forEach { u ->
                        Column(horizontalAlignment=Alignment.CenterHorizontally,modifier=Modifier.width(66.dp)) {
                            Box(Modifier.size(62.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Purple,Pink))).padding(3.dp).clip(CircleShape).background(Panel),contentAlignment=Alignment.Center) {
                                Text(u.second.take(1),color=Color.White,fontSize=22.sp,fontWeight=FontWeight.Bold)
                            }
                            Text(u.second,color=Color.White,fontSize=11.sp,maxLines=1)
                        }
                    }
                }
                Spacer(Modifier.height(22.dp))
                OutlinedTextField(search,{search=it},Modifier.fillMaxWidth(),placeholder={Text("البحث عن الأصدقاء")},singleLine=true,shape=RoundedCornerShape(14.dp))
                Text("اقتراحات لك",color=Color.White,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=20.dp,bottom=8.dp))
            }
            items(users.filter { it.second.contains(search,true) }) { u ->
                Row(Modifier.fillMaxWidth().padding(vertical=10.dp),verticalAlignment=Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Purple,Pink))),contentAlignment=Alignment.Center) { Text(u.second.take(1),color=Color.White,fontSize=20.sp,fontWeight=FontWeight.Bold) }
                    Column(Modifier.weight(1f).padding(horizontal=12.dp)) {
                        Text(u.second,color=Color.White,fontWeight=FontWeight.Bold)
                        Text("نشط الآن",color=Color(0xFF42D66B),fontSize=11.sp)
                    }
                    OutlinedButton(onClick={
                        me?.let { db.collection("users").document(it).collection("following").document(u.first).set(mapOf("uid" to u.first,"createdAt" to FieldValue.serverTimestamp())) }
                    },shape=RoundedCornerShape(8.dp),contentPadding=PaddingValues(horizontal=18.dp,vertical=5.dp)) { Text("متابعة",fontSize=12.sp,color=Color.White) }
                }
            }
        }
    }
}

@Composable
private fun InboxPage(modifier:Modifier=Modifier) {
    var selected by remember { mutableStateOf("الكل") }
    val entries = listOf("إعجابات" to "تفاعلات جديدة على مقاطعك","تعليقات" to "شاهد تعليقات الآخرين على منشوراتك","متابعون جدد" to "اكتشف الأشخاص الذين يتابعونك","رسائل" to "ابدأ محادثة مع أصدقائك")
    Column(modifier.fillMaxSize().background(Bg).padding(horizontal=18.dp, vertical=16.dp)) {
        SectionTitle("صندوق الوارد","الإشعارات والرسائل والتفاعلات")
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly) {
            listOf("الكل","الإشعارات","الرسائل").forEach { t ->
                Column(horizontalAlignment=Alignment.CenterHorizontally,modifier=Modifier.clickable { selected=t }.padding(horizontal=10.dp)) {
                    Text(t,color=if(selected==t) Lilac else Color.Gray,fontWeight=if(selected==t) FontWeight.Bold else FontWeight.Normal)
                    Spacer(Modifier.height(9.dp))
                    Box(Modifier.fillMaxWidth().height(2.dp).background(if(selected==t) Lilac else Color.Transparent))
                }
            }
        }
        HorizontalDivider(color=Purple.copy(alpha=.5f))
        if(selected=="الرسائل") {
            Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) {
                Column(horizontalAlignment=Alignment.CenterHorizontally) {
                    Icon(Icons.Default.MailOutline,null,tint=Purple,modifier=Modifier.size(48.dp))
                    Text("رسائلك الخاصة",color=Color.White,fontWeight=FontWeight.Bold,fontSize=18.sp)
                    Text("ستظهر محادثاتك هنا عندما تبدأ التواصل مع أصدقائك.",color=Color.Gray,fontSize=12.sp)
                }
            }
        } else {
            entries.filter { selected=="الكل" || it.first!="رسائل" }.forEachIndexed { i,item ->
                Row(Modifier.fillMaxWidth().padding(vertical=17.dp),verticalAlignment=Alignment.CenterVertically) {
                    val icon=when(i) { 0->Icons.Default.Favorite;1->Icons.Default.ChatBubble;2->Icons.Default.PersonAdd;else->Icons.Default.Mail }
                    val tint=when(i) { 0->Pink;1->Color(0xFF3678F5);2->Color(0xFF3975E8);else->Color(0xFFE83D83) }
                    Box(Modifier.size(44.dp).clip(CircleShape).background(tint),contentAlignment=Alignment.Center) { Icon(icon,null,tint=Color.White) }
                    Column(Modifier.weight(1f).padding(horizontal=12.dp)) {
                        Text(item.first,color=Color.White,fontWeight=FontWeight.Bold)
                        Text(item.second,color=Color.Gray,fontSize=11.sp)
                    }
                    Icon(Icons.Default.ChevronLeft,null,tint=Color.Gray)
                }
            }
            Text("نشاط آخر",color=Color.White,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=22.dp))
            Text("ستظهر هنا أحدث أنشطة حسابك.",color=Color.Gray,fontSize=12.sp,modifier=Modifier.padding(top=7.dp))
        }
    }
}

@Composable
private fun VideoLibraryPage(modifier:Modifier=Modifier) {
    val db=remember { FirebaseFirestore.getInstance() }
    val uid=FirebaseAuth.getInstance().currentUser?.uid
    var count by remember { mutableIntStateOf(0) }
    LaunchedEffect(uid) { uid?.let { db.collection("posts").whereEqualTo("uid",it).get().addOnSuccessListener { count=it.size() } } }
    Column(modifier.fillMaxSize().background(Bg).padding(18.dp)) {
        SectionTitle("مكتبة الفيديوهات","منشوراتك المحفوظة على حسابك")
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly) {
            listOf("الكل" to count,"مقاطع فيديو" to count,"صور" to 0).forEach { (t,n) ->
                Column(horizontalAlignment=Alignment.CenterHorizontally) { Text(n.toString(),color=Lilac,fontSize=22.sp,fontWeight=FontWeight.Bold);Text(t,color=Color.Gray,fontSize=11.sp) }
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(if(count==0) "لم تنشر فيديوهات بعد" else "لديك $count فيديو منشور",color=Color.White)
    }
}

@Composable
private fun NotificationsPage(modifier:Modifier=Modifier) {
    Column(modifier.fillMaxSize().background(Bg).padding(18.dp)) {
        SectionTitle("الإشعارات","آخر التفاعلات على حسابك")
        Text("ستظهر هنا إشعارات الإعجابات والتعليقات والمتابعين الجدد عند تفعيلها.",color=Color.Gray)
    }
}

@Composable
private fun SettingsPage(modifier:Modifier=Modifier,onLogout:()->Unit) {
    var privateAccount by remember { mutableStateOf(false) }
    var allowMessages by remember { mutableStateOf(true) }
    var darkMode by remember { mutableStateOf(true) }
    Column(modifier.background(Bg).padding(horizontal=16.dp,vertical=18.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text("الإعدادات والخصوصية",color=Color.White,fontSize=21.sp,fontWeight=FontWeight.Bold)
        }
        Text("الحساب",color=Color.Gray,fontSize=12.sp,modifier=Modifier.padding(top=24.dp,bottom=8.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Panel).padding(horizontal=14.dp)) {
            SettingsRow("إدارة الحساب","",onLogout)
            SettingsRow("الخصوصية","من يمكنه مشاهدة المحتوى") {}
            SettingsRow("الأمان","كلمة المرور والأجهزة") {}
        }
        Text("المحتوى والعرض",color=Color.Gray,fontSize=12.sp,modifier=Modifier.padding(top=22.dp,bottom=8.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Panel).padding(horizontal=14.dp)) {
            SettingsRow("تفضيلات المحتوى","إدارة ما يظهر لك") {}
            SettingsRow("مشاهدة شخصية","سجل المشاهدة") {}
            SettingsRow("اللغة","العربية") {}
            SettingsToggle("الوضع الداكن","",darkMode){darkMode=it}
        }
        Text("التنبيهات",color=Color.Gray,fontSize=12.sp,modifier=Modifier.padding(top=22.dp,bottom=8.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Panel).padding(horizontal=14.dp)) {
            SettingsToggle("إشعارات التطبيق","",allowMessages){allowMessages=it}
        }
        Spacer(Modifier.weight(1f))
        TextButton(onClick=onLogout,modifier=Modifier.fillMaxWidth()) { Text("تسجيل الخروج",color=Pink) }
    }
}

@Composable
private fun SettingsRow(title:String,detail:String,onClick:()->Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick=onClick).padding(vertical=15.dp),verticalAlignment=Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(title,color=Color.White);Text(detail,color=Color.Gray,fontSize=11.sp) }
        Icon(Icons.Default.ChevronLeft,null,tint=Color.Gray)
    }
    HorizontalDivider(color=Color.DarkGray)
}

@Composable
private fun SettingsToggle(title:String,detail:String,value:Boolean,onChange:(Boolean)->Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(title,color=Color.White);Text(detail,color=Color.Gray,fontSize=11.sp) }
        Switch(checked=value,onCheckedChange=onChange,colors=SwitchDefaults.colors(checkedThumbColor=Purple))
    }
}

@Composable
private fun HelpPage(modifier:Modifier=Modifier) {
    Column(modifier.fillMaxSize().background(Bg).padding(18.dp)) {
        SectionTitle("مركز المساعدة","نحن هنا لمساعدتك")
        Text("للمساعدة في تسجيل الدخول أو النشر أو الإبلاغ عن مشكلة، تواصل مع فريق دعم M Vibe.",color=Color.Gray)
    }
}

@Composable
private fun SimplePage(modifier:Modifier,title:String,description:String) {
    Column(modifier.fillMaxSize().background(Bg),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
        Icon(Icons.Default.ChatBubbleOutline,null,tint=Purple,modifier=Modifier.size(48.dp))
        Text(title,color=Color.White,fontSize=20.sp,fontWeight=FontWeight.Bold)
        Text(description,color=Lilac,fontSize=12.sp)
    }
}

@Composable
private fun Profile(modifier:Modifier=Modifier,onLogout:()->Unit) {
    val user=FirebaseAuth.getInstance().currentUser
    val db=remember { FirebaseFirestore.getInstance() }
    val storage=remember { FirebaseStorage.getInstance() }
    val scope=rememberCoroutineScope()
    val context=LocalContext.current
    var name by remember { mutableStateOf(user?.email?.substringBefore("@") ?: "mvibe") }
    var bio by remember { mutableStateOf("") }
    var photoUrl by remember { mutableStateOf("") }
    var postCount by remember { mutableIntStateOf(0) }
    var followingCount by remember { mutableIntStateOf(0) }
    var followerCount by remember { mutableIntStateOf(0) }
    var captions by remember { mutableStateOf<List<String>>(emptyList()) }
    var editOpen by remember { mutableStateOf(false) }
    var editName by remember { mutableStateOf("") }
    var editBio by remember { mutableStateOf("") }
    var newPhoto by remember { mutableStateOf<Uri?>(null) }
    var busy by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf("") }
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { newPhoto=it }
    LaunchedEffect(user?.uid) {
        user?.uid?.let { uid ->
            try {
                val d=db.collection("users").document(uid).get().await()
                name=d.getString("username") ?: name
                bio=d.getString("bio") ?: ""
                photoUrl=d.getString("photoUrl") ?: ""
                val posts=db.collection("posts").whereEqualTo("uid",uid).get().await()
                postCount=posts.size()
                captions=posts.documents.map { it.getString("caption") ?: "فيديو M-Vibe" }
                followingCount=db.collection("users").document(uid).collection("following").get().await().size()
                followerCount=db.collection("users").document(uid).collection("followers").get().await().size()
            } catch(_:Exception) { notice="تعذر تحميل بعض بيانات الملف الشخصي." }
        }
    }
    Column(modifier.fillMaxSize().background(Bg).padding(horizontal=16.dp, vertical=10.dp)) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            Text("@"+name,color=Color.White,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f))
            IconButton(onClick={editName=name;editBio=bio;newPhoto=null;editOpen=true}) { Icon(Icons.Default.Edit,null,tint=Color.White) }
            IconButton(onClick=onLogout) { Icon(Icons.Default.Logout,null,tint=Pink) }
        }
        Spacer(Modifier.height(15.dp))
        Box(Modifier.size(112.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Purple,Pink))).align(Alignment.CenterHorizontally),contentAlignment=Alignment.Center) {
            if(photoUrl.isNotBlank()) coil.compose.AsyncImage(model=photoUrl,contentDescription="الصورة الشخصية",modifier=Modifier.fillMaxSize().clip(CircleShape))
            else Text(name.take(1).uppercase(),color=Color.White,fontSize=42.sp,fontWeight=FontWeight.Black)
        }
        Text("@"+name,Modifier.align(Alignment.CenterHorizontally).padding(top=10.dp),color=Color.White,fontSize=18.sp,fontWeight=FontWeight.Bold)
        if(bio.isNotBlank()) Text(bio,Modifier.align(Alignment.CenterHorizontally).padding(top=5.dp),color=Color.Gray,fontSize=12.sp)
        Row(Modifier.fillMaxWidth().padding(vertical=22.dp),horizontalArrangement=Arrangement.SpaceEvenly) {
            listOf("$postCount" to "منشور","$followerCount" to "متابعون","$followingCount" to "يتابع").forEach { (n,t) ->
                Column(horizontalAlignment=Alignment.CenterHorizontally) { Text(n,color=Color.White,fontSize=19.sp,fontWeight=FontWeight.Bold);Text(t,color=Color.Gray,fontSize=11.sp) }
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick={editName=name;editBio=bio;newPhoto=null;editOpen=true},modifier=Modifier.weight(1f),shape=RoundedCornerShape(10.dp)) { Text("تعديل الملف الشخصي",color=Color.White,fontSize=11.sp) }
            OutlinedButton(onClick={
                val intent=android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT,"تابعني على M-Vibe: @$name")
                context.startActivity(android.content.Intent.createChooser(intent,"مشاركة الملف"))
            },modifier=Modifier.weight(1f),shape=RoundedCornerShape(10.dp)) { Text("مشاركة الملف",color=Color.White,fontSize=11.sp) }
        }
        if(notice.isNotBlank()) Text(notice,color=Pink,fontSize=11.sp,modifier=Modifier.padding(top=8.dp))
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.Center) { Icon(Icons.Default.GridOn,null,tint=Color.White) }
        HorizontalDivider(color=Color.DarkGray,modifier=Modifier.padding(top=12.dp,bottom=10.dp))
        if(captions.isEmpty()) {
            Box(Modifier.fillMaxWidth().weight(1f),contentAlignment=Alignment.Center) {
                Column(horizontalAlignment=Alignment.CenterHorizontally) {
                    Icon(Icons.Default.VideoLibrary,null,tint=Color.Gray,modifier=Modifier.size(42.dp))
                    Text("لم تنشر أي مقاطع بعد",color=Color.Gray)
                }
            }
        } else {
            LazyColumn(Modifier.weight(1f)) {
                items(captions.chunked(3)) { rowItems ->
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                        rowItems.forEach { caption ->
                            Box(Modifier.weight(1f).height(126.dp).padding(bottom=4.dp).clip(RoundedCornerShape(6.dp)).background(Brush.linearGradient(listOf(Panel,Purple.copy(alpha=.3f)))),contentAlignment=Alignment.BottomStart) {
                                Text(caption,color=Color.White,fontSize=10.sp,maxLines=3,modifier=Modifier.padding(6.dp))
                            }
                        }
                        repeat(3-rowItems.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
    if(editOpen) AlertDialog(
        onDismissRequest={if(!busy) editOpen=false},
        title={Text("تعديل الملف الشخصي",color=Color.White)},
        text={
            Column(horizontalAlignment=Alignment.CenterHorizontally) {
                Box(Modifier.size(88.dp).clip(CircleShape).background(Panel).clickable(enabled=!busy){picker.launch("image/*")},contentAlignment=Alignment.Center) {
                    when {
                        newPhoto!=null -> coil.compose.AsyncImage(model=newPhoto,contentDescription="الصورة الجديدة",modifier=Modifier.fillMaxSize().clip(CircleShape))
                        photoUrl.isNotBlank() -> coil.compose.AsyncImage(model=photoUrl,contentDescription="الصورة الحالية",modifier=Modifier.fillMaxSize().clip(CircleShape))
                        else -> Icon(Icons.Default.AddAPhoto,null,tint=Lilac,modifier=Modifier.size(30.dp))
                    }
                }
                Text("اضغط لتغيير الصورة",color=Lilac,fontSize=11.sp,modifier=Modifier.padding(7.dp))
                OutlinedTextField(editName,{editName=it},label={Text("اسم المستخدم")},singleLine=true,enabled=!busy)
                OutlinedTextField(editBio,{editBio=it},label={Text("النبذة")},singleLine=true,enabled=!busy)
                if(busy) CircularProgressIndicator(color=Purple,modifier=Modifier.padding(top=10.dp))
            }
        },
        confirmButton={TextButton(enabled=!busy && editName.trim().length>=3,onClick={
            scope.launch {
                busy=true
                try {
                    val uid=user?.uid ?: error("انتهت الجلسة، سجّل الدخول مجدداً")
                    var uploadedUrl=photoUrl
                    if(newPhoto!=null) {
                        val ref=storage.reference.child("profileImages/"+uid+"/avatar.jpg")
                        ref.putFile(newPhoto!!).await()
                        uploadedUrl=ref.downloadUrl.await().toString()
                    }
                    db.collection("users").document(uid).set(mapOf("uid" to uid,"username" to editName.trim(),"bio" to editBio.trim(),"photoUrl" to uploadedUrl,"email" to user.email,"updatedAt" to FieldValue.serverTimestamp()),com.google.firebase.firestore.SetOptions.merge()).await()
                    name=editName.trim();bio=editBio.trim();photoUrl=uploadedUrl;notice="تم تحديث الملف الشخصي بنجاح";editOpen=false
                } catch(e:Exception) { notice="تعذر حفظ التعديلات. تحقق من اتصالك وصلاحيات Firebase." }
                finally { busy=false }
            }
        }) { Text("حفظ") }},
        dismissButton={TextButton(enabled=!busy,onClick={editOpen=false}){Text("إلغاء")}},
        containerColor=Panel
    )
}
