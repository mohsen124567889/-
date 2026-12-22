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
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.launch

private val Bg = Color(0xFF08070D)
private val SurfaceDark = Color(0xFF15121D)
private val Purple = Color(0xFF9B5CFF)
private val Lilac = Color(0xFFE3D2FF)
private val Pink = Color(0xFFFF4F9A)

private data class ClipItem(val user: String, val caption: String, val sound: String, val likes: String, val comments: String, val tint: Color)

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
    var tab by remember { mutableStateOf("home") }
    var selectedVideo by remember { mutableStateOf<Uri?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { selectedVideo = it }
    MaterialTheme(colorScheme = darkColorScheme(primary = Purple, background = Bg, surface = SurfaceDark)) {
        Scaffold(
            containerColor = Bg,
            bottomBar = {
                Row(
                    modifier = Modifier.fillMaxWidth().height(64.dp).background(Color(0xFF100D16)),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NavItem("home", "الرئيسية", Icons.Default.Home, tab) { tab = "home" }
                    NavItem("discover", "اكتشف", Icons.Default.Search, tab) { tab = "discover" }
                    NavItem("create", "نشر", Icons.Default.Add, tab) { tab = "create"; picker.launch("video/*") }
                    NavItem("inbox", "الوارد", Icons.Default.ChatBubbleOutline, tab) { tab = "inbox" }
                    NavItem("profile", "حسابي", Icons.Default.Person, tab) { tab = "profile" }
                }
            }
        ) { padding ->
            when (tab) {
                "home" -> FeedScreen(Modifier.padding(padding))
                "discover" -> DiscoverScreen(Modifier.padding(padding))
                "create" -> CreateScreen(selectedVideo, { picker.launch("video/*") }, Modifier.padding(padding))
                "inbox" -> InboxScreen(Modifier.padding(padding))
                "profile" -> ProfileScreen(Modifier.padding(padding))
            }
        }
    }
}

@Composable
private fun NavItem(key: String, label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, selected: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier.width(64.dp).fillMaxHeight().clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, null, tint = if (selected == key) Lilac else Color.Gray, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(3.dp))
        Text(label, color = if (selected == key) Lilac else Color.Gray, fontSize = 10.sp)
    }
}

private val sampleClips = listOf(
    ClipItem("m_vibe", "أهلاً بك في M Vibe 💜 شارك لحظتك وخلك قريب من مجتمعك.", "الصوت الأصلي - M Vibe", "12.8K", "328", Color(0xFF35145B)),
    ClipItem("vibe_daily", "كل يوم يحمل فرصة جديدة لصناعة لحظة جميلة.", "Vibe sound · original", "8,421", "196", Color(0xFF16244A)),
    ClipItem("creator.sa", "هنا تبدأ الحكايات… وهذه مساحتك للإبداع.", "صوت رائج · M Vibe", "5,207", "84", Color(0xFF4A163C))
)

@Composable
private fun FeedScreen(modifier: Modifier = Modifier) {
    val pager = rememberPagerState(pageCount = { sampleClips.size })
    var feed by remember { mutableStateOf("لك") }
    Box(modifier.fillMaxSize().background(Bg)) {
        VerticalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
            VideoPage(sampleClips[page])
        }
        Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text("متابعة", color = Color.White.copy(alpha = .75f), fontSize = 15.sp, modifier = Modifier.clickable { feed = "متابعة" })
            Spacer(Modifier.width(22.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("لك", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { feed = "لك" })
                Spacer(Modifier.height(4.dp))
                Box(Modifier.width(23.dp).height(3.dp).clip(CircleShape).background(Purple))
            }
        }
        if (feed == "متابعة") {
            Text("عرض مقاطع الحسابات التي تتابعها", color = Lilac, fontSize = 11.sp, modifier = Modifier.align(Alignment.TopCenter).padding(top = 43.dp))
        }
    }
}

