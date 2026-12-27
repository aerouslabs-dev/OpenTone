package com.aerouslabs.opentone.cast

import android.content.Context
import com.aerouslabs.opentone.R

/**
 * Receiver configuration helpers retained without Google Play Services Cast (`OptionsProvider`).
 */
object CastOptions {
    const val StandardReceiver = "CC1AD845"

    fun receiverId(context: Context): String =
        context.getString(R.string.opentone_cast_receiver).trim().ifEmpty { StandardReceiver }

    fun ownReceiver(context: Context): Boolean = receiverId(context) != StandardReceiver
}
