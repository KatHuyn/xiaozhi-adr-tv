package com.xiaozhi.tv.domain

import android.util.Log

/**
 * State machine governing valid state transitions.
 * Port of the ESP32's device_state_machine.cc.
 */
class DeviceStateMachine {

    companion object {
        private const val TAG = "StateMachine"
    }

    @Volatile
    var currentState: DeviceState = DeviceState.IDLE
        private set

    var onStateChanged: ((old: DeviceState, new: DeviceState) -> Unit)? = null

    /**
     * Attempt to transition to a new state.
     * Returns true if the transition is valid and was performed.
     */
    fun transitionTo(newState: DeviceState): Boolean {
        val oldState = currentState
        if (oldState == newState) return true

        if (!isValidTransition(oldState, newState)) {
            Log.w(TAG, "Invalid transition: $oldState → $newState")
            return false
        }

        currentState = newState
        Log.i(TAG, "State: $oldState → $newState")
        onStateChanged?.invoke(oldState, newState)
        return true
    }

    private fun isValidTransition(from: DeviceState, to: DeviceState): Boolean = when (from) {
        DeviceState.IDLE -> to in listOf(
            DeviceState.CONNECTING,
            DeviceState.LISTENING,
            DeviceState.SPEAKING,
            DeviceState.ERROR
        )
        DeviceState.CONNECTING -> to in listOf(
            DeviceState.IDLE,
            DeviceState.LISTENING,
            DeviceState.ERROR
        )
        DeviceState.LISTENING -> to in listOf(
            DeviceState.SPEAKING,
            DeviceState.IDLE,
            DeviceState.ERROR
        )
        DeviceState.SPEAKING -> to in listOf(
            DeviceState.LISTENING,
            DeviceState.IDLE,
            DeviceState.ERROR
        )
        DeviceState.ERROR -> to == DeviceState.IDLE
    }
}