@Composable
private fun VideoPage(item: ClipItem) {
    var liked by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }
    var following by remember { mutableStateOf(false) }
    var showComments by remember { mutableStateOf(false) }
    var showShare by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(item.tint, Color(0xFF09070E), Color(0xFF1B1028))))) {
        // Branded visual placeholder until community video hosting is connected.
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(92.dp).clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(Purple, Pink))), contentAlignment = Alignment.Center) {
                Text("MV", color = Color.White, fontSize = 35.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.height(13.dp))
            Text("M VIBE", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 3.sp)
            Text("لحظتك تستاهل تنشاف", color = Lilac.copy(alpha = .8f), fontSize = 13.sp)
        }
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth(.78f).padding(start = 17.dp, bottom = 25.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("@${item.user}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(Modifier.width(10.dp))
                Text(if (following) "تتابعه" else "+ متابعة", color = Lilac, fontSize = 12.sp, modifier = Modifier.clickable { following = !following })
            }
            Spacer(Modifier.height(8.dp))
            Text(item.caption, color = Color.White, fontSize = 14.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(9.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.MusicNote, null, tint = Color.White, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
                Text(item.sound, color = Color.White, fontSize = 11.sp)
            }
        }
        Column(Modifier.align(Alignment.BottomEnd).padding(end = 13.dp, bottom = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(46.dp).clip(CircleShape).background(Purple), contentAlignment = Alignment.Center) { Text("M", color = Color.White, fontWeight = FontWeight.Black, fontSize = 22.sp) }
            Spacer(Modifier.height(17.dp))
            ActionIcon(if (liked) Icons.Default.Favorite else Icons.Default.FavoriteBorder, if (liked) Pink else Color.White, if (liked) "أعجبك" else item.likes) { liked = !liked }
            Spacer(Modifier.height(12.dp))
            ActionIcon(Icons.Default.ChatBubble, Color.White, item.comments) { showComments = true }
            Spacer(Modifier.height(12.dp))
            ActionIcon(Icons.Default.Bookmark, if (saved) Lilac else Color.White, if (saved) "تم الحفظ" else "حفظ") { saved = !saved }
            Spacer(Modifier.height(12.dp))
            ActionIcon(Icons.Default.Share, Color.White, "مشاركة") { showShare = true }
        }
    }
    if (showComments) {
        AlertDialog(onDismissRequest = { showComments = false }, title = { Text("التعليقات") }, text = { Text("ستظهر تعليقات المجتمع هنا بعد تفعيل الخادم.") }, confirmButton = { TextButton(onClick = { showComments = false }) { Text("إغلاق") } }, containerColor = SurfaceDark, titleContentColor = Color.White, textContentColor = Lilac)
    }
    if (showShare) {
        AlertDialog(onDismissRequest = { showShare = false }, title = { Text("مشاركة الفيديو") }, text = { Text("مشاركة روابط الفيديو ستتوفر عند نشر المقاطع على الخادم.") }, confirmButton = { TextButton(onClick = { showShare = false }) { Text("حسناً") } }, containerColor = SurfaceDark, titleContentColor = Color.White, textContentColor = Lilac)
    }
}

@Composable
private fun ActionIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = onClick, modifier = Modifier.size(45.dp)) { Icon(icon, null, tint = tint, modifier = Modifier.size(29.dp)) }
        Text(label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun DiscoverScreen(modifier: Modifier = Modifier) {
    var query by remember { mutableStateOf("") }
    Column(modifier.fillMaxSize().background(Bg).padding(18.dp)) {
        Text("اكتشف", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(15.dp))
        OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("ابحث عن أشخاص أو مقاطع") }, leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true, shape = RoundedCornerShape(16.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Purple, unfocusedBorderColor = Color.DarkGray, focusedTextColor = Color.White, unfocusedTextColor = Color.White))
        Spacer(Modifier.height(20.dp))
        Text("مواضيع رائجة", color = Lilac, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        listOf("#M_Vibe", "#لحظات", "#السعودية", "#يوميات", "#ترند").forEach { tag ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(12.dp)).background(SurfaceDark).padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Tag, null, tint = Purple)
                Spacer(Modifier.width(10.dp))
                Text(tag, color = Color.White)
            }
        }
        if (query.isNotBlank()) Text("سيظهر البحث الفعلي عن الحسابات والمقاطع بعد ربط الخادم.", color = Color.Gray, fontSize = 12.sp, modifier = Modifier.padding(top = 14.dp))
    }
}

