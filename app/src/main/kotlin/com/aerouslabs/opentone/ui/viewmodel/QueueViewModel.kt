package com.aerouslabs.opentone.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aerouslabs.opentone.core.model.PlaybackState
import com.aerouslabs.opentone.player.PlaybackConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class QueueViewModel @Inject constructor(
    private val playback: PlaybackConnection,
) : ViewModel() {

    val playbackState: StateFlow<PlaybackState> = playback.state
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), playback.state.value)

    fun skipTo(index: Int) = playback.skipTo(index)

    fun moveItem(from: Int, to: Int) = playback.move(from, to)

    fun removeItem(index: Int) = playback.remove(index)

    fun clearUpcoming() = playback.clearUpcoming()

    fun togglePlayPause() = playback.toggle()

    fun toggleShuffle() = playback.setShuffle(!playbackState.value.shuffle)

    fun cycleRepeat() = playback.cycleRepeat()
}
