package hu.blu3berry.avalon.core.data.storage

import com.russhwolf.settings.Settings
import com.russhwolf.settings.StorageSettings

// SPIKE (spike/web-target): window.localStorage. NOT secure — any script on the origin can read
// the bearer token (XSS exposure). A real web build needs a decision here (httpOnly cookie
// session via the gateway, or accept localStorage/sessionStorage with a short-lived token).
actual class SecureSettingsFactory {
    actual fun create(): Settings = StorageSettings()
}
