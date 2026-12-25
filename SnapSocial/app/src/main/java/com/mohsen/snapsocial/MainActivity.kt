package com.mohsen.snapsocial

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth

private val Ink = Color(0xFF09090D)
private val Panel = Color(0xFF19191F)
private val Panel2 = Color(0xFF24242C)
private val SnapYellow = Color(0xFFFFE500)
private val Violet = Color(0xFF8128F5)
private val Muted = Color(0xFFA5A5B1)
private val White = Color(0xFFF8F8FC)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SnapSocialApp() }
    }
}

private enum class Destination(val label: String, val icon: ImageVector) {
    CHAT("الدردشات", Icons.Default.ChatBubbleOutline),
    FRIENDS("الأصدقاء", Icons.Default.PeopleAlt),
    GROUPS("المجموعات", Icons.Default.Groups),
    EXPLORE("استكشاف", Icons.Default.Explore),
    MORE("المزيد", Icons.Default.GridView),
    CAMERA("الكاميرا", Icons.Default.CameraAlt),
    STORIES("القصص", Icons.Default.AutoAwesome),
    PROFILE("ملفي", Icons.Default.Person),
    SETTINGS("الإعدادات", Icons.Default.Settings)
}

@Composable
private fun SnapSocialApp() {
    val context = LocalContext.current
    val auth = remember { if (FirebaseApp.getApps(context).isNotEmpty()) FirebaseAuth.getInstance() else null }
    var user by remember { mutableStateOf(auth?.currentUser?.takeIf { it.isEmailVerified }) }
    var selected by remember { mutableStateOf(Destination.CHAT) }
    var notice by remember { mutableStateOf("") }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = SnapYellow, onPrimary = Ink, secondary = Violet,
        background = Ink, surface = Panel, onSurface = White
    )) {
        if (user == null) {
            AuthScreen(
                configured = auth != null, notice = notice,
                onLogin = { email, password ->
                    if (auth == null) notice = "يلزم إعداد Firebase Android الصحيح أولاً."
                    else auth.signInWithEmailAndPassword(email.trim(), password).addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            val current = auth.currentUser
                            if (current?.isEmailVerified == true) { user = current; notice = "" }
                            else { current?.sendEmailVerification(); auth.signOut(); notice = "تحقق من بريدك الإلكتروني ثم سجّل الدخول." }
                        } else notice = task.exception?.localizedMessage ?: "تعذر تسجيل الدخول."
                    }
                },
                onRegister = { name, email, password ->
                    if (auth == null) notice = "يلزم إعداد Firebase Android الصحيح أولاً."
                    else auth.createUserWithEmailAndPassword(email.trim(), password).addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            val current = auth.currentUser
                            current?.updateProfile(com.google.firebase.auth.UserProfileChangeRequest.Builder().setDisplayName(name.trim()).build())
                                ?.addOnCompleteListener {
                                    current?.sendEmailVerification(); auth.signOut()
                                    notice = "أرسلنا رابط التحقق إلى بريدك. افتحه ثم سجّل الدخول."
                                }
                        } else notice = task.exception?.localizedMessage ?: "تعذر إنشاء الحساب."
                    }
                },
                onReset = { email ->
                    if (auth == null) notice = "إعداد Firebase غير مكتمل."
                    else if (email.isBlank()) notice = "اكتب بريدك الإلكتروني أولاً."
                    else auth.sendPasswordResetEmail(email.trim()).addOnCompleteListener { task ->
                        notice = if (task.isSuccessful) "تم إرسال رابط استعادة كلمة المرور."
                        else task.exception?.localizedMessage ?: "تعذر إرسال الرابط."
                    }
                }
            )
        } else {
            MainShell(
                selected = selected, displayName = user?.displayName ?: user?.email.orEmpty(),
                email = user?.email.orEmpty(), onSelect = { selected = it },
                onSignOut = { auth?.signOut(); user = null; selected = Destination.CHAT }
            )
        }
    }
}