@Composable
private fun InboxScreen(modifier: Modifier = Modifier) {
    var selected by remember { mutableStateOf<String?>(null) }
    val people = listOf("سارة العتيبي", "Vibe Creator", "محمد", "يوميات")
    if (selected != null) {
        Column(modifier.fillMaxSize().background(Bg).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { selected = null }) { Icon(Icons.Default.ArrowBack, null, tint = Color.White) }
                Text(selected ?: "", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
            Spacer(Modifier.weight(1f))
            Text("المحادثات الفعلية تحتاج تسجيل الحساب وربط خدمة الرسائل.", color = Lilac, modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.weight(1f))
            var message by remember { mutableStateOf("") }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = message, onValueChange = { message = it }, modifier = Modifier.weight(1f), placeholder = { Text("اكتب رسالة") }, shape = RoundedCornerShape(24.dp))
                IconButton(onClick = { message = "" }) { Icon(Icons.Default.Send, null, tint = Purple) }
            }
        }
    } else {
        Column(modifier.fillMaxSize().background(Bg).padding(18.dp)) {
            Text("الوارد", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
            Text("الرسائل والأصدقاء", color = Lilac, fontSize = 13.sp)
            Spacer(Modifier.height(18.dp))
            people.forEachIndexed { index, name ->
                Row(Modifier.fillMaxWidth().clickable { selected = name }.padding(vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(52.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Purple, Color(0xFF3C2059)))), contentAlignment = Alignment.Center) { Text(name.take(1), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text(name, color = Color.White, fontWeight = FontWeight.Bold)
                        Text(if (index == 0) "ابدأ محادثة جديدة" else "اضغط لفتح المحادثة", color = Color.Gray, fontSize = 12.sp)
                    }
                    Icon(Icons.Default.ChevronRight, null, tint = Color.Gray)
                }
                HorizontalDivider(color = Color.White.copy(alpha = .07f))
            }
            Text("هذه قائمة عرض تجريبية؛ إرسال الرسائل بين المستخدمين يتطلب الخادم.", color = Color.Gray, fontSize = 11.sp, modifier = Modifier.padding(top = 18.dp))
        }
    }
}

@Composable
private fun CreateScreen(uri: Uri?, onChoose: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().background(Bg).padding(18.dp)) {
        Text("إنشاء منشور", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
        Text("اختر مقطعاً من جهازك لمعاينته", color = Lilac, fontSize = 13.sp)
        Spacer(Modifier.height(18.dp))
        if (uri == null) {
            Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).background(SurfaceDark).clickable { onChoose() }, contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.VideoLibrary, null, tint = Purple, modifier = Modifier.size(58.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("اختر فيديو", color = Color.White, fontWeight = FontWeight.Bold)
                    Text("من معرض الهاتف", color = Color.Gray, fontSize = 12.sp)
                }
            }
        } else {
            AndroidView(factory = { context -> VideoView(context).apply { setVideoURI(uri); setOnPreparedListener { it.isLooping = true; start() } } }, modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(20.dp)))
        }
        Spacer(Modifier.height(15.dp))
        Button(onClick = onChoose, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Purple)) { Text(if (uri == null) "اختيار فيديو" else "تغيير الفيديو") }
        Text("المعاينة والاختيار محليان. النشر العام يحتاج خدمة تخزين وحسابات.", color = Color.Gray, fontSize = 11.sp, modifier = Modifier.padding(top = 10.dp))
    }
}

@Composable
private fun ProfileScreen(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().background(Bg).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { Icon(Icons.Default.Settings, null, tint = Color.White, modifier = Modifier.clickable { }) }
        Spacer(Modifier.height(22.dp))
        Box(Modifier.size(104.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Purple, Pink))), contentAlignment = Alignment.Center) { Text("M", color = Color.White, fontSize = 46.sp, fontWeight = FontWeight.Black) }
        Spacer(Modifier.height(12.dp))
        Text("M Vibe", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("@mvibe_user", color = Lilac, fontSize = 13.sp)
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            ProfileStat("0", "يتابع")
            ProfileStat("0", "متابع")
            ProfileStat("0", "إعجاب")
        }
        Spacer(Modifier.height(18.dp))
        OutlinedButton(onClick = { }, border = androidx.compose.foundation.BorderStroke(1.dp, Purple), shape = RoundedCornerShape(12.dp)) { Text("تعديل الملف الشخصي", color = Lilac) }
        Spacer(Modifier.height(24.dp))
        HorizontalDivider(color = Color.White.copy(alpha = .1f))
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Icon(Icons.Default.GridOn, null, tint = Lilac)
            Icon(Icons.Default.FavoriteBorder, null, tint = Color.Gray)
            Icon(Icons.Default.Lock, null, tint = Color.Gray)
        }
        Spacer(Modifier.height(18.dp))
        Text("لم تنشر أي مقاطع بعد", color = Color.Gray)
        Spacer(Modifier.height(8.dp))
        Text("سجّل الدخول لاحقاً لحفظ ملفك ومحتواك على جميع أجهزتك.", color = Color.Gray, fontSize = 11.sp)
    }
}

@Composable
private fun ProfileStat(number: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(number, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Text(label, color = Color.Gray, fontSize = 12.sp)
    }
}
