package com.example.burmalda67.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.fragment.compose.AndroidFragment
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.burmalda67.R
import com.example.burmalda67.ui.lobby.LobbyScreen
import com.example.burmalda67.ui.profile.ProfileScreen
import com.example.burmalda67.ui.profile.AvatarCameraScreen
import com.example.burmalda67.ui.room.RoomScreen
import com.example.burmalda67.ui.combinations.CombinationsFragment

private enum class Tab(@StringRes val label: Int, val icon: ImageVector) {
    LOBBY(R.string.nav_lobby, Icons.Filled.Home),
    COMBINATIONS(R.string.nav_combinations, Icons.Filled.Style),
    PROFILE(R.string.nav_profile, Icons.Filled.Person),
}

private enum class Page(@StringRes val title: Int) {
    ROOM(R.string.room_title),
    ROOM_STATS(R.string.room_stats),
    PLAYER_STATS(R.string.my_stats),
    CAMERA(R.string.take_photo),
}

@Composable
fun MainScreen(deepLinkRoom: String?, onDeepLinkHandled: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(Tab.LOBBY) }
    var roomCode by rememberSaveable { mutableStateOf("") }
    var page by rememberSaveable { mutableStateOf<Page?>(null) }
    val tabStates = rememberSaveableStateHolder()
    val model: PokerViewModel = viewModel()
    val state by model.state.collectAsStateWithLifecycle()
    val data = state.data

    LaunchedEffect(deepLinkRoom) {
        if (deepLinkRoom != null) {
            roomCode = deepLinkRoom
            tab = Tab.LOBBY
            page = Page.ROOM
            onDeepLinkHandled()
        }
    }

    val navigateUp = {
        page = if (page == Page.ROOM_STATS) Page.ROOM else null
    }
    BackHandler(enabled = page != null) { navigateUp() }
    BackHandler(enabled = page == null && tab != Tab.LOBBY) { tab = Tab.LOBBY }

    Scaffold(
        topBar = { AppTopBar(TopBarState(page?.title ?: tab.label, page != null), navigateUp) },
    ) { padding ->
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                val dir = if (targetState == null || initialState == Page.ROOM_STATS && targetState == Page.ROOM) {
                    SlideDirection.End
                } else {
                    SlideDirection.Start
                }
                (slideIntoContainer(dir, tween(ANIM_MS)) + fadeIn(tween(ANIM_MS))) togetherWith
                    (slideOutOfContainer(dir, tween(ANIM_MS)) + fadeOut(tween(ANIM_MS)))
            },
            modifier = Modifier.padding(top = padding.calculateTopPadding()),
            label = "page",
        ) { destination ->
            val room = data?.rooms?.find { it.room.code.equals(roomCode, ignoreCase = true) }
            val modifier = Modifier.fillMaxSize().navigationBarsPadding()
            when (destination) {
                Page.ROOM -> if (data == null) {
                    DataStatus(state.loadingFailed, model::load, modifier)
                } else {
                    key(roomCode) {
                        RoomScreen(roomCode, navigateUp, modifier, room?.toTable(), room?.players.orEmpty()) {
                            page = Page.ROOM_STATS
                        }
                    }
                }
                Page.ROOM_STATS -> StatsScreen(room?.let { data?.roomStats?.get(it.room.code) }.orEmpty(), true, modifier)
                Page.PLAYER_STATS -> if (data == null) {
                    DataStatus(state.loadingFailed, model::load, modifier)
                } else {
                    StatsScreen(data.playerStats, false, modifier)
                }
                Page.CAMERA -> AvatarCameraScreen(state.savingAvatar, state.avatarFailed, { file ->
                    model.savePhoto(file) { if (page == Page.CAMERA) page = null }
                }, modifier)
                null -> Tabs(
                    tab, { tab = it }, tabStates,
                    onOpenRoom = {
                        roomCode = it
                        page = Page.ROOM
                     },
                    lobby = { open, contentModifier ->
                        if (data == null) DataStatus(state.loadingFailed, model::load, contentModifier)
                        else LobbyScreen(open, contentModifier, data.user.nickname, data.user.chips, data.rooms.map { it.toTable() })
                    },
                    profile = { contentModifier ->
                        ProfileScreen(state, model::importAvatar, { page = Page.CAMERA },
                            { page = Page.PLAYER_STATS }, contentModifier)
                    },
                )
            }
        }
    }
}

private data class TopBarState(@StringRes val title: Int, val canNavigateUp: Boolean)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppTopBar(state: TopBarState, onNavigateUp: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Crossfade(
            targetState = state,
            modifier = Modifier
                .windowInsetsPadding(TopAppBarDefaults.windowInsets)
                .fillMaxWidth()
                .height(64.dp),
            label = "topBar",
        ) { current ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (current.canNavigateUp) {
                    IconButton(onClick = onNavigateUp) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.room_back),
                        )
                    }
                } else {
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    stringResource(current.title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun Tabs(
    tab: Tab,
    onTabChange: (Tab) -> Unit,
    tabStates: SaveableStateHolder,
    onOpenRoom: (String) -> Unit,
    lobby: @Composable ((String) -> Unit, Modifier) -> Unit,
    profile: @Composable (Modifier) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        // плавная смена вкладок, как была у NavHost по умолчанию
        AnimatedContent(
            targetState = tab,
            transitionSpec = { fadeIn(tween(TAB_FADE_MS)) togetherWith fadeOut(tween(TAB_FADE_MS)) },
            modifier = Modifier.weight(1f),
            label = "tabs",
        ) { current ->
            val modifier = Modifier.fillMaxSize()
            tabStates.SaveableStateProvider(current.name) {
                when (current) {
                    Tab.LOBBY -> lobby(onOpenRoom, modifier)
                    Tab.COMBINATIONS -> AndroidFragment<CombinationsFragment>(modifier = modifier)
                    Tab.PROFILE -> profile(modifier)
                }
            }
        }

        NavigationBar {
            Tab.entries.forEach { item ->
                NavigationBarItem(
                    selected = item == tab,
                    onClick = { onTabChange(item) },
                    icon = { Icon(item.icon, contentDescription = null) },
                    label = { Text(stringResource(item.label)) },
                )
            }
        }
    }
}

private const val TAB_FADE_MS = 700
private const val ANIM_MS = 350
