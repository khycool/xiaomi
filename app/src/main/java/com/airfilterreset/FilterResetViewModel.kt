package com.airfilterreset

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf

class FilterResetViewModel {
    private val _uid = mutableStateOf("")
    val uid: State<String> = _uid

    private val _password = mutableStateOf("")
    val password: State<String> = _password

    private val _resetCommand = mutableStateOf("")
    val resetCommand: State<String> = _resetCommand

    private val _statusMessage = mutableStateOf("")
    val statusMessage: State<String> = _statusMessage

    private val calculator: PasswordCalculator = PasswordCalculator()

    fun updateUid(newUid: String) {
        _uid.value = newUid
        if (newUid.length == 14) {
            _password.value = calculator.calculatePassword(newUid)
            _resetCommand.value = calculator.generateResetCommand(newUid)
        } else {
            _password.value = ""
            _resetCommand.value = ""
        }
    }

    fun setPassword(pwd: String) {
        _password.value = pwd
    }

    fun setStatus(msg: String) {
        _statusMessage.value = msg
    }

    fun clear() {
        _uid.value = ""
        _password.value = ""
        _resetCommand.value = ""
        _statusMessage.value = ""
    }
}
