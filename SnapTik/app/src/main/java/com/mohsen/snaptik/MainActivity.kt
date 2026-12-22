package com.mohsen.snaptik

import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Night = Color(0xFF100D19)
private val Panel = Color(0xFF1C1729)
private val Raised = Color(0xFF292139)
private val Violet = Color(0xFFB99AFF)
private val VioletDeep = Color(0xFF7652C8)
private val Gold = Color(0xFFE6C47A)
private val Muted = Color(0xFFAAA2B9)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SnapTikApp() }
    }
}

private enum class Tab(val label: String) {
    FRIENDS("الأصدقاء"), CHAT("الدردشة"), CAMERA("الكاميرا"), DISCOVER("استكشف"), PROFILE("ملفي")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SnapTikApp() {
    var tab by remember { mutableStateOf(Tab.CAMERA) }
    var photo by remember { mutableStateOf<Bitmap?>(null) }
    var chat by remember { mutableStateOf<String?>(null) }
    var settings by remember { mutableStateOf(false) }
    var likes by remember { mutableStateOf(setOf<Int>()) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { photo = it }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { /* Gallery picker connected; cloud media upload awaits Firebase setup. */ }
    MaterialTheme(colorScheme = darkColorScheme(primary = Violet, secondary = Gold, background = Night, surface = Panel, onBackground = Color.White, onSurface = Color.White)) {
        Scaffold(
            containerColor = Night,
            topBar = {
                Row(Modifier.fillMaxWidth().background(Night).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(Brush.linearGradient(listOf(Violet, Gold))), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Bolt, null, tint = Night)
                    }
                    Spacer(Modifier.width(9.dp))
                    Column {
                        Text("SnapTik", fontSize = 21.sp, fontWeight = FontWeight.Black)
                        Text("لحظاتك.. عالمك", color = Gold, fontSize = 9.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { tab = Tab.FRIENDS }) { Icon(Icons.Default.PersonAddAlt1, "إضافة أصدقاء") }
                    IconButton(onClick = { tab = Tab.CHAT }) { Icon(Icons.Default.ChatBubbleOutline, "الرسائل") }
                }
            },
            bottomBar = {
                NavigationBar(containerColor = Panel) {
                    Tab.values().forEach { item ->
                        NavigationBarItem(
                            selected = tab == item,
                            onClick = { tab = item; chat = null },
                            icon = { Icon(when (item) {
                                Tab.FRIENDS -> Icons.Default.PeopleAlt
                                Tab.CHAT -> Icons.Default.Forum
                                Tab.CAMERA -> Icons.Default.CameraAlt
                                Tab.DISCOVER -> Icons.Default.Explore
                                Tab.PROFILE -> Icons.Default.AccountCircle
                            }, item.label) },
                            label = { Text(item.label, fontSize = 9.sp) },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = Gold, selectedTextColor = Gold, indicatorColor = Raised, unselectedIconColor = Muted, unselectedTextColor = Muted)
                        )
                    }
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                when (tab) {
                    Tab.CAMERA -> CameraScreen(photo, { camera.launch(null) }, { gallery.launch("image/*") }, { photo = null })
                    Tab.FRIENDS -> FriendsScreen()
                    Tab.CHAT -> if (chat == null) ChatsScreen { chat = it } else ConversationScreen(chat!!, { chat = null })
                    Tab.DISCOVER -> DiscoverScreen(likes, { id -> likes = if (id in likes) likes - id else likes + id })
                    Tab.PROFILE -> ProfileScreen { settings = true }
                }
            }
        }
        if (settings) ModalBottomSheet(onDismissRequest = { settings = false }, containerColor = Panel, contentColor = Color.White) { SettingsScreen() }
    }
}

@Composable
private fun CameraScreen(photo: Bitmap?, capture: () -> Unit, gallery: () -> Unit, clear: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("التقط لحظتك", fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Icon(Icons.Default.FlashAuto, "الفلاش", tint = Gold)
            Spacer(Modifier.width(14.dp))
            Icon(Icons.Default.Cached, "تبديل الكاميرا", tint = Color.White)
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Brush.verticalGradient(listOf(Color(0xFF34264B), Night))), contentAlignment = Alignment.Center) {
            if (photo != null) {
                Image(photo.asImageBitmap(), "الصورة الملتقطة", Modifier.fillMaxSize())
                TextButton(onClick = clear, modifier = Modifier.align(Alignment.TopEnd)) { Text("إزالة", color = Color.White) }
            } else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.CameraAlt, null, tint = Violet, modifier = Modifier.size(70.dp))
                Text("كاميرتك، قصتك", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("التقط صورة وشاركها مع أصدقائك", color = Muted, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = gallery) { Icon(Icons.Default.PhotoLibrary, "المعرض", tint = Color.White) }
            Spacer(Modifier.width(25.dp))
            Box(Modifier.size(78.dp).border(4.dp, Gold, CircleShape).padding(6.dp).clip(CircleShape).background(Violet).clickable { capture() }, contentAlignment = Alignment.Center) {
                Icon(Icons.Default.CameraAlt, "التقاط صورة", tint = Night, modifier = Modifier.size(32.dp))
            }
            Spacer(Modifier.width(25.dp))
            IconButton(onClick = {}) { Icon(Icons.Default.AutoAwesome, "الفلاتر", tint = Gold) }
        }
        Text("SnapTik • عِش اللحظة", color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun FriendsScreen() {
    var search by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp)) {
        Text("الأصدقاء", fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Text("اكتشف أصدقاءك وابقَ قريباً منهم", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(), placeholder = { Text("ابحث بالاسم أو اسم المستخدم") }, leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true, shape = RoundedCornerShape(16.dp), colors = fieldColors())
        Spacer(Modifier.height(18.dp))
        Text("اقتراحات لك", fontSize = 17.sp, fontWeight = FontWeight.Bold)
        listOf("سلمان العتيبي", "فيصل القحطاني", "عبدالله الشهراني", "راكان الحربي", "تركي الغامدي").filter { it.contains(search) }.forEach { FriendRow(it) }
    }
}

@Composable
private fun FriendRow(name: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Avatar(name.take(1), 48)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) { Text(name, fontWeight = FontWeight.SemiBold); Text("@snaptik_user", color = Muted, fontSize = 11.sp) }
        OutlinedButton(onClick = {}, shape = RoundedCornerShape(12.dp)) { Icon(Icons.Default.PersonAdd, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(5.dp)); Text("إضافة") }
    }
}

