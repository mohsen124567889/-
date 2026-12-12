package com.mohsen.msnap

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.graphics.Bitmap

private val Ink = Color(0xFF101116)
private val Panel = Color(0xFF1B1D25)
private val Accent = Color(0xFFFFD52A)
private val Muted = Color(0xFF9A9CAA)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MSnapApp() }
    }
}

private enum class Page(val label: String) {
    CHAT("الدردشة"), STORIES("القصص"), CAMERA("الكاميرا"), SPOTLIGHT("استكشف"), PROFILE("ملفي")
}

@Composable
private fun MSnapApp() {
    var page by remember { mutableStateOf(Page.CAMERA) }
    var captured by remember { mutableStateOf<Bitmap?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) {
        captured = it
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Ink, surface = Panel, primary = Accent,
        onPrimary = Ink, onBackground = Color.White, onSurface = Color.White
    )) {
        Scaffold(
            containerColor = Ink,
            topBar = {
                Row(
                    Modifier.fillMaxWidth().background(Ink).padding(horizontal = 20.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("M", color = Accent, fontSize = 27.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.width(8.dp))
                    Text("SNAP", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { page = Page.PROFILE }) { Icon(Icons.Default.Person, "الملف الشخصي", tint = Color.White) }
                    IconButton(onClick = { page = Page.CHAT }) { Icon(Icons.Default.ChatBubbleOutline, "المحادثات", tint = Color.White) }
                }
            },
            bottomBar = {
                NavigationBar(containerColor = Panel, contentColor = Color.White) {
                    val pages = listOf(Page.CHAT, Page.STORIES, Page.CAMERA, Page.SPOTLIGHT, Page.PROFILE)
                    pages.forEach { item ->
                        NavigationBarItem(
                            selected = page == item,
                            onClick = { page = item },
                            icon = {
                                Icon(
                                    when (item) {
                                        Page.CHAT -> Icons.Default.Chat
                                        Page.STORIES -> Icons.Default.AutoAwesome
                                        Page.CAMERA -> Icons.Default.CameraAlt
                                        Page.SPOTLIGHT -> Icons.Default.PlayCircle
                                        Page.PROFILE -> Icons.Default.Person
                                    }, contentDescription = item.label
                                )
                            },
                            label = { Text(item.label, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Accent, selectedTextColor = Accent,
                                indicatorColor = Color(0xFF35302A), unselectedIconColor = Muted,
                                unselectedTextColor = Muted
                            )
                        )
                    }
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                when (page) {
                    Page.CAMERA -> CameraPage(captured, onCapture = { camera.launch(null) }, onClear = { captured = null })
                    Page.CHAT -> EmptyFeaturePage("الدردشة", "محادثاتك مع الأصدقاء ستظهر هنا", Icons.Default.Forum)
                    Page.STORIES -> StoriesPage()
                    Page.SPOTLIGHT -> EmptyFeaturePage("استكشف", "مقاطع وأفكار من مجتمع M Snap", Icons.Default.PlayCircle)
                    Page.PROFILE -> EmptyFeaturePage("ملفي الشخصي", "ملفك وصورتك وأصدقاؤك", Icons.Default.AccountCircle)
                }
            }
        }
    }
}

@Composable
private fun CameraPage(bitmap: Bitmap?, onCapture: () -> Unit, onClear: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("التقط لحظتك", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Icon(Icons.Default.FlashAuto, "الفلاش", tint = Accent)
        }
        Spacer(Modifier.height(16.dp))
        Box(
            Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(Color(0xFF252832)),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                androidx.compose.foundation.Image(bitmap.asImageBitmap(), "الصورة الملتقطة", Modifier.fillMaxSize())
                TextButton(onClick = onClear, modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)) {
                    Text("إزالة الصورة", color = Color.White)
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.CameraAlt, null, tint = Muted, modifier = Modifier.size(64.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("الكاميرا جاهزة", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("اضغط الزر لالتقاط صورة", color = Muted, fontSize = 13.sp)
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            IconButton(onClick = {}) { Icon(Icons.Default.Image, "المعرض", tint = Color.White) }
            Spacer(Modifier.width(22.dp))
            Box(
                Modifier.size(76.dp).clip(CircleShape).background(Accent).clickable { onCapture() },
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Default.CameraAlt, "التقاط صورة", tint = Ink, modifier = Modifier.size(34.dp)) }
            Spacer(Modifier.width(22.dp))
            IconButton(onClick = {}) { Icon(Icons.Default.Cached, "تبديل الكاميرا", tint = Color.White) }
        }
        Spacer(Modifier.height(10.dp))
        Text("M Snap • لحظاتك أقرب", color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun StoriesPage() {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text("القصص", fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(58.dp).clip(CircleShape).background(Accent), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Add, null, tint = Ink, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text("قصتي", fontWeight = FontWeight.Bold)
                Text("أضف صورة أو فيديو إلى قصتك", color = Muted, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(24.dp))
        Text("أصدقاءك", color = Muted, fontSize = 13.sp)
        Spacer(Modifier.height(12.dp))
        Text("ستظهر قصص الأصدقاء هنا بعد تسجيل الدخول وإضافتهم.", color = Muted, lineHeight = 22.sp)
    }
}

@Composable
private fun EmptyFeaturePage(title: String, description: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Column(
        Modifier.fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(Modifier.size(92.dp).clip(RoundedCornerShape(28.dp)).background(Panel), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Accent, modifier = Modifier.size(42.dp))
        }
        Spacer(Modifier.height(20.dp))
        Text(title, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(description, color = Muted, textAlign = TextAlign.Center)
    }
}
