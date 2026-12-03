package com.gamevpn.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamevpn.app.ConfigSummary
import com.gamevpn.app.vpn.ConnState
import com.gamevpn.app.vpn.VpnUiState

@Composable
fun MainScreen(
    vpn: VpnUiState,
    config: ConfigSummary?,
    message: String?,
    onToggle: () -> Unit,
    onPickFile: () -> Unit,
    onPasteClipboard: () -> Unit,
    onDeleteConfig: () -> Unit
) {
    var showImport by remember { mutableStateOf(false) }
    val connected = vpn.conn == ConnState.CONNECTED

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Bg)
            .systemBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "GAME VPN",
            color = Green,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 4.sp
        )

        Spacer(Modifier.weight(1f))

        ConnectButton(vpn.conn, onToggle)

        Spacer(Modifier.height(24.dp))

        Text(
            text = statusText(vpn),
            color = statusColor(vpn.conn),
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(20.dp))

        PingCard(connected = connected, pingMs = vpn.pingMs)

        Spacer(Modifier.weight(1f))

        ConfigCard(
            config = config,
            canEdit = !connected && vpn.conn != ConnState.CONNECTING,
            onDelete = onDeleteConfig
        )

        if (message != null) {
            Spacer(Modifier.height(8.dp))
            Text(message, color = TextDim, fontSize = 13.sp, textAlign = TextAlign.Center)
        }

        Spacer(Modifier.height(12.dp))

        Button(
            onClick = { showImport = true },
            enabled = !connected && vpn.conn != ConnState.CONNECTING,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = CardBg,
                contentColor = Green,
                disabledContainerColor = CardBg,
                disabledContentColor = Idle
            )
        ) {
            Text("Импорт конфига", fontWeight = FontWeight.SemiBold)
        }
    }

    if (showImport) {
        AlertDialog(
            onDismissRequest = { showImport = false },
            containerColor = CardBg,
            title = { Text("Импорт конфига WireGuard") },
            text = {
                Column {
                    TextButton(onClick = { showImport = false; onPickFile() }) {
                        Text("Выбрать файл .conf", color = Green)
                    }
                    TextButton(onClick = { showImport = false; onPasteClipboard() }) {
                        Text("Вставить из буфера обмена", color = Green)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showImport = false }) {
                    Text("Отмена", color = TextDim)
                }
            }
        )
    }
}

@Composable
private fun ConnectButton(conn: ConnState, onClick: () -> Unit) {
    val busy = conn == ConnState.CONNECTING || conn == ConnState.DISCONNECTING
    val target = statusColor(conn)
    val color by animateColorAsState(target, label = "ringColor")
    val pulse = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by pulse.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "pulseAlpha"
    )

    Box(
        modifier = Modifier
            .size(210.dp)
            .alpha(if (busy) pulseAlpha else 1f)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.12f))
            .border(4.dp, color, CircleShape)
            .clickable(enabled = !busy, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = when (conn) {
                ConnState.CONNECTED -> "ОТКЛЮЧИТЬ"
                ConnState.CONNECTING -> "…"
                ConnState.DISCONNECTING -> "…"
                else -> "ПОДКЛЮЧИТЬ"
            },
            color = color,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp
        )
    }
}

@Composable
private fun PingCard(connected: Boolean, pingMs: Int?) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardBg)
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("ПИНГ", color = TextDim, fontSize = 12.sp, letterSpacing = 3.sp)
        Spacer(Modifier.height(4.dp))
        val (text, color) = when {
            !connected -> "— мс" to Idle
            pingMs == null -> "таймаут" to Red
            else -> "$pingMs мс" to pingColor(pingMs)
        }
        Text(text, color = color, fontSize = 36.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ConfigCard(config: ConfigSummary?, canEdit: Boolean, onDelete: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CardBg)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f)) {
            Text("Сервер", color = TextDim, fontSize = 12.sp)
            Text(
                text = config?.endpoint ?: "конфиг не загружен",
                color = if (config != null) Color.White else Idle,
                fontSize = 15.sp,
                maxLines = 1
            )
        }
        if (config != null && canEdit) {
            TextButton(onClick = onDelete) { Text("Удалить", color = Red) }
        }
    }
}

private fun statusText(s: VpnUiState): String = when (s.conn) {
    ConnState.DISCONNECTED -> "Отключено"
    ConnState.CONNECTING -> "Подключение…"
    ConnState.CONNECTED -> "Подключено · WireGuard"
    ConnState.DISCONNECTING -> "Отключение…"
    ConnState.ERROR -> s.error ?: "Ошибка"
}

private fun statusColor(c: ConnState): Color = when (c) {
    ConnState.CONNECTED -> Green
    ConnState.CONNECTING, ConnState.DISCONNECTING -> Amber
    ConnState.ERROR -> Red
    ConnState.DISCONNECTED -> Idle
}

private fun pingColor(ms: Int): Color = when {
    ms < 50 -> Green
    ms < 100 -> Amber
    else -> Red
}
