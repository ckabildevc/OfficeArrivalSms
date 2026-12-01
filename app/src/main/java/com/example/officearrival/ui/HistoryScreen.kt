package com.example.officearrival.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.officearrival.AppDatabase
import com.example.officearrival.SmsHistoryEntity
import com.example.officearrival.SmsStatus
import com.example.officearrival.SmsType
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val HISTORY_TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, h:mm a")

@Composable
fun HistoryScreen(onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val ctx = LocalContext.current
    val dao = remember { AppDatabase.get(ctx).historyDao() }
    val history by dao.observeAll().collectAsState(initial = emptyList())

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().navigationBarsPadding().padding(16.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("SMS History", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                OutlinedButton(onClick = onClose, shape = RoundedCornerShape(16.dp)) { Text("Close") }
            }
            if (history.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No messages yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(history, key = { it.id }) { entry -> HistoryRow(entry) }
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(entry: SmsHistoryEntity) {
    AppCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            val typeLabel = when (entry.type) {
                SmsType.ARRIVAL -> "🏢 Arrival"
                SmsType.EXIT -> "🚪 Exit"
            } + if (entry.isTest) "  ·  TEST" else ""
            Text(typeLabel, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            val time = Instant.ofEpochMilli(entry.timestamp).atZone(ZoneId.systemDefault())
            Text(time.format(HISTORY_TIME_FMT), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(entry.phone, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(entry.message, fontSize = 14.sp)
        val statusColor = if (entry.status == SmsStatus.SENT) Teal else Coral
        val statusLabel = if (entry.status == SmsStatus.SENT) "✅ Sent" else "❌ Failed" +
            (entry.error?.let { ": $it" } ?: "")
        Text(statusLabel, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = statusColor)
    }
}
