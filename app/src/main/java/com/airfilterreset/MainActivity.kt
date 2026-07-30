package com.airfilterreset

import android.nfc.NfcAdapter
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    private val nfcAdapter: NfcAdapter? by lazy { NfcAdapter.getDefaultAdapter(this) }
    private val viewModel: FilterResetViewModel by lazy { FilterResetViewModel() }
    private val passwordCalculator: PasswordCalculator by lazy { PasswordCalculator() }
    private var nfcTag: android.nfc.Tag? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AppTheme {
                MaterialTheme {
                    Surface(modifier = Modifier.fillSize()) {
                        MainScreen(
                            uid = viewModel.uid,
                            password = viewModel.password,
                            resetCommand = viewModel.resetCommand,
                            statusMessage = viewModel.statusMessage,
                            onUidChange = { viewModel.updateUid(it) },
                            onReadUid = { readNfcTag() },
                            onReset = { resetFilter() },
                            onClear = { viewModel.clear() }
                        )
                    }
                }
            }
        }
    }

    private fun readNfcTag() {
        if (nfcAdapter == null) {
            viewModel.setStatus("此设备不支持 NFC，请使用带 NFC 的安卓手机")
            return
        }
        if (!nfcAdapter!!.isEnabled) {
            viewModel.setStatus("请在设置中开启 NFC 功能")
            return
        }
        viewModel.setStatus("正在读取滤芯 NFC 标签... 请将手机顶部靠近滤芯底部标签")
    }

    private fun resetFilter() {
        if (nfcTag == null) {
            Toast.makeText(this, "请先读取滤芯标签", Toast.LENGTH_LONG).show()
            return
        }
        if (viewModel.password.value.isNullOrEmpty()) {
            Toast.makeText(this, "请先生成密码", Toast.LENGTH_LONG).show()
            return
        }
        val nfcHelper = NfcHelper(nfcTag!!, this)
        val success = nfcHelper.sendResetCommand(viewModel.password.value!!)
        viewModel.setStatus(
            if (success) "滤芯重置成功！寿命已恢复为 100%"
            else "重置失败，请确保手机顶部紧贴滤芯标签"
        )
    }

    override fun onResume() {
        super.onResume()
        nfcTag = null
        nfcAdapter?.let { adapter ->
            val pendingIntent = PendingIntent.getActivity(
                this, 0,
                android.content.Intent(this, javaClass).addFlags(
                    android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP
                ),
                PendingIntent.FLAG_MUTABLE
            )
            val techList = arrayOf(arrayOf(android.nfc.tech.NfcA::class.java))
            adapter.enableForegroundDispatch(this, pendingIntent, null, techList)
        }
    }

    override fun onNewIntent(intent: android.content.Intent?) {
        super.onNewIntent(intent)
        intent?.let {
            if (NfcAdapter.ACTION_NDEF_DISCOVERED == intent.action ||
                NfcAdapter.ACTION_TECH_DISCOVERED == intent.action ||
                NfcAdapter.ACTION_TAG_DISCOVERED == intent.action) {
                nfcTag = intent.getParcelableExtra(NfcAdapter.EXTRA_TAG)
                nfcTag?.let { tag ->
                    val uidBytes = tag.id
                    val uidHex = uidBytes.joinToString("") { "%02X".format(it) }.uppercase()
                    viewModel.updateUid(uidHex)
                    setPasswordFromUid(uidHex)
                    viewModel.setStatus("已读取标签 UID，点击生成密码或直接发送重置命令")
                }
            }
        }
    }

    private fun setPasswordFromUid(uidHex: String) {
        val password = passwordCalculator.calculatePassword(uidHex)
        viewModel.setPassword(password)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    uid: State<String>,
    password: State<String>,
    resetCommand: State<String>,
    statusMessage: State<String>,
    onUidChange: (String) -> Unit,
    onReadUid: () -> Unit,
    onReset: () -> Unit,
    onClear: () -> Unit
) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("滤芯寿命重置工具") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("NFC 滤芯重置", style = MaterialTheme.typography.headlineMedium)

            OutlinedTextField(
                value = uid.value,
                onValueChange = onUidChange,
                label = { Text("滤芯 UID（14位十六进制）") },
                placeholder = { Text("例: 04A03CAA1E7080") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onReadUid,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CloudDownload, null)
                    Spacer(Modifier.width(4.dp))
                    Text("读取标签")
                }
                Button(
                    onClick = { uid.value.isNotEmpty() && onClear() },
                    modifier = Modifier.weight(1f),
                    enabled = uid.value.isNotEmpty()
                ) {
                    Icon(Icons.Default.Clear, null)
                    Spacer(Modifier.width(4.dp))
                    Text("清除")
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("密码", style = MaterialTheme.typography.labelMedium)
                    Text(
                        password.value,
                        style = MaterialTheme.typography.bodyLarge,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("重置命令", style = MaterialTheme.typography.labelMedium)
                    Text(
                        resetCommand.value,
                        style = MaterialTheme.typography.bodyLarge,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )
                }
            }

            Text(statusMessage.value, style = MaterialTheme.typography.bodyMedium)

            Button(
                onClick = onReset,
                enabled = password.value.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Icon(Icons.Default.Refresh, null)
                Spacerifier.width(.dp))
 Text("发送命令 — 将手机顶部靠近滤芯标签")
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("使用说明", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text("1. 将手机 NFC 模块贴近滤芯底部标签")
                    Text("2. 自动读取 UID 并生成密码")
                    Text("3. 点击 '发送重置命令' 发送 NfcA 指令")
                    Text("4. 成功后滤芯寿命重置为 100%")
                }
            }
        }
    }
}
