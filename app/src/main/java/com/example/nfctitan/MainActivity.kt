
package com.example.nfctitan

import android.content.Intent
import android.nfc.NfcAdapter
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val TitanBlack = Color(0xFF101010)
private val TitanCard = Color(0xFF1C1C1C)
private val TitanGold = Color(0xFFD6AA45)
private val TitanWhite = Color(0xFFF5F5F5)
private val TitanGray = Color(0xFFAAAAAA)

class MainActivity : ComponentActivity() {

    private lateinit var database: DatabaseManager
    private lateinit var settings: SettingsManager
    private lateinit var reader: NfcReaderManager

    private val scanState = mutableStateOf<NfcScanResult?>(null)
    private val historyState =
        mutableStateOf<List<NfcScanResult>>(emptyList())

    private val statusState =
        mutableStateOf("جاهز للفحص")

    private val scanningState = mutableStateOf(false)
    private val autoSaveState = mutableStateOf(true)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        database = DatabaseManager(this)
        settings = SettingsManager(this)

        historyState.value = database.getHistory()
        autoSaveState.value = settings.isAutoSaveEnabled()

        reader = NfcReaderManager(
            activity = this,
            onScanCompleted = { result ->
                scanState.value = result
                statusState.value = "اكتمل الفحص بنجاح"

                if (autoSaveState.value) {
                    database.saveScan(result)
                    historyState.value = database.getHistory()
                }

                scanningState.value = false
                reader.stopScanning()
            },
            onError = { error ->
                statusState.value = error
                scanningState.value = false
            }
        )

        setContent {
            MaterialTheme {
                TitanApp(
                    scan = scanState,
                    history = historyState,
                    status = statusState,
                    scanning = scanningState,
                    autoSave = autoSaveState,
                    nfcSupported = reader.isSupported(),
                    nfcEnabled = reader.isEnabled(),
                    onStartScan = { startNfcScan() },
                    onStopScan = { stopNfcScan() },
                    onOpenNfcSettings = {
                        openNfcSettings()
                    },
                    onAutoSaveChanged = { enabled ->
                        autoSaveState.value = enabled
                        settings.setAutoSaveEnabled(enabled)
                    },
                    onClearHistory = {
                        database.clearHistory()
                        historyState.value = emptyList()
                    }
                )
            }
        }
    }

    private fun startNfcScan() {

        if (!reader.isSupported()) {
            statusState.value = "الجهاز لا يدعم NFC"
            return
        }

        if (!reader.isEnabled()) {
            statusState.value = "يرجى تشغيل NFC أولاً"
            return
        }

        scanState.value = null

        if (reader.startScanning()) {
            scanningState.value = true
            statusState.value = "قرّب بطاقة NFC من الهاتف"
        } else {
            scanningState.value = false
            statusState.value = "تعذر بدء الفحص"
        }
    }

    private fun stopNfcScan() {
        reader.stopScanning()
        scanningState.value = false
        statusState.value = "تم إيقاف الفحص"
    }

    private fun openNfcSettings() {
        try {
            startActivity(Intent(Settings.ACTION_NFC_SETTINGS))
        } catch (_: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            } catch (_: Exception) {
                statusState.value = "تعذر فتح إعدادات النظام"
            }
        }
    }

    override fun onPause() {
        if (::reader.isInitialized) {
            reader.stopScanning()
            scanningState.value = false
        }

        super.onPause()
    }
}

@Composable
private fun TitanApp(
    scan: State<NfcScanResult?>,
    history: State<List<NfcScanResult>>,
    status: State<String>,
    scanning: State<Boolean>,
    autoSave: State<Boolean>,
    nfcSupported: Boolean,
    nfcEnabled: Boolean,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onOpenNfcSettings: () -> Unit,
    onAutoSaveChanged: (Boolean) -> Unit,
    onClearHistory: () -> Unit
) {

    var selectedPage by remember {
        mutableStateOf("الرئيسية")
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = TitanBlack
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp)
        ) {

            Text(
                text = "NFC TITAN V2",
                color = TitanGold,
                fontSize = 27.sp,
                fontWeight = FontWeight.Black
            )

            Text(
                text = "ADVANCED NFC ANALYZER",
                color = TitanGray,
                fontSize = 11.sp
            )

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "الرئيسية",
                    "الفحص",
                    "السجل",
                    "الإعدادات"
                ).forEach { page ->

                    Button(
                        onClick = { selectedPage = page },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(
                            horizontal = 4.dp,
                            vertical = 10.dp
                        ),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedPage == page) {
                                TitanGold
                            } else {
                                TitanCard
                            },
                            contentColor = if (selectedPage == page) {
                                Color.Black
                            } else {
                                TitanWhite
                            }
                        )
                    ) {
                        Text(
                            text = page,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            when (selectedPage) {

                "الرئيسية" -> HomePage(
                    nfcSupported = nfcSupported,
                    nfcEnabled = nfcEnabled,
                    status = status.value,
                    onOpenNfcSettings = onOpenNfcSettings,
                    onStartScan = onStartScan
                )

                "الفحص" -> ScanPage(
                    scan = scan.value,
                    status = status.value,
                    scanning = scanning.value,
                    onStartScan = onStartScan,
                    onStopScan = onStopScan
                )

                "السجل" -> HistoryPage(
                    history = history.value,
                    onClearHistory = onClearHistory
                )

                "الإعدادات" -> SettingsPage(
                    autoSave = autoSave.value,
                    onAutoSaveChanged = onAutoSaveChanged
                )
            }
        }
    }
}