@Composable
private fun ChatsScreen(open: (String) -> Unit) {
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        Text("الدردشة", fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Text("رسائلك ومكالماتك في مكان واحد", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(14.dp))
        OutlinedTextField("", {}, Modifier.fillMaxWidth(), placeholder = { Text("بحث في المحادثات") }, leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true, shape = RoundedCornerShape(16.dp), colors = fieldColors())
        listOf("سلمان", "فيصل", "عبدالله", "راكان", "تركي", "محمد").forEach { name ->
            Row(Modifier.fillMaxWidth().clickable { open(name) }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(name.take(1), 48); Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) { Text(name, fontWeight = FontWeight.SemiBold); Text("ابدأ محادثة جديدة", color = Muted, fontSize = 11.sp) }
                Icon(Icons.Default.ChevronRight, null, tint = Muted)
            }
            HorizontalDivider(color = Raised)
        }
    }
}

@Composable
private fun ConversationScreen(name: String, back: () -> Unit) {
    var message by remember { mutableStateOf("") }
    val messages = remember { mutableStateListOf<String>() }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().background(Panel).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = back) { Icon(Icons.Default.ArrowBack, null) }
            Avatar(name.take(1), 38); Spacer(Modifier.width(10.dp))
            Text(name, Modifier.weight(1f), fontWeight = FontWeight.Bold)
            IconButton(onClick = {}) { Icon(Icons.Default.Call, "اتصال", tint = Gold) }
            IconButton(onClick = {}) { Icon(Icons.Default.Videocam, "فيديو", tint = Gold) }
        }
        Column(Modifier.weight(1f).fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.Bottom) {
            Text("ابدأ محادثتك مع $name", Modifier.fillMaxWidth(), textAlign = TextAlign.Center, color = Muted, fontSize = 12.sp)
            messages.forEach { Text(it, Modifier.align(Alignment.End).padding(top = 7.dp).clip(RoundedCornerShape(15.dp)).background(VioletDeep).padding(12.dp), color = Color.White) }
        }
        Row(Modifier.fillMaxWidth().background(Panel).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {}) { Icon(Icons.Default.Add, "إرفاق", tint = Gold) }
            OutlinedTextField(message, { message = it }, Modifier.weight(1f), placeholder = { Text("اكتب رسالة...") }, singleLine = true, shape = RoundedCornerShape(22.dp), colors = fieldColors())
            IconButton(onClick = { if (message.isNotBlank()) { messages.add(message.trim()); message = "" } }) { Icon(Icons.Default.Send, "إرسال", tint = Violet) }
        }
    }
}

