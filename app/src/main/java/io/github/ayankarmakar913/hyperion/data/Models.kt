package io.github.ayankarmakar913.hyperion.data

data class BlockDevice(
    val name: String,
    val path: String,
    val sizeBytes: Long,
    val sizeHuman: String,
    val isPartition: Boolean,
    val readOnly: Boolean,
    val fsType: String,
    val label: String,
    val mounts: List<String>,
)

data class ExternalMount(
    val source: String,
    val target: String,
    val fsType: String,
    val options: String,
)

data class HelperStatus(
    val binary: String,
    val termuxPkg: String,
    val description: String,
    val path: String?,
) {
    val installed: Boolean get() = !path.isNullOrBlank()
}

data class HidStatus(
    val configfsMounted: Boolean,
    val availableUdc: String,
    val activeGadget: String,
    val isStandalone: Boolean,
    val boundUdc: String,
    val functions: List<String>,
    val hidg0Present: Boolean,
    val hidg1Present: Boolean,
    val kbdLinked: Boolean = false,
    val mouseLinked: Boolean = false,
    val kbdNode: String = "",
    val mouseNode: String = "",
)

data class ConfigEntry(
    val group: String,
    val key: String,
    val value: String,
) {
    val status: String
        get() = when (value) {
            "y" -> "ON"
            "m" -> "MOD"
            else -> "OFF"
        }
}

data class RuntimeCheck(
    val label: String,
    val ok: Boolean,
    val detail: String,
)

data class KernelDiagnostics(
    val uname: String,
    val configError: String?,
    val runtimeChecks: List<RuntimeCheck>,
    val configEntries: List<ConfigEntry>,
)

data class UsbDeviceInfo(
    val busId: String,
    val vidPid: String,
    val name: String,
    val drivers: List<String>,
    val hasUnbound: Boolean,
)

data class NetInterfaceInfo(
    val name: String,
    val state: String,
    val driver: String,
    val isWifi: Boolean,
)

data class FirmwareMessage(
    val line: String,
    val isWarning: Boolean,
)

data class HardwareDiagnostics(
    val usbDevices: List<UsbDeviceInfo>,
    val netInterfaces: List<NetInterfaceInfo>,
    val acmDevices: List<String>,
    val gamepads: List<String>,
    val unboundWarnings: List<String>,
    val firmwareMessages: List<FirmwareMessage>,
)
