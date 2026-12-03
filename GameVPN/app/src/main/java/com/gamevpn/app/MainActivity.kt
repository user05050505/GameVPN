package com.gamevpn.app

import android.Manifest
import android.app.Activity
import android.content.ClipboardManager
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gamevpn.app.ui.GameVpnTheme
import com.gamevpn.app.ui.MainScreen
import com.gamevpn.app.vpn.ConnState

class MainActivity : ComponentActivity() {

    private val vm: MainViewModel by viewModels()

    private val openDocument =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let(vm::importUri)
        }

    private val vpnPermission =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) vm.connect() else vm.reportVpnDenied()
        }

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            requestVpnAndConnect()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            GameVpnTheme {
                val vpn by vm.vpn.collectAsStateWithLifecycle()
                val config by vm.config.collectAsStateWithLifecycle()
                val message by vm.message.collectAsStateWithLifecycle()

                MainScreen(
                    vpn = vpn,
                    config = config,
                    message = message,
                    onToggle = { onToggleClicked(vpn.conn) },
                    onPickFile = { openDocument.launch(arrayOf("*/*")) },
                    onPasteClipboard = ::importFromClipboard,
                    onDeleteConfig = vm::deleteConfig
                )
            }
        }
    }

    private fun onToggleClicked(conn: ConnState) {
        when (conn) {
            ConnState.CONNECTED -> vm.disconnect()
            ConnState.CONNECTING, ConnState.DISCONNECTING -> Unit
            else -> startConnectFlow()
        }
    }

    private fun startConnectFlow() {
        if (!vm.hasConfig) {
            vm.postMessage("Сначала импортируйте конфиг")
            return
        }
        val needNotifPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED

        if (needNotifPermission) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            requestVpnAndConnect()
        }
    }

    private fun requestVpnAndConnect() {
        val intent = VpnService.prepare(this)
        if (intent != null) vpnPermission.launch(intent) else vm.connect()
    }

    private fun importFromClipboard() {
        val cm = getSystemService(ClipboardManager::class.java)
        val text = cm.primaryClip
            ?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)
            ?.coerceToText(this)
            ?.toString()
        if (text.isNullOrBlank()) vm.postMessage("Буфер обмена пуст") else vm.importText(text)
    }
}