@Composable
private fun AuthScreen(
    configured: Boolean, notice: String,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String, String) -> Unit,
    onReset: (String) -> Unit
) {
    var create by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    Box(Modifier.fillMaxSize().background(Ink).padding(24.dp), contentAlignment = Alignment.Center) {
        Column(Modifier.fillMaxWidth().widthIn(max = 440.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BrandMark(76)
            Spacer(Modifier.height(18.dp))
            Text("Snap Social", color = White, fontSize = 29.sp, fontWeight = FontWeight.Black)
            Text("لحظاتك، أصدقاؤك، عالمك", color = Muted, fontSize = 13.sp)
            Spacer(Modifier.height(30.dp))
            Text(if (create) "إنشاء حساب جديد" else "أهلاً بعودتك", color = White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(18.dp))
            if (create) AuthField(name, { name = it }, "الاسم الظاهر", Icons.Default.Person)
            AuthField(email, { email = it }, "البريد الإلكتروني", Icons.Default.Email, KeyboardType.Email)
            AuthField(password, { password = it }, "كلمة المرور", Icons.Default.Lock, password = true)
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    if (email.isBlank() || password.length < 6 || (create && name.isBlank())) return@Button
                    if (create) onRegister(name, email, password) else onLogin(email, password)
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SnapYellow, contentColor = Ink),
                shape = RoundedCornerShape(16.dp)
            ) { Text(if (create) "إنشاء الحساب" else "تسجيل الدخول", fontWeight = FontWeight.Bold) }
            if (!create) TextButton(onClick = { onReset(email) }) { Text("نسيت كلمة المرور؟", color = SnapYellow) }
            TextButton(onClick = { create = !create }) {
                Text(if (create) "لديك حساب؟ تسجيل الدخول" else "ليس لديك حساب؟ إنشاء حساب", color = White)
            }
            if (notice.isNotBlank()) Text(notice, color = SnapYellow, textAlign = TextAlign.Center, fontSize = 13.sp)
            if (!configured) Text("يلزم ملف Firebase Android الصحيح لتفعيل الحسابات.", color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun BrandMark(size: Int) {
    Box(Modifier.size(size.dp).clip(RoundedCornerShape((size * .32f).dp)).background(SnapYellow), contentAlignment = Alignment.Center) {
        Icon(Icons.Default.CameraAlt, null, tint = Ink, modifier = Modifier.size((size * .48f).dp))
    }
}

@Composable
private fun AuthField(value: String, onValueChange: (String) -> Unit, label: String,
    icon: ImageVector, keyboard: KeyboardType = KeyboardType.Text, password: Boolean = false) {
    OutlinedTextField(
        value = value, onValueChange = onValueChange, label = { Text(label) },
        leadingIcon = { Icon(icon, null, tint = Muted) },
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp), singleLine = true,
        visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard), shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = SnapYellow, unfocusedBorderColor = Color(0xFF45454E),
            focusedLabelColor = SnapYellow, unfocusedLabelColor = Muted,
            focusedTextColor = White, unfocusedTextColor = White, cursorColor = SnapYellow
        )
    )
}

@Composable
private fun MainShell(selected: Destination, displayName: String, email: String,
    onSelect: (Destination) -> Unit, onSignOut: () -> Unit) {
    Scaffold(
        containerColor = Ink,
        topBar = {
            Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 12.dp, top = 10.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(Panel2), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Person, null, tint = SnapYellow)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(if (selected == Destination.CHAT) "الدردشات" else selected.label,
                        color = White, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Snap Social", color = Muted, fontSize = 11.sp)
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { onSelect(Destination.CAMERA) }) {
                    Icon(Icons.Default.CameraAlt, "فتح الكاميرا", tint = SnapYellow)
                }
                IconButton(onClick = { onSelect(Destination.SETTINGS) }) {
                    Icon(Icons.Default.Settings, "الإعدادات", tint = White)
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF111116), tonalElevation = 0.dp) {
                listOf(Destination.CHAT, Destination.FRIENDS, Destination.EXPLORE, Destination.GROUPS, Destination.MORE).forEach { dest ->
                    NavigationBarItem(
                        selected = selected == dest || (selected == Destination.PROFILE && dest == Destination.MORE) ||
                            (selected == Destination.SETTINGS && dest == Destination.MORE),
                        onClick = { onSelect(dest) },
                        icon = { Icon(dest.icon, contentDescription = dest.label) },
                        label = { Text(dest.label, fontSize = 10.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = SnapYellow, selectedTextColor = SnapYellow,
                            indicatorColor = Color(0xFF373018), unselectedIconColor = Muted,
                            unselectedTextColor = Muted
                        )
                    )
                }
            }
        },
        floatingActionButton = {
            if (selected == Destination.CHAT) {
                FloatingActionButton(onClick = { onSelect(Destination.CAMERA) },
                    containerColor = SnapYellow, contentColor = Ink, shape = CircleShape) {
                    Icon(Icons.Default.Edit, "التقاط لحظة أو بدء محادثة")
                }
            }
        }
    ) { padding ->
        when (selected) {
            Destination.CHAT -> ChatHome(padding, onCamera = { onSelect(Destination.CAMERA) })
            Destination.FRIENDS -> FriendsPage(padding)
            Destination.GROUPS -> GroupsPage(padding)
            Destination.EXPLORE -> ExplorePage(padding)
            Destination.MORE -> MorePage(padding, displayName, onSelect, onSignOut)
            Destination.CAMERA -> CameraScreen(Modifier.fillMaxSize().padding(padding))
            Destination.PROFILE -> ProfilePage(padding, displayName, email, onSignOut)
            Destination.SETTINGS -> SettingsPage(padding, onBack = { onSelect(Destination.MORE) })
            Destination.STORIES -> StoriesPage(padding)
        }
    }
}

