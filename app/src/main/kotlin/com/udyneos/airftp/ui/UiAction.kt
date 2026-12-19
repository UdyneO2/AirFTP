package com.udyneos.airftp.ui

sealed interface UiAction {
    data object ConnectShizuku : UiAction
    data object ShizukuLegacy : UiAction
    data object OpenShizukuApp : UiAction
    data class SelectTab(val index: Int) : UiAction
    data class Fm(val op: String, val arg: String? = null) : UiAction
    data class Net(val op: String, val arg: String? = null) : UiAction
    data class Ftp(val op: String, val arg: String? = null) : UiAction
    data class Apk(val op: String, val arg: String? = null) : UiAction
    data class SetPref(val key: String, val value: Boolean) : UiAction
    data class SetLang(val code: String) : UiAction
    data object ScanQr : UiAction
    data object Haptic : UiAction
    data class Preview(val op: String) : UiAction
    data object CheckUpdate : UiAction
    data class SetDeviceName(val name: String) : UiAction
    data class Raw(val value: String) : UiAction
}

fun UiAction.toActString(): String = when (this) {
    UiAction.ConnectShizuku -> "CONNECT"
    UiAction.ShizukuLegacy -> "LEGACY"
    UiAction.OpenShizukuApp -> "OPEN_SHIZUKU"
    is UiAction.SelectTab -> "SELECT_TAB|${index}" // handled separately in MainActivity if needed
    is UiAction.Fm -> if (arg == null) "FM|$op" else "FM|$op|$arg"
    is UiAction.Net -> if (arg == null) "NET_$op" else "NET_$op|$arg"
    is UiAction.Ftp -> if (arg == null) "FP|$op" else "FP|$op|$arg"
    is UiAction.Apk -> if (arg == null) "APK|$op" else "APK|$op|$arg"
    is UiAction.SetPref -> "SET|$key|${if (value) "1" else "0"}"
    is UiAction.SetLang -> "LANG|$code"
    UiAction.ScanQr -> "SCAN_QR"
    UiAction.Haptic -> "HAPTIC"
    is UiAction.Preview -> "PV|$op"
    UiAction.CheckUpdate -> "UPD_CHECK"
    is UiAction.SetDeviceName -> "SET_NAME|$name"
    is UiAction.Raw -> value
}