package io.github.secnewt.home.apps

import androidx.compose.runtime.Immutable

/** How the phone is connected, for the status line. */
enum class Connection { WIFI, MOBILE, OFFLINE, UNKNOWN }

enum class BatteryLevel { GOOD, GETTING_LOW, LOW, CHARGING }

/** What the terminal status line shows in place of Android's status bar. */
@Immutable
data class DeviceStatus(
    /** Battery percent, or null until Android has reported it. */
    val battery: Int? = null,
    val charging: Boolean = false,
    val connection: Connection = Connection.UNKNOWN,
    /** Shown while the flashlight is on, so it's never left on by accident. */
    val flashlight: Boolean = false,
    /**
     * A VPN (like Tailscale) is on. Android doesn't say which app runs it, or whether the
     * other end answers, only that one is up.
     */
    val vpn: Boolean = false,
) {
    val batteryLow: Boolean get() = battery != null && battery <= LOW_BATTERY && !charging

    /** How the battery bar is colored, like Android's: green, amber getting low, red low. */
    val batteryLevel: BatteryLevel?
        get() = when {
            battery == null -> null
            charging -> BatteryLevel.CHARGING
            battery <= LOW_BATTERY -> BatteryLevel.LOW
            battery <= GETTING_LOW -> BatteryLevel.GETTING_LOW
            else -> BatteryLevel.GOOD
        }

    /**
     * The pieces of the line, like `[bat 54%]` and `[wifi ●]`, label first. [time] goes
     * first with no label (`[13:22]`), when the big clock isn't on screen.
     */
    fun parts(time: String? = null): List<Pair<String, String>> = buildList {
        if (time != null) add("" to time)
        if (battery != null) {
            val detail = when {
                charging -> " charging"
                batteryLow -> " low"
                else -> ""
            }
            add("bat" to "$battery%$detail")
        }
        when (connection) {
            Connection.WIFI -> add("wifi" to "●")
            Connection.MOBILE -> add("mobile" to "●")
            Connection.OFFLINE -> add("net" to "offline")
            Connection.UNKNOWN -> Unit
        }
        if (vpn) add("vpn" to "●")
        if (flashlight) add("light" to "on")
    }

    /** The same, as a screen reader should say it. */
    fun spoken(time: String? = null): String = buildList {
        if (time != null) add(time)
        if (battery != null) {
            add(
                "Battery $battery percent" + when {
                    charging -> ", charging"
                    batteryLow -> ", low"
                    else -> ""
                },
            )
        }
        when (connection) {
            Connection.WIFI -> add("on Wi-Fi")
            Connection.MOBILE -> add("on mobile data")
            Connection.OFFLINE -> add("offline")
            Connection.UNKNOWN -> Unit
        }
        if (vpn) add("VPN on")
        if (flashlight) add("flashlight on")
    }.joinToString(", ")

    companion object {
        const val LOW_BATTERY = 15
        const val GETTING_LOW = 30
    }
}
