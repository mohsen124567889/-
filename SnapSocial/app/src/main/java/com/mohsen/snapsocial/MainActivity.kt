package com.mohsen.snapsocial

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF101014)
private val Panel = Color(0xFF1B1B21)
private val SnapYellow = Color(0xFFFFFC00)
private val Muted = Color(0xFFAAAAB4)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SnapSocialApp() }
    }
}

private enum class Destination(val label: String) {
    CHAT("الدردشة"), CAMERA("الكاميرا"), STORIES("القصص"), PROFILE("ملفي")
}

@Composable
private fun SnapSocialApp() {
    var selected by remember { mutableStateOf(Destination.CAMERA) }
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = SnapYellow,
            onPrimary = Ink,
            secondary = SnapYellow,
            background = Ink,
            surface = Panel,
            onSurface = Color.White
        )
    ) {
        Scaffold(
            containerColor = Ink,
            topBar = {
                Row(
                    Modifier.fillMaxWidth().background(Ink).padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(SnapYellow),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Default.CameraAlt, null, tint = Ink) }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Snap Social", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color.White)
                        Text("شارك لحظاتك", fontSize = 11.sp, color = Muted)
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { selected = Destination.CHAT }) {
                        Icon(Icons.Default.ChatBubbleOutline, "المحادثات", tint = Color.White)
                    }
                    IconButton(onClick = { selected = Destination.PROFILE }) {
                        Icon(Icons.Default.AccountCircle, "الملف الشخصي", tint = Color.White)
                    }
                }
            },
            bottomBar = {
                NavigationBar(containerColor = Panel, contentColor = Color.White) {
                    Destination.values().forEach { destination ->
                        NavigationBarItem(
                            selected = selected == destination,
                            onClick = { selected = destination },
                            icon = {
                                Icon(
                                    when (destination) {
                                        Destination.CHAT -> Icons.Default.Forum
                                        Destination.CAMERA -> Icons.Default.CameraAlt
                                        Destination.STORIES -> Icons.Default.AutoAwesome
                                        Destination.PROFILE -> Icons.Default.Person
                                    },
                                    contentDescription = destination.label
                                )
                            },
                            label = { Text(destination.label, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = SnapYellow,
                                selectedTextColor = SnapYellow,
                                indicatorColor = Color(0xFF35351C),
                                unselectedIconColor = Muted,
                                unselectedTextColor = Muted
                            )
                        )
                    }
                }
            }
        ) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    Modifier.size(104.dp).clip(CircleShape).background(Panel),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        when (selected) {
                            Destination.CHAT -> Icons.Default.Forum
                            Destination.CAMERA -> Icons.Default.CameraAlt
                            Destination.STORIES -> Icons.Default.AutoAwesome
                            Destination.PROFILE -> Icons.Default.Person
                        },
                        null,
                        tint = SnapYellow,
                        modifier = Modifier.size(48.dp)
                    )
                }
                Spacer(Modifier.height(22.dp))
                Text(selected.label, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Spacer(Modifier.height(8.dp))
                Text(
                    "تم تأسيس واجهة Android الأصلية. سيتم ربط هذه الشاشة بالخدمات الحقيقية في مراحل التنفيذ التالية.",
                    color = Muted,
                    textAlign = TextAlign.Center,
                    fontSize = 14.sp,
                    lineHeight = 22.sp
                )
            }
        }
    }
}
