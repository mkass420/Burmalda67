package com.example.burmalda67.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.burmalda67.R
import com.example.burmalda67.data.StatsRow

@Composable
fun StatsScreen(rows: List<StatsRow>, sortable: Boolean, modifier: Modifier = Modifier) {
    var sortByHands by rememberSaveable { mutableStateOf(false) }
    val displayed = if (sortable) {
        rows.sortedByDescending { if (sortByHands) it.handsPlayed else it.netChips }
    } else {
        rows
    }
    LazyColumn(modifier, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (sortable && rows.isNotEmpty()) item {
            FilterChip(selected = !sortByHands, onClick = { sortByHands = false },
                label = { Text(stringResource(R.string.sort_chips)) })
            FilterChip(selected = sortByHands, onClick = { sortByHands = true },
                label = { Text(stringResource(R.string.sort_hands)) })
        }
        if (rows.isEmpty()) item { Text(stringResource(R.string.no_stats)) }
        items(displayed) { row ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(row.label, style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.hands_played, row.handsPlayed))
                    Text(stringResource(R.string.hands_won, row.handsWon))
                    Text(stringResource(R.string.net_chips, row.netChips))
                }
            }
        }
    }
}

@Composable
fun DataStatus(failed: Boolean, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.padding(16.dp), contentAlignment = Alignment.Center) {
        if (failed) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.data_error))
                Button(onClick = onRetry) { Text(stringResource(R.string.try_again)) }
            }
        } else {
            CircularProgressIndicator()
        }
    }
}
