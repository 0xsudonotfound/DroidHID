package com.snf.droidhid.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.snf.droidhid.util.LocalStrings
import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TerminalConsoleDialog(
    initialLogs: String = "",
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val strings = LocalStrings.current

    var logList by remember {
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        val writer = com.snf.droidhid.hid.HidWriter.instance
        val statusLine = "[$time] [STATUS] Connected=${writer.isConnected}, KB=${writer.isKeyboardOpen}, MS=${writer.isMouseOpen}, Consumer=${writer.isConsumerOpen}, Cable=${writer.isUsbPhysicallyConnected}"
        val savedLogs = com.snf.droidhid.hid.HidGadgetManager.lastConsoleLog
        val combined = buildList {
            add("[$time] [SYSTEM] DroidHID Console")
            add(statusLine)
            if (initialLogs.isNotBlank()) add(initialLogs)
            else if (savedLogs.isNotBlank()) addAll(savedLogs.lines())
        }
        mutableStateOf(combined)
    }

    fun fetchSystemLogs() {
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                if (com.snf.droidhid.hid.HidGadgetManager.hasRootAccess()) {
                    Shell.cmd("ls -lZ /dev/hidg* 2>&1; cat /config/usb_gadget/g1/UDC 2>/dev/null; dmesg | grep -iE 'hid|dwc3|gadget' | tail -n 20").exec()
                } else {
                    null
                }
            }
            val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
            val lines = result?.out?.map { "[$time] $it" } ?: listOf("[$time] [ERROR] Root access not granted.")
            logList = logList + lines
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF141414)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
            ) {

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.consoleTitle,
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = strings.btnClose, tint = Color.White)
                    }
                }

                Text(
                    text = strings.consoleSubtitle,
                    color = Color.LightGray,
                    fontSize = 11.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { fetchSystemLogs() },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.btnRefresh, fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = { logList = emptyList() },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.btnClear, fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color(0xFF0A0A0A), RoundedCornerShape(10.dp))
                        .padding(10.dp)
                        .verticalScroll(scrollState)
                ) {
                    Text(
                        text = if (logList.isEmpty()) strings.logEmpty else logList.joinToString("\n"),
                        color = Color(0xFF81C784),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }
            }
        }
    }
}
