package com.mohsen.mvibe

import android.net.Uri
import android.os.Bundle
import android.widget.VideoView
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

private val Night = Color(0xFF090811)
private val Panel = Color(0xFF171322)
private val Violet = Color(0xFF9B5CFF)
private val Lavender = Color(0xFFD8BFFF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MvibeApp() }
    }
}

@Composable
private fun MvibeApp() {
    var tab by remember { mutableStateOf("home") }
    var selectedVideo by remember { mutableStateOf<Uri?>(null) }
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { selectedVideo = it }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Night, surface = Panel, primary = Violet,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Scaffold(
            containerColor = Night,
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF100D18), contentColor = Lavender) {
                    NavigationBarItem(selected = tab == "home", onClick = { tab = "home" },
                        icon = { Icon(Icons.Default.Home, null) }, label = { Text("الرئيسية") })
                    NavigationBarItem(selected = tab == "search", onClick = { tab = "search" },
                        icon = { Icon(Icons.Default.Search, null) }, label = { Text("اكتشف") })
                    NavigationBarItem(selected = tab == "create", onClick = { picker.launch("video/*"); tab = "create" },
                        icon = { Icon(Icons.Default.Add, null) }, label = { Text("نشر") })
                    NavigationBarItem(selected = tab == "inbox", onClick = { tab = "inbox" },
                        icon = { Icon(Icons.Default.Send, null) }, label = { Text("الرسائل") })
                    NavigationBarItem(selected = tab == "profile", onClick = { tab = "profile" },
                        icon = { Icon(Icons.Default.Person, null) }, label = { Text("حسابي") })
                }
            }
        ) { padding ->
            when (tab) {
                "home" -> HomeFeed(Modifier.padding(padding))
                "search" -> SimplePage("اكتشف", "ابحث عن الفيديوهات والحسابات التي تهمك.", Modifier.padding(padding))
                "inbox" -> SimplePage("الرسائل", "ستظهر محادثاتك هنا بعد تفعيل الحسابات والخادم.", Modifier.padding(padding))
                "profile" -> ProfilePage(Modifier.padding(padding))
                "create" -> UploadPage(selectedVideo, onChoose = { picker.launch("video/*") }, Modifier.padding(padding))
            }
        }
    }
}

@Composable
private fun HomeFeed(modifier: Modifier = Modifier) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 18.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("M Vibe", color = Lavender, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
                    Text("شارك لحظتك", color = Color.Gray, fontSize = 12.sp)
                }
                Text("لك     تتابع", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }
        item { VideoPost("M Vibe Creator", "لحظات تستحق المشاركة ✨", "واجهة الفيديو جاهزة — أضف أول فيديو من زر النشر.", "1.2K") }
        item { VideoPost("Vibe Studio", "كل لحظة لها حكاية 💜", "سيتم عرض مقاطع المجتمع هنا عند ربط قاعدة البيانات.", "846") }
    }
}

@Composable
private fun VideoPost(user: String, caption: String, detail: String, likes: String) {
    var liked by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 7.dp).height(510.dp)
        .background(Brush.linearGradient(listOf(Color(0xFF24113D), Color(0xFF100D1C), Color(0xFF32165B))), RoundedCornerShape(25.dp))) {
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(74.dp).background(Violet.copy(alpha = .22f), CircleShape), contentAlignment = Alignment.Center) {
                Text("MV", color = Lavender, fontWeight = FontWeight.Black, fontSize = 27.sp)
            }
            Spacer(Modifier.height(14.dp))
            Text("M VIBE", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            Text(detail, color = Color(0xFFBEB3CE), fontSize = 12.sp)
        }
        Column(Modifier.align(Alignment.BottomStart).padding(18.dp).fillMaxWidth(.78f)) {
            Text("@$user", color = Color.White, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(5.dp))
            Text(caption, color = Color.White, fontSize = 14.sp)
        }
        Column(Modifier.align(Alignment.BottomEnd).padding(end = 14.dp, bottom = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(43.dp).background(Violet, CircleShape), contentAlignment = Alignment.Center) {
                Text("M", color = Color.White, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(20.dp))
            IconButton(onClick = { liked = !liked }) {
                Icon(Icons.Default.Favorite, null, tint = if (liked) Color(0xFFFF4D8D) else Color.White)
            }
            Text(if (liked) "أعجبك" else likes, color = Color.White, fontSize = 11.sp)
        }
    }
}

@Composable
private fun UploadPage(uri: Uri?, onChoose: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("نشر فيديو", color = Lavender, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(25.dp))
        if (uri == null) {
            Box(Modifier.fillMaxWidth().weight(1f).background(Panel, RoundedCornerShape(24.dp)).clickable { onChoose() },
                contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Add, null, tint = Violet, modifier = Modifier.size(54.dp))
                    Text("اختر فيديو من جهازك", color = Color.White)
                    Text("MP4 أو أي صيغة يدعمها جهازك", color = Color.Gray, fontSize = 12.sp)
                }
            }
        } else {
            AndroidView(factory = { ctx -> VideoView(ctx).apply { setVideoURI(uri); setOnPreparedListener { it.isLooping = true; start() } } },
                modifier = Modifier.fillMaxWidth().weight(1f).background(Color.Black, RoundedCornerShape(20.dp)))
        }
        Spacer(Modifier.height(18.dp))
        Button(onClick = onChoose, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Violet)) {
            Text(if (uri == null) "اختيار فيديو" else "تغيير الفيديو")
        }
        Text("اختيار الفيديو ومعاينته يعملان محلياً. رفعه للمجتمع يحتاج إعداد خادم التخزين.", color = Color.Gray, fontSize = 11.sp)
    }
}

@Composable
private fun ProfilePage(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(30.dp))
        Box(Modifier.size(100.dp).background(Brush.linearGradient(listOf(Violet, Color(0xFF4A1D83))), CircleShape), contentAlignment = Alignment.Center) {
            Text("M", color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.height(14.dp))
        Text("مرحباً بك في M Vibe", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        Text("ملفك الشخصي", color = Lavender)
        Spacer(Modifier.height(26.dp))
        Text("سيتم تفعيل التسجيل وتعديل الملف الشخصي بعد ربط خدمة المصادقة.", color = Color.Gray)
    }
}

@Composable
private fun SimplePage(title: String, body: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(title, color = Lavender, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Text(body, color = Color.LightGray)
    }
}
