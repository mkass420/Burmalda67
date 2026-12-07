package com.example.burmalda67.ui.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.burmalda67.R
import com.example.burmalda67.ui.PokerUiState

@Composable
fun ProfileScreen(
    state: PokerUiState,
    onImport: (android.net.Uri) -> Unit,
    onCamera: () -> Unit,
    onStats: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {
        if (it != null) onImport(it)
    }
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        val avatar = state.avatar
        if (avatar == null) {
            Icon(Icons.Filled.Person, null, Modifier.size(112.dp), tint = MaterialTheme.colorScheme.primary)
        } else {
            Image(avatar.asImageBitmap(), stringResource(R.string.avatar), Modifier.size(112.dp).clip(CircleShape),
                contentScale = ContentScale.Crop)
        }
        state.data?.user?.let { user ->
            Text(user.nickname, style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.lobby_chips, user.chips))
        }
        Button(onClick = onCamera, enabled = !state.savingAvatar) { Text(stringResource(R.string.take_photo)) }
        OutlinedButton(
            enabled = !state.savingAvatar,
            onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        ) { Text(stringResource(R.string.choose_photo)) }
        if (state.savingAvatar) Text(stringResource(R.string.saving_avatar))
        if (state.avatarFailed) Text(stringResource(R.string.avatar_error), color = MaterialTheme.colorScheme.error)
        OutlinedButton(onClick = onStats) { Text(stringResource(R.string.my_stats)) }
    }
}