@Composable
private fun ChatHome(padding: PaddingValues, onCamera: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
        SearchBarField("ابحث عن أصدقائك أو محادثاتك")
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("القصص", color = White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.weight(1f))
            Text("عرض الكل", color = SnapYellow, fontSize = 12.sp)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StoryBubble("قصتي", true)
            StoryBubble("أضف قصة", false)
            StoryBubble("الأصدقاء", false)
        }
        Spacer(Modifier.height(22.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("الرسائل", color = White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(Modifier.weight(1f))
            Icon(Icons.Default.Tune, null, tint = Muted)
        }
        Spacer(Modifier.height(12.dp))
        EmptyPanel(
            icon = Icons.Default.Forum,
            title = "ابدأ محادثتك الأولى",
            body = "عندما تبدأ محادثة مع صديق، ستظهر رسائلك هنا.",
            action = "افتح الكاميرا وشارك لحظتك",
            onClick = onCamera
        )
        Spacer(Modifier.height(12.dp))
        Text("محادثاتك ورسائلك ستظهر هنا بعد ربط خدمة المراسلة.", color = Muted,
            fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun StoryBubble(label: String, add: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(66.dp)) {
        Box(Modifier.size(58.dp).clip(CircleShape).background(if (add) Panel2 else Violet.copy(alpha = .45f))
            .then(if (add) Modifier else Modifier.padding(2.dp).background(SnapYellow, CircleShape).padding(2.dp)),
            contentAlignment = Alignment.Center) {
            Icon(if (add) Icons.Default.Add else Icons.Default.Person, null,
                tint = if (add) SnapYellow else White, modifier = Modifier.size(27.dp))
        }
        Spacer(Modifier.height(5.dp))
        Text(label, color = White, fontSize = 10.sp, maxLines = 1)
    }
}

@Composable
private fun SearchBarField(hint: String) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Panel2).padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Search, null, tint = Muted)
        Spacer(Modifier.width(9.dp))
        Text(hint, color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun EmptyPanel(icon: ImageVector, title: String, body: String, action: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Panel).padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(82.dp).clip(CircleShape).background(Panel2), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = SnapYellow, modifier = Modifier.size(38.dp))
        }
        Spacer(Modifier.height(15.dp))
        Text(title, color = White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(7.dp))
        Text(body, color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center, lineHeight = 19.sp)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onClick, colors = ButtonDefaults.buttonColors(containerColor = Violet),
            shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
            Text(action, color = White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun FriendsPage(padding: PaddingValues) {
    Column(Modifier.fillMaxSize().padding(padding).padding(18.dp)) {
        SearchBarField("ابحث عن الأصدقاء")
        Spacer(Modifier.height(20.dp))
        EmptyPanel(Icons.Default.PeopleAlt, "مساحتك للأصدقاء", "ستظهر طلبات الصداقة والأصدقاء والاقتراحات هنا عند تفعيل خدمة الأصدقاء.", "قريباً", onClick = {})
    }
}

@Composable
private fun GroupsPage(padding: PaddingValues) {
    Column(Modifier.fillMaxSize().padding(padding).padding(18.dp)) {
        EmptyPanel(Icons.Default.Groups, "مجموعاتك في مكان واحد", "أنشئ مجموعات وتواصل مع أصدقائك بعد تفعيل خدمة المجموعات.", "إنشاء مجموعة — غير متاح بعد", onClick = {})
    }
}

private data class ExplorePost(
    val creator: String,
    val handle: String,
    val caption: String,
    val category: String,
    val icon: ImageVector
)

@Composable
private fun ExplorePage(padding: PaddingValues) {
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("الكل") }
    val posts = remember {
        listOf(
            ExplorePost("يوميات مصور", "@lens.daily", "لحظة هدوء بين الغيوم والجبال ✨", "صور", Icons.Default.Landscape),
            ExplorePost("عالم التقنية", "@tech.world", "أفكار بسيطة تصنع فرقاً كبيراً في يومك.", "تقنية", Icons.Default.Devices),
            ExplorePost("مساحة إبداع", "@creative.space", "شارك موهبتك ولا تنتظر الوقت المثالي.", "إبداع", Icons.Default.Brush),
            ExplorePost("رحّال", "@travel.with.me", "اكتشف أماكن جديدة واصنع ذكريات جميلة.", "سفر", Icons.Default.Explore)
        )
    }
    val categories = listOf("الكل", "صور", "تقنية", "إبداع", "سفر")
    LazyColumn(
        Modifier.fillMaxSize().padding(padding).padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("اكتشف الجديد", color = White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            Text("محتوى وأفكار من مجتمع Snap Social", color = Muted, fontSize = 12.sp)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text("ابحث عن محتوى أو حساب", color = Muted) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = Muted) },
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Violet, unfocusedBorderColor = Panel2,
                    focusedTextColor = White, unfocusedTextColor = White,
                    cursorColor = SnapYellow
                )
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                categories.forEach { item ->
                    FilterChip(
                        selected = category == item,
                        onClick = { category = item },
                        label = { Text(item, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SnapYellow,
                            selectedLabelColor = Ink,
                            labelColor = White
                        )
                    )
                }
            }
            Text("منشورات مقترحة", color = White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
        items(posts.filter {
            (category == "الكل" || it.category == category) &&
                (query.isBlank() || it.creator.contains(query, true) || it.caption.contains(query, true) || it.handle.contains(query, true))
        }) { post ->
            ExplorePostCard(post)
        }
        item {
            Text(
                "المحتوى الظاهر حالياً أمثلة داخل التطبيق. ستظهر منشورات المجتمع الحقيقية بعد ربط خدمة النشر والاستكشاف.",
                color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun ExplorePostCard(post: ExplorePost) {
    var liked by remember { mutableStateOf(false) }
    var following by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }
    var showComments by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    val comments = remember { mutableStateListOf<String>() }

    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Panel).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(CircleShape).background(Violet.copy(alpha = .35f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Person, null, tint = White)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(post.creator, color = White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(post.handle, color = Muted, fontSize = 10.sp)
            }
            TextButton(onClick = { following = !following }) {
                Text(if (following) "تتابعه" else "متابعة", color = if (following) SnapYellow else Violet, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(17.dp))
                .background(Color(0xFF241743)),
            contentAlignment = Alignment.Center
        ) {
            Icon(post.icon, null, tint = SnapYellow, modifier = Modifier.size(72.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(post.caption, color = White, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { liked = !liked }) {
                Icon(if (liked) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null,
                    tint = if (liked) Color(0xFFFF4F75) else Muted)
                Spacer(Modifier.width(4.dp))
                Text(if (liked) "أعجبك" else "إعجاب", color = if (liked) Color(0xFFFF4F75) else Muted, fontSize = 11.sp)
            }
            TextButton(onClick = { showComments = true }) {
                Icon(Icons.Default.ModeComment, null, tint = Muted)
                Spacer(Modifier.width(4.dp))
                Text("تعليق ${comments.size}", color = Muted, fontSize = 11.sp)
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { saved = !saved }) {
                Icon(if (saved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, null,
                    tint = if (saved) SnapYellow else Muted)
            }
            IconButton(onClick = {}) { Icon(Icons.Default.Share, null, tint = Muted) }
        }
    }

    if (showComments) {
        AlertDialog(
            onDismissRequest = { showComments = false },
            containerColor = Panel2,
            title = { Text("التعليقات", color = White) },
            text = {
                Column {
                    if (comments.isEmpty()) Text("لا توجد تعليقات بعد. كن أول من يعلّق.", color = Muted, fontSize = 12.sp)
                    else comments.forEach { Text(it, color = White, modifier = Modifier.padding(vertical = 4.dp)) }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = draft, onValueChange = { draft = it },
                        placeholder = { Text("اكتب تعليقك") }, singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (draft.isNotBlank()) { comments.add(draft.trim()); draft = "" }
                    showComments = false
                }) { Text("نشر", color = SnapYellow) }
            },
            dismissButton = { TextButton(onClick = { showComments = false }) { Text("إغلاق", color = Muted) } }
        )
    }
}

@Composable
private fun StoriesPage(padding: PaddingValues) {
    Column(Modifier.fillMaxSize().padding(padding).padding(18.dp)) {
        EmptyPanel(Icons.Default.AutoAwesome, "شارك يومك", "نشر القصص ومشاهدتها يحتاج إلى خدمة القصص والتخزين الخلفي.", "التقط صورة", onClick = {})
    }
}

@Composable
private fun ProfilePage(padding: PaddingValues, displayName: String, email: String, onSignOut: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(padding).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            IconButton(onClick = {}) { Icon(Icons.Default.Settings, "الإعدادات", tint = SnapYellow) }
        }
        Box(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(22.dp))
            .background(Violet.copy(alpha = .38f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.AutoAwesome, null, tint = SnapYellow, modifier = Modifier.size(72.dp))
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.size(92.dp).clip(CircleShape).background(SnapYellow), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Person, null, tint = Ink, modifier = Modifier.size(48.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(displayName, color = White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Text(email, color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(22.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCard("الأصدقاء", "—", Modifier.weight(1f))
            StatCard("القصص", "—", Modifier.weight(1f))
            StatCard("الذكريات", "—", Modifier.weight(1f))
        }
        Spacer(Modifier.height(22.dp))
        ActionRow(Icons.Default.Edit, "تعديل الملف الشخصي", "الاسم والصورة")
        ActionRow(Icons.Default.Lock, "الخصوصية والأمان", "إدارة إعدادات حسابك")
        Spacer(Modifier.weight(1f))
        OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, Color(0xFF8A3030))) {
            Icon(Icons.Default.Logout, null, tint = Color(0xFFFF6464))
            Spacer(Modifier.width(8.dp))
            Text("تسجيل الخروج", color = Color(0xFFFF6464))
        }
    }
}

@Composable
private fun StatCard(title: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(Panel).padding(13.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = SnapYellow, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Text(title, color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun MorePage(padding: PaddingValues, displayName: String, onSelect: (Destination) -> Unit, onSignOut: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Panel).clickable { onSelect(Destination.PROFILE) }.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(54.dp).clip(CircleShape).background(SnapYellow), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Person, null, tint = Ink, modifier = Modifier.size(30.dp))
                    }
                    Spacer(Modifier.width(13.dp))
                    Column {
                        Text(displayName, color = White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("عرض الملف الشخصي", color = Muted, fontSize = 11.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.Default.ChevronLeft, null, tint = Muted)
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        item { MoreRow(Icons.Default.Person, "الملف الشخصي") { onSelect(Destination.PROFILE) } }
        item { MoreRow(Icons.Default.AutoAwesome, "القصص") { onSelect(Destination.STORIES) } }
        item { MoreRow(Icons.Default.Settings, "الإعدادات") { onSelect(Destination.SETTINGS) } }
        item { MoreRow(Icons.Default.Folder, "الذكريات والملفات", false) {} }
        item { MoreRow(Icons.Default.HeadsetMic, "الدعم والمساعدة", false) {} }
        item {
            OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, Color(0xFF813333))) {
                Text("تسجيل الخروج", color = Color(0xFFFF6868))
            }
        }
    }
}

@Composable
private fun MoreRow(icon: ImageVector, title: String, enabled: Boolean = true, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Panel).clickable(enabled = enabled, onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = SnapYellow)
        Spacer(Modifier.width(13.dp))
        Text(title, color = White, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Icon(Icons.Default.ChevronLeft, null, tint = Muted)
    }
}

@Composable
private fun ActionRow(icon: ImageVector, title: String, subtitle: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = SnapYellow)
        Spacer(Modifier.width(13.dp))
        Column {
            Text(title, color = White, fontSize = 14.sp)
            Text(subtitle, color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun SettingsPage(padding: PaddingValues, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "رجوع", tint = White) }
            Text("الإعدادات", color = White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        }
        Spacer(Modifier.height(10.dp))
        listOf(
            Triple(Icons.Default.Security, "الخصوصية والأمان", "إدارة من يمكنه التواصل معك"),
            Triple(Icons.Default.Notifications, "الإشعارات", "تنبيهات التطبيق"),
            Triple(Icons.Default.DarkMode, "المظهر", "الوضع الداكن"),
            Triple(Icons.Default.Language, "اللغة", "العربية"),
            Triple(Icons.Default.Storage, "البيانات والتخزين", "إدارة مساحة التطبيق"),
            Triple(Icons.Default.Info, "حول التطبيق", "Snap Social")
        ).forEach { (icon, title, subtitle) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(15.dp)).background(Panel).padding(15.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = SnapYellow)
                Spacer(Modifier.width(13.dp))
                Column {
                    Text(title, color = White, fontSize = 14.sp)
                    Text(subtitle, color = Muted, fontSize = 11.sp)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("بعض عناصر الإعدادات واجهات تنظيمية، وسيتم تفعيلها عند اكتمال خدماتها.", color = Muted, fontSize = 11.sp)
    }
}
