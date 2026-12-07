package com.example.burmalda67.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.burmalda67.data.AvatarStore
import com.example.burmalda67.data.PokerDatabase
import com.example.burmalda67.data.RoomWithPlayers
import com.example.burmalda67.data.StatsRow
import com.example.burmalda67.data.UserEntity
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PokerData(
    val user: UserEntity,
    val rooms: List<RoomWithPlayers>,
    val playerStats: List<StatsRow>,
    val roomStats: Map<String, List<StatsRow>>,
)

data class PokerUiState(
    val data: PokerData? = null,
    val loadingFailed: Boolean = false,
    val avatar: Bitmap? = null,
    val savingAvatar: Boolean = false,
    val avatarFailed: Boolean = false,
)

class PokerViewModel(application: Application) : AndroidViewModel(application) {
    private val avatars = AvatarStore(application)
    private val mutableState = MutableStateFlow(PokerUiState())
    val state = mutableState.asStateFlow()

    init {
        load()
        viewModelScope.launch {
            val avatar = withContext(Dispatchers.IO) { avatars.read() }
            mutableState.update { it.copy(avatar = it.avatar ?: avatar) }
        }
    }

    fun load() {
        mutableState.update { it.copy(loadingFailed = false) }
        viewModelScope.launch {
            try {
                val db = PokerDatabase.get(getApplication())
                db.seed()
                val dao = db.pokerDao()
                val rooms = dao.rooms()
                val user = checkNotNull(dao.user(PokerDatabase.CURRENT_USER))
                val data = PokerData(
                    user, rooms, dao.playerStats(user.id), rooms.associate { it.room.code to dao.roomStats(it.room.code) },
                )
                mutableState.update { it.copy(data = data) }
            } catch (failure: CancellationException) {
                throw failure
            } catch (_: Exception) {
                mutableState.update { it.copy(loadingFailed = true) }
            }
        }
    }

    fun importAvatar(uri: Uri) = saveAvatar { avatars.save(uri) }

    fun savePhoto(file: File, onSaved: () -> Unit) = saveAvatar(onSaved) {
        try {
            avatars.save(file)
        } finally {
            file.delete()
        }
    }

    private fun saveAvatar(onSaved: () -> Unit = {}, save: () -> Bitmap) {
        if (state.value.savingAvatar) return
        mutableState.update { it.copy(savingAvatar = true, avatarFailed = false) }
        viewModelScope.launch {
            try {
                val avatar = withContext(Dispatchers.IO) { save() }
                mutableState.update { it.copy(avatar = avatar, savingAvatar = false) }
                onSaved()
            } catch (failure: CancellationException) {
                throw failure
            } catch (_: Exception) {
                mutableState.update { it.copy(savingAvatar = false, avatarFailed = true) }
            }
        }
    }
}
