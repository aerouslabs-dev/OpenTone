package com.aerouslabs.opentone.cast

import android.content.Context
import com.aerouslabs.opentone.Container
import com.aerouslabs.opentone.player.cast.CastController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Stage metadata sync bridge kept lightweight for Meld's native mDNS Cast stack.
 */
class CastStage(private val context: Context, private val container: Container) {
    fun start(scope: CoroutineScope) {
        if (!CastOptions.ownReceiver(context)) return
        scope.launch {
            CastController.state.collectLatest { /* handled via CastSession metadata on load */ }
        }
    }
}
