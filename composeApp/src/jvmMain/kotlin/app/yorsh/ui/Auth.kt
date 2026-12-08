package app.yorsh.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.yorsh.GoogleAccount
import app.yorsh.data.YorshStore
import app.yorsh.googleSignIn
import app.yorsh.imageToDataUrl
import app.yorsh.rememberImagePicker
import kotlinx.coroutines.launch

@Composable
fun AuthFlow(store: YorshStore) {
    var step by remember { mutableStateOf(0) }
    var name by remember { mutableStateOf("") }
    var avatar by remember { mutableStateOf<String?>(null) }
    var email by remember { mutableStateOf<String?>(null) }
    var provider by remember { mutableStateOf("offline") }
    var googleAccount by remember { mutableStateOf<GoogleAccount?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var googleBusy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val pickImage = rememberImagePicker { path ->
        if (path != null) avatar = imageToDataUrl(path)
    }

    Box(Modifier.fillMaxSize().background(YorshColors.Bg)) {
        DottedBackground()
        LineTexture(alpha = 0.04f)
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.55f to Color.Transparent,
                        1f to YorshColors.Bg
                    )
                )
        )

        if (step == 0) {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.weight(0.8f))
                YorshMark(72.dp)
                Spacer(Modifier.height(22.dp))
                Text(
                    "Yorsh.",
                    color = YorshColors.TextPrimary,
                    fontSize = 58.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-2.8).sp
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Suas músicas, do estúdio ao bolso.\nEnvie, organize e ouça onde estiver.",
                    color = YorshColors.TextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.weight(1f))

                YorshButton(
                    text = "Continuar com Google",
                    onClick = {
                        error = null
                        googleBusy = true
                        scope.launch {
                            val result = googleSignIn(store.data.settings.googleClientId)
                            googleBusy = false
                            val account = result.account
                            if (account != null) {
                                googleAccount = account
                                name = account.name
                                avatar = account.avatar
                                email = account.email
                                provider = "google"
                                step = 1
                            } else {
                                error = result.error ?: "Não foi possível entrar com o Google."
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    loading = googleBusy
                )
                Spacer(Modifier.height(12.dp))
                YorshButton(
                    text = "Usar modo offline",
                    onClick = {
                        googleAccount = null
                        provider = "offline"
                        name = ""
                        avatar = null
                        email = null
                        error = null
                        step = 1
                    },
                    modifier = Modifier.fillMaxWidth(),
                    filled = false
                )

                if (error != null) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        error!!,
                        color = YorshColors.TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(24.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(5.dp).clip(CircleShape).background(YorshColors.TextTertiary))
                    Spacer(Modifier.width(8.dp))
                    MonoLabel("OFFLINE • LAN • LOCAL")
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    CircleButton(
                        icon = Icons.Rounded.ArrowBack,
                        onClick = { step = 0 },
                        size = 42.dp,
                        filled = true
                    )
                    Spacer(Modifier.weight(1f))
                    MonoLabel(if (provider == "google") "GOOGLE" else "OFFLINE")
                }

                Spacer(Modifier.weight(0.45f))

                Box(contentAlignment = Alignment.BottomEnd) {
                    Box(
                        Modifier
                            .size(112.dp)
                            .clip(CircleShape)
                            .background(YorshColors.SurfaceSoft)
                            .pressable { pickImage() },
                        contentAlignment = Alignment.Center
                    ) {
                        if (avatar.isNullOrBlank()) {
                            Text(
                                name.trim().take(1).uppercase().ifBlank { "Y" },
                                color = YorshColors.TextPrimary,
                                fontSize = 38.sp,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            DataImage(avatar, Modifier.fillMaxSize())
                        }
                    }
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(YorshColors.TextPrimary)
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.PhotoCamera, null, tint = YorshColors.Bg, modifier = Modifier.fillMaxSize())
                    }
                }

                Spacer(Modifier.height(26.dp))
                Text(
                    "Crie seu perfil",
                    color = YorshColors.TextPrimary,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.8).sp
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Escolha um nome e uma foto. Dá para mudar depois.",
                    color = YorshColors.TextTertiary,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(28.dp))
                YorshTextField(
                    value = name,
                    onValueChange = { if (it.length <= 32) name = it },
                    placeholder = "Seu nome",
                    modifier = Modifier.fillMaxWidth()
                )
                if (email != null) {
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AccountCircle, null, tint = YorshColors.TextTertiary, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(email!!, color = YorshColors.TextTertiary, fontSize = 12.sp)
                    }
                }

                Spacer(Modifier.height(26.dp))
                YorshButton(
                    text = "Entrar no Yorsh",
                    onClick = {
                        store.saveProfile(
                            account = googleAccount,
                            name = name.ifBlank { "Ouvinte" },
                            avatar = avatar,
                            provider = provider,
                            email = email
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = name.isNotBlank()
                )
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CloudOff, null, tint = YorshColors.TextTertiary, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(6.dp))
                    MonoLabel("SEM CONTA? O MODO OFFLINE SINCRONIZA NA REDE LOCAL")
                }
            }
        }
    }
}
