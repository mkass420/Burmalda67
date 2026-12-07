package com.example.burmalda67.ui.room

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.burmalda67.data.UserEntity
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.burmalda67.R
import com.example.burmalda67.data.MockData
import com.example.burmalda67.data.PokerTable
import com.example.burmalda67.ui.theme.Burmalda67Theme

// Комната: данные стола или заглушка, если кода нет.
// Тулбар со стрелкой «назад» рисует MainScreen.
@Composable
fun RoomScreen(
    code: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    table: PokerTable? = MockData.findTable(code),
    players: List<UserEntity> = emptyList(),
    onStats: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        if (table != null) {
            TableInfo(table)
            Text(stringResource(R.string.current_players), style = MaterialTheme.typography.titleMedium)
            if (players.isEmpty()) Text(stringResource(R.string.no_players))
            players.forEach { Text(it.nickname) }
            Button(onClick = onStats) { Text(stringResource(R.string.room_stats)) }
        } else {
            NotFound(code, onBack)
        }
    }
}

@Composable
private fun TableInfo(table: PokerTable) {
    Text(table.name, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
    Text(stringResource(R.string.room_code, table.code), style = MaterialTheme.typography.bodyMedium)
    Text(stringResource(R.string.room_blinds, table.blinds), style = MaterialTheme.typography.bodyLarge)
    Text(
        stringResource(R.string.room_seats, table.seatsTaken, table.seatsTotal),
        style = MaterialTheme.typography.bodyLarge,
    )
    Text(
        stringResource(R.string.room_waiting),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

// заглушка для кода, которого нет среди столов
@Composable
private fun NotFound(code: String, onBack: () -> Unit) {
    Icon(
        Icons.Filled.SearchOff,
        contentDescription = null,
        modifier = Modifier.size(64.dp),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(stringResource(R.string.room_not_found_title), style = MaterialTheme.typography.headlineSmall)
    Text(
        stringResource(R.string.room_not_found_text, code),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
    Button(onClick = onBack) { Text(stringResource(R.string.room_to_lobby)) }
}

@Preview(showBackground = true)
@Composable
private fun RoomPreview() {
    Burmalda67Theme(dynamicColor = false) { RoomScreen(code = "ACE777", onBack = {}) }
}

@Preview(showBackground = true)
@Composable
private fun RoomNotFoundPreview() {
    Burmalda67Theme(dynamicColor = false) { RoomScreen(code = "NOPE", onBack = {}) }
}
