package com.mohsen.snapsocial

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth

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
    val context = LocalContext.current
    val auth = remember {
        if (FirebaseApp.getApps(context).isNotEmpty()) FirebaseAuth.getInstance() else null
    }
    var user by remember { mutableStateOf(auth?.currentUser?.takeIf { it.isEmailVerified }) }
    var selected by remember { mutableStateOf(Destination.CAMERA) }
    var notice by remember { mutableStateOf("") }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = SnapYellow, onPrimary = Ink, secondary = SnapYellow,
        background = Ink, surface = Panel, onSurface = Color.White
    )) {
        if (user == null) {
            AuthScreen(
                configured = auth != null,
                notice = notice,
                onLogin = { email, password ->
                    if (auth == null) notice = "يلزم إضافة google-services.json الخاص بمشروع Firebase أولاً."
                    else auth.signInWithEmailAndPassword(email.trim(), password)
                        .addOnCompleteListener { task ->
                            if (task.isSuccessful) {
                                val current = auth.currentUser
                                if (current?.isEmailVerified == true) {
                                    user = current
                                    notice = ""
                                } else {
                                    current?.sendEmailVerification()
                                    auth.signOut()
                                    notice = "تحقق من بريدك الإلكتروني ثم سجّل الدخول."
                                }
                            } else notice = task.exception?.localizedMessage ?: "تعذر تسجيل الدخول."
                        }
                },
                onRegister = { name, email, password ->
                    if (auth == null) notice = "يلزم إضافة google-services.json الخاص بمشروع Firebase أولاً."
                    else auth.createUserWithEmailAndPassword(email.trim(), password)
                        .addOnCompleteListener { task ->
                            if (task.isSuccessful) {
                                val current = auth.currentUser
                                current?.updateProfile(
                                    com.google.firebase.auth.UserProfileChangeRequest.Builder()
                                        .setDisplayName(name.trim()).build()
                                )?.addOnCompleteListener {
                                    current?.sendEmailVerification()
                                    auth.signOut()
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
                selected = selected,
                displayName = user?.displayName ?: user?.email.orEmpty(),
                onSelect = { selected = it },
                onSignOut = {
                    auth?.signOut()
                    user = null
                    selected = Destination.CAMERA
                }
            )
        }
    }
}

@Composable
private fun AuthScreen(
    configured: Boolean,
    notice: String,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String, String) -> Unit,
    onReset: (String) -> Unit
) {
    var create by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    Box(Modifier.fillMaxSize().background(Ink).padding(24.dp), contentAlignment = Alignment.Center) {
        Column(
            Modifier.fillMaxWidth().widthIn(max = 440.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(Modifier.size(76.dp).clip(RoundedCornerShape(24.dp)).background(SnapYellow),
                contentAlignment = Alignment.Center) {
                Icon(Icons.Default.CameraAlt, null, tint = Ink, modifier = Modifier.size(38.dp))
            }
            Spacer(Modifier.height(18.dp))
            Text("Snap Social", color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.Black)
            Text("لحظاتك، أصدقاؤك، عالمك", color = Muted, fontSize = 13.sp)
            Spacer(Modifier.height(30.dp))
            Text(if (create) "إنشاء حساب جديد" else "أهلاً بعودتك", color = Color.White,
                fontSize = 22.sp, fontWeight = FontWeight.Bold)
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
            ) {
                Text(if (create) "إنشاء الحساب" else "تسجيل الدخول", fontWeight = FontWeight.Bold)
            }
            if (!create) TextButton(onClick = { onReset(email) }) {
                Text("نسيت كلمة المرور؟", color = SnapYellow)
            }
            TextButton(onClick = { create = !create }) {
                Text(if (create) "لديك حساب؟ تسجيل الدخول" else "ليس لديك حساب؟ إنشاء حساب", color = Color.White)
            }
            if (notice.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(notice, color = SnapYellow, textAlign = TextAlign.Center, fontSize = 13.sp)
            }
            if (!configured) {
                Spacer(Modifier.height(14.dp))
                Text("التطبيق جاهز للربط، ويلزم ملف Firebase Android الصحيح لتفعيل الحسابات.",
                    color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center, lineHeight = 17.sp)
            }
        }
    }
}

@Composable
private fun AuthField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    keyboard: KeyboardType = KeyboardType.Text,
    password: Boolean = false
) {
    OutlinedTextField(
        value = value, onValueChange = onValueChange, label = { Text(label) },
        leadingIcon = { Icon(icon, null, tint = Muted) },
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        singleLine = true,
        visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = SnapYellow, unfocusedBorderColor = Color(0xFF45454E),
            focusedLabelColor = SnapYellow, unfocusedLabelColor = Muted,
            focusedTextColor = Color.White, unfocusedTextColor = Color.White,
            cursorColor = SnapYellow
        )
    )
}

