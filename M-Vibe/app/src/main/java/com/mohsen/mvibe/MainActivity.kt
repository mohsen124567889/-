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
    val auth = remember { FirebaseAuth.getInstance() }
    var current by remember { mutableStateOf(auth.currentUser) }
    var tab by remember { mutableStateOf(0) }
    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { current = it.currentUser }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }
    MaterialTheme(colorScheme = darkColorScheme(primary = Purple, background = Bg, surface = Panel)) {
        if (current == null) AuthPage()
        else Scaffold(
            containerColor = Bg,
            bottomBar = {
                NavigationBar(containerColor = Panel) {
                    listOf("الرئيسية","اكتشف","نشر","الرسائل","حسابي").forEachIndexed { i, title ->
                        NavigationBarItem(selected = tab == i, onClick = { tab = i }, icon = {
                            Icon(listOf(Icons.Default.Home,Icons.Default.Search,Icons.Default.Add,Icons.Default.ChatBubbleOutline,Icons.Default.Person)[i], null)
                        }, label = { Text(title, fontSize = 10.sp) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Lilac, selectedTextColor = Lilac, indicatorColor = Purple.copy(alpha=.25f)))
                    }
                }
            }
        ) { p ->
            when(tab) {
                0 -> LiveFeed(Modifier.padding(p))
                1 -> Discover(Modifier.padding(p))
                2 -> Publish(Modifier.padding(p)) { tab = 0 }
                3 -> SimplePage(Modifier.padding(p), "الرسائل الخاصة", "سيتم تنفيذ المحادثات المباشرة في المرحلة التالية.")
                else -> Profile(Modifier.padding(p)) { auth.signOut() }
            }
        }
    }
}

@Composable
private fun AuthPage() {
    val auth = remember { FirebaseAuth.getInstance() }
    val db = remember { FirebaseFirestore.getInstance() }
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var signup by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().background(Bg).padding(24.dp), horizontalAlignment=Alignment.CenterHorizontally, verticalArrangement=Arrangement.Center) {
        Box(Modifier.size(82.dp).clip(RoundedCornerShape(26.dp)).background(Brush.linearGradient(listOf(Purple,Pink))), contentAlignment=Alignment.Center) { Text("MV",color=Color.White,fontSize=32.sp,fontWeight=FontWeight.Black) }
        Spacer(Modifier.height(16.dp))
        Text("M VIBE",color=Color.White,fontSize=29.sp,fontWeight=FontWeight.ExtraBold)
        Text(if(signup) "إنشاء حساب جديد" else "مرحباً بعودتك",color=Lilac)
        Spacer(Modifier.height(24.dp))
        if(signup) OutlinedTextField(name,{name=it},Modifier.fillMaxWidth(),label={Text("اسم المستخدم")},singleLine=true)
        OutlinedTextField(email,{email=it},Modifier.fillMaxWidth(),label={Text("البريد الإلكتروني")},singleLine=true)
        OutlinedTextField(pass,{pass=it},Modifier.fillMaxWidth(),label={Text("كلمة المرور")},singleLine=true)
        if(message.isNotBlank()) Text(message,color=Pink,fontSize=12.sp)
        Button(enabled=!busy && email.isNotBlank() && pass.length>=6 && (!signup || name.isNotBlank()),onClick={
            scope.launch {
                busy=true; message=""
                try {
                    val result=if(signup) auth.createUserWithEmailAndPassword(email.trim(),pass).await() else auth.signInWithEmailAndPassword(email.trim(),pass).await()
                    val account=result.user ?: throw IllegalStateException("تعذر إنشاء الحساب")
                    if(signup) db.collection("users").document(account.uid).set(mapOf("uid" to account.uid,"username" to name.trim(),"email" to email.trim(),"createdAt" to FieldValue.serverTimestamp())).await()
                } catch(e:Exception) { message=e.localizedMessage ?: "تعذر تسجيل الدخول" }
                finally { busy=false }
            }
        },modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=Purple)) { Text(if(busy) "يرجى الانتظار…" else if(signup) "إنشاء الحساب" else "تسجيل الدخول") }
        TextButton(onClick={signup=!signup;message=""}) { Text(if(signup) "لدي حساب بالفعل" else "إنشاء حساب جديد",color=Lilac) }
        Text("يلزم تفعيل Email/Password في Firebase Authentication.",color=Color.Gray,fontSize=10.sp)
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
    LaunchedEffect(query) {
        if(query.trim().length>=2) db.collection("users").limit(100).get().addOnSuccessListener { snap ->
            results=snap.documents.mapNotNull { it.getString("username") }.filter { it.contains(query.trim(),true) }
        } else results=emptyList()
    }
    Column(modifier.fillMaxSize().background(Bg).padding(18.dp)) {
        Text("اكتشف",color=Color.White,fontSize=26.sp,fontWeight=FontWeight.Bold)
        OutlinedTextField(query,{query=it},Modifier.fillMaxWidth().padding(top=12.dp),placeholder={Text("ابحث عن اسم مستخدم")},singleLine=true)
        LazyColumn { items(results) { Text("@"+it,color=Color.White,modifier=Modifier.fillMaxWidth().padding(14.dp)) } }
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
    var name by remember { mutableStateOf(user?.email?.substringBefore("@") ?: "mvibe") }
    LaunchedEffect(user?.uid) { user?.uid?.let { db.collection("users").document(it).get().addOnSuccessListener { d -> name=d.getString("username") ?: name } } }
    Column(modifier.fillMaxSize().background(Bg).padding(22.dp),horizontalAlignment=Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End) { TextButton(onClick=onLogout) { Text("تسجيل الخروج",color=Pink) } }
        Spacer(Modifier.height(28.dp))
        Box(Modifier.size(100.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Purple,Pink))),contentAlignment=Alignment.Center) { Text(name.take(1).uppercase(),color=Color.White,fontSize=42.sp,fontWeight=FontWeight.Black) }
        Spacer(Modifier.height(12.dp));Text(name,color=Color.White,fontSize=22.sp,fontWeight=FontWeight.Bold)
        Text(user?.email ?: "",color=Lilac,fontSize=12.sp)
        Spacer(Modifier.height(20.dp));Text("ملفك مرتبط بحساب Firebase.",color=Color.Gray,fontSize=12.sp)
    }
}