@Composable
private fun HomePage(
    nfcSupported: Boolean,
    nfcEnabled: Boolean,
    status: String,
    onOpenNfcSettings: () -> Unit,
    onStartScan: () -> Unit
) {

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {

        TitanCard {
            Text(
                text = "مرحباً بك في TITAN",
                color = TitanGold,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "أداة لفحص وتحليل تقنيات NFC والبيانات العامة للبطاقات المتوافقة.",
                color = TitanWhite,
                fontSize = 14.sp
            )
        }

        TitanCard {
            Text(
                text = "حالة نظام NFC",
                color = TitanGold,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = when {
                    !nfcSupported -> "هذا الجهاز لا يدعم NFC"
                    !nfcEnabled -> "NFC متوقف"
                    else -> "NFC جاهز للعمل"
                },
                color = if (nfcSupported && nfcEnabled) {
                    TitanGold
                } else {
                    Color(0xFFFF7777)
                },
                fontSize = 16.sp
            )

            if (nfcSupported && !nfcEnabled) {
                TitanButton(
                    text = "فتح إعدادات NFC",
                    onClick = onOpenNfcSettings
                )
            }
        }

        TitanCard {
            Text(
                text = "آخر حالة",
                color = TitanGold,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = status,
                color = TitanWhite
            )
        }

        TitanButton(
            text = "ابدأ فحص NFC",
            onClick = onStartScan
        )
    }
}

@Composable
private fun ScanPage(
    scan: NfcScanResult?,
    status: String,
    scanning: Boolean,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit
) {

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {

        Text(
            text = "فحص وتحليل NFC",
            color = TitanGold,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        TitanCard {
            Text(
                text = if (scanning) {
                    "جاري انتظار البطاقة..."
                } else {
                    status
                },
                color = TitanWhite,
                fontSize = 15.sp
            )

            TitanButton(
                text = if (scanning) {
                    "إيقاف الفحص"
                } else {
                    "ابدأ الفحص"
                },
                onClick = if (scanning) {
                    onStopScan
                } else {
                    onStartScan
                }
            )
        }

        if (scan != null) {

            TitanCard {
                Text(
                    text = "نتيجة الفحص",
                    color = TitanGold,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )

                ResultLine("معرّف البطاقة", scan.tagId)
                ResultLine(
                    "تقنيات NFC",
                    scan.technologies.joinToString(", ").ifBlank {
                        "غير محددة"
                    }
                )
                ResultLine(
                    "حالة NDEF",
                    if (scan.isNdef) "متاح" else "غير متاح"
                )
                ResultLine("الرسالة", scan.message)

                Text(
                    text = "السجلات المقروءة",
                    color = TitanGold,
                    fontWeight = FontWeight.Bold
                )

                if (scan.records.isEmpty()) {
                    Text(
                        text = "لا توجد سجلات مقروءة",
                        color = TitanGray
                    )
                } else {
                    scan.records.forEachIndexed { index, record ->
                        Text(
                            text = "${index + 1}. $record",
                            color = TitanWhite,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryPage(
    history: List<NfcScanResult>,
    onClearHistory: () -> Unit
) {

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        Text(
            text = "سجل الفحوصات",
            color = TitanGold,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "عدد الفحوصات المحفوظة: ${history.size}",
            color = TitanGray
        )

        if (history.isEmpty()) {
            TitanCard {
                Text(
                    text = "لا توجد فحوصات محفوظة حتى الآن",
                    color = TitanWhite
                )
            }
        } else {
            history.forEachIndexed { index, item ->
                TitanCard {
                    Text(
                        text = "فحص رقم ${index + 1}",
                        color = TitanGold,
                        fontWeight = FontWeight.Bold
                    )

                    ResultLine("معرّف البطاقة", item.tagId)
                    ResultLine(
                        "التقنيات",
                        item.technologies.joinToString(", ")
                    )
                    ResultLine(
                        "NDEF",
                        if (item.isNdef) "متاح" else "غير متاح"
                    )
                }
            }

            TitanButton(
                text = "مسح سجل الفحوصات",
                onClick = onClearHistory
            )
        }
    }
}

@Composable
private fun SettingsPage(
    autoSave: Boolean,
    onAutoSaveChanged: (Boolean) -> Unit
) {

    Column(
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {

        Text(
            text = "الإعدادات",
            color = TitanGold,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        TitanCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "الحفظ التلقائي",
                        color = TitanWhite,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "حفظ نتائج الفحص في السجل المحلي",
                        color = TitanGray,
                        fontSize = 12.sp
                    )
                }

                Switch(
                    checked = autoSave,
                    onCheckedChange = onAutoSaveChanged
                )
            }
        }

        TitanCard {
            Text(
                text = "NFC TITAN V2",
                color = TitanGold,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "الإصدار 2.0",
                color = TitanWhite
            )

            Text(
                text = "الوظائف الأساسية تعمل محلياً دون اتصال بالإنترنت.",
                color = TitanGray,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun TitanCard(
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = TitanCard
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
private fun TitanButton(
    text: String,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = TitanGold,
            contentColor = Color.Black
        )
    ) {
        Text(
            text = text,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
        )
    }
}

@Composable
private fun ResultLine(
    title: String,
    value: String
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = title,
            color = TitanGold,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )

        Text(
            text = value,
            color = TitanWhite,
            fontSize = 13.sp
        )
    }
}