@Composable
private fun MainShell(
    selected: Destination,
    displayName: String,
    onSelect: (Destination) -> Unit,
    onSignOut: () -> Unit
) {
    Scaffold(
        containerColor = Ink,
        topBar = {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(SnapYellow),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.CameraAlt, null, tint = Ink)
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Snap Social", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Text("شارك لحظاتك", color = Muted, fontSize = 11.sp)
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { onSelect(Destination.CHAT) }) {
                    Icon(Icons.Default.ChatBubbleOutline, "المحادثات", tint = Color.White)
                }
                IconButton(onClick = { onSelect(Destination.PROFILE) }) {
                    Icon(Icons.Default.AccountCircle, "الملف الشخصي", tint = Color.White)
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = Panel) {
                Destination.values().forEach { destination ->
                    NavigationBarItem(
                        selected = selected == destination,
                        onClick = { onSelect(destination) },
                        icon = {
                            Icon(when (destination) {
                                Destination.CHAT -> Icons.Default.Forum
                                Destination.CAMERA -> Icons.Default.CameraAlt
                                Destination.STORIES -> Icons.Default.AutoAwesome
                                Destination.PROFILE -> Icons.Default.Person
                            }, contentDescription = destination.label)
                        },
                        label = { Text(destination.label, fontSize = 10.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = SnapYellow, selectedTextColor = SnapYellow,
                            indicatorColor = Color(0xFF35351C), unselectedIconColor = Muted,
                            unselectedTextColor = Muted
                        )
                    )
                }
            }
        }
    ) { padding ->
        when (selected) {
            Destination.CHAT -> EmptyFeatureScreen(
                "الدردشات", "ستظهر هنا محادثاتك بعد ربط خدمة الرسائل الآمنة.",
                Icons.Default.Forum, padding
            )
            Destination.CAMERA -> EmptyFeatureScreen(
                "التقط لحظتك", "واجهة الكاميرا قيد ربط صلاحيات التصوير والعدسات.",
                Icons.Default.CameraAlt, padding
            )
            Destination.STORIES -> EmptyFeatureScreen(
                "القصص", "انشر لحظاتك وشاهد قصص أصدقائك بعد تفعيل خدمة القصص.",
                Icons.Default.AutoAwesome, padding
            )
            Destination.PROFILE -> Column(
                Modifier.fillMaxSize().padding(padding).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(Modifier.size(92.dp).clip(CircleShape).background(Panel),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Person, null, tint = SnapYellow, modifier = Modifier.size(48.dp))
                }
                Spacer(Modifier.height(16.dp))
                Text(displayName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Text("حساب Snap Social", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(24.dp))
                OutlinedButton(onClick = onSignOut, border = androidx.compose.foundation.BorderStroke(1.dp, SnapYellow)) {
                    Icon(Icons.Default.Logout, null, tint = SnapYellow)
                    Spacer(Modifier.width(8.dp))
                    Text("تسجيل الخروج", color = SnapYellow)
                }
            }
        }
    }
}

@Composable
private fun EmptyFeatureScreen(
    title: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    padding: PaddingValues
) {
    Column(
        Modifier.fillMaxSize().padding(padding).padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(Modifier.size(112.dp).clip(CircleShape).background(Panel), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = SnapYellow, modifier = Modifier.size(48.dp))
        }
        Spacer(Modifier.height(22.dp))
        Text(title, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text(description, color = Muted, fontSize = 14.sp, lineHeight = 22.sp, textAlign = TextAlign.Center)
    }
}
