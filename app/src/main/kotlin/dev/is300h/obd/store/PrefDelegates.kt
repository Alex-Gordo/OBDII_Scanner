package dev.is300h.obd.store

import android.content.SharedPreferences
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/** A property kept in SharedPreferences. It is read on every access and saved in the background. */
internal class Pref<T>(
    private val prefs: SharedPreferences,
    private val read: SharedPreferences.() -> T,
    private val write: SharedPreferences.Editor.(T) -> Unit,
) : ReadWriteProperty<Any, T> {
    override fun getValue(thisRef: Any, property: KProperty<*>): T = prefs.read()

    override fun setValue(thisRef: Any, property: KProperty<*>, value: T) {
        prefs.edit().apply { write(value) }.apply()
    }
}

internal fun SharedPreferences.boolean(key: String, default: Boolean) =
    Pref(this, { getBoolean(key, default) }, { putBoolean(key, it) })

internal fun SharedPreferences.float(key: String, default: Float) =
    Pref(this, { getFloat(key, default) }, { putFloat(key, it) })

internal fun SharedPreferences.int(key: String, default: Int) =
    Pref(this, { getInt(key, default) }, { putInt(key, it) })

internal fun SharedPreferences.string(key: String, default: String) =
    Pref(this, { getString(key, default) ?: default }, { putString(key, it) })

internal fun SharedPreferences.optionalString(key: String) =
    Pref<String?>(this, { getString(key, null) }, { putString(key, it) })

/** Float to Double through text: 0.3f.toDouble() is 0.30000001192092896, which users saw in the text fields. */
internal fun SharedPreferences.getDecimal(key: String, default: Float): Double =
    getFloat(key, default).toString().toDouble()