@Composable
private fun DiscoverScreen(likes: Set<Int>, toggleLike: (Int) -> Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 15.dp)) {
        item {
            Spacer(Modifier.height(12.dp)); Text("استكشف", fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Text("اكتشف لحظات ومحتوى المجتمع", color = Muted, fontSize = 12.sp)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("لك", "الأصدقاء", "ترند", "ضحك", "رياضة", "موسيقى")) { AssistChip(onClick = {}, label = { Text(it) }) }
            }
        }
        items((1..5).toList()) { id ->
            Column(Modifier.fillMaxWidth().padding(vertical = 10.dp).clip(RoundedCornerShape(20.dp)).background(Panel)) {
                Box(Modifier.fillMaxWidth().height(235.dp).background(Brush.linearGradient(listOf(VioletDeep, Color(0xFF342544), Night))), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.PlayCircle, null, tint = Gold, modifier = Modifier.size(62.dp))
                    Text("SnapTik", Modifier.align(Alignment.BottomStart).padding(14.dp), color = Color.White, fontWeight = FontWeight.Bold)
                }
                Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar("م", 38); Spacer(Modifier.width(9.dp))
                    Text("صانع محتوى $id", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                    IconButton(onClick = { toggleLike(id) }) { Icon(if (id in likes) Icons.Default.Favorite else Icons.Default.FavoriteBorder, "إعجاب", tint = if (id in likes) Color(0xFFFF78A6) else Color.White) }
                    IconButton(onClick = {}) { Icon(Icons.Default.ChatBubbleOutline, "تعليق") }
                    IconButton(onClick = {}) { Icon(Icons.Default.Share, "مشاركة") }
                }
            }
        }
    }
}

@Composable
private fun ProfileScreen(openSettings: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("ملفي الشخصي", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = openSettings) { Icon(Icons.Default.Settings, "الإعدادات", tint = Gold) }
        }
        Spacer(Modifier.height(25.dp)); Avatar("S", 100)
        Spacer(Modifier.height(12.dp)); Text("مستخدم SnapTik", fontSize = 21.sp, fontWeight = FontWeight.Bold)
        Text("@snaptik_user", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(22.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Stat("0", "الأصدقاء"); Stat("0", "القصص"); Stat("0", "المتابعون")
        }
        Spacer(Modifier.height(22.dp))
        OutlinedButton(onClick = {}, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) { Icon(Icons.Default.Edit, null); Spacer(Modifier.width(8.dp)); Text("تعديل الملف الشخصي") }
        Spacer(Modifier.height(20.dp)); Text("ذكرياتي", Modifier.align(Alignment.Start), fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Box(Modifier.fillMaxWidth().height(145.dp).padding(top = 10.dp).clip(RoundedCornerShape(18.dp)).background(Panel), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Default.Collections, null, tint = Gold); Text("ستظهر ذكرياتك المحفوظة هنا", color = Muted, fontSize = 12.sp) }
        }
    }
}

@Composable
private fun SettingsScreen() {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 25.dp)) {
        Text("الإعدادات", fontSize = 23.sp, fontWeight = FontWeight.Bold)
        listOf(Icons.Default.Person to "معلومات الحساب", Icons.Default.Lock to "الخصوصية والأمان", Icons.Default.Notifications to "الإشعارات", Icons.Default.Map to "إعدادات الموقع", Icons.Default.HelpOutline to "المساعدة والدعم", Icons.Default.Info to "حول SnapTik").forEach { item ->
            Row(Modifier.fillMaxWidth().clickable {}.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(item.first, null, tint = Violet); Spacer(Modifier.width(14.dp)); Text(item.second, Modifier.weight(1f)); Icon(Icons.Default.ChevronRight, null, tint = Muted)
            }
            HorizontalDivider(color = Raised)
        }
    }
}

@Composable
private fun Avatar(letter: String, size: Int) {
    Box(Modifier.size(size.dp).clip(CircleShape).background(Brush.linearGradient(listOf(VioletDeep, Color(0xFF3C2D53)))), contentAlignment = Alignment.Center) {
        Text(letter, color = Color.White, fontWeight = FontWeight.Bold, fontSize = (size / 2.5f).sp)
    }
}
@Composable
private fun Stat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) { Text(value, fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Gold); Text(label, color = Muted, fontSize = 11.sp) }
}
@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(focusedBorderColor = Violet, unfocusedBorderColor = Raised, cursorColor = Gold)
