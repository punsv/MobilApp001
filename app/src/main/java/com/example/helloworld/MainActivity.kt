package com.example.helloworld

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    WorkRecordScreen()
                }
            }
        }
    }
}

private fun todayString(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

private fun formatNumber(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString()
    else String.format(Locale.US, "%.2f", value)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkRecordScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var records by remember { mutableStateOf<List<WorkRecord>>(emptyList()) }
    var name by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(todayString()) }
    var hoursText by remember { mutableStateOf("") }
    var rateText by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }

    val filePath = remember { WorkStore.file(context).absolutePath }

    LaunchedEffect(Unit) {
        records = withContext(Dispatchers.IO) { WorkStore.load(context) }
    }

    fun persist(updated: List<WorkRecord>) {
        records = updated
        scope.launch {
            val ok = withContext(Dispatchers.IO) { WorkStore.save(context, updated) }
            message = if (ok) "已儲存到記錄檔" else "儲存失敗：無法寫入檔案"
        }
    }

    fun addRecord() {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) {
            message = "請先輸入姓名"
            return
        }
        val hours = hoursText.trim().toDoubleOrNull()
        if (hours == null || hours < 0) {
            message = "請輸入正確的工作時間（數字）"
            return
        }
        val rate = rateText.trim().toDoubleOrNull()
        if (rate == null || rate < 0) {
            message = "請輸入正確的費率（數字）"
            return
        }
        val record = WorkRecord(
            id = UUID.randomUUID().toString(),
            name = trimmedName,
            date = date.trim().ifEmpty { todayString() },
            hours = hours,
            rate = rate
        )
        persist(listOf(record) + records)
        name = ""
        hoursText = ""
        rateText = ""
    }

    fun deleteRecord(id: String) {
        persist(records.filterNot { it.id == id })
    }

    fun exportFile() {
        scope.launch {
            withContext(Dispatchers.IO) { WorkStore.save(context, records) }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                WorkStore.file(context)
            )
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(send, "匯出／分享工時記錄"))
        }
    }

    val ordered = records.sortedWith(
        compareByDescending<WorkRecord> { it.date }.thenByDescending { it.name }
    )
    val totalIncome = records.sumOf { it.income }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "工時與收入記錄",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("姓名") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = date,
                        onValueChange = { date = it },
                        label = { Text("日期 (yyyy-MM-dd)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = hoursText,
                        onValueChange = { hoursText = it },
                        label = { Text("工作時間") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { rateText = it },
                        label = { Text("費率") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = { addRecord() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("新增記錄")
                    }

                    message?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "共 ${records.size} 筆記錄",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedButton(onClick = { exportFile() }) { Text("匯出／分享") }
                }
                Text(
                    text = "總收入合計：${formatNumber(totalIncome)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "記錄檔：$filePath",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (ordered.isEmpty()) {
            item {
                Text(
                    text = "還沒有任何記錄，從上面新增第一筆吧。",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("姓名", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1.4f))
                    Text("工作時間", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                    Text("費率", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                    Text("總收入", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                }
            }
            items(ordered, key = { it.id }) { record ->
                WorkRecordCard(record, onDelete = { deleteRecord(record.id) })
            }
        }
    }
}

@Composable
private fun WorkRecordCard(record: WorkRecord, onDelete: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1.4f)) {
                Text(
                    text = record.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = record.date,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = formatNumber(record.hours),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = formatNumber(record.rate),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = formatNumber(record.income),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onDelete) { Text("刪除") }
        }
    }
}
