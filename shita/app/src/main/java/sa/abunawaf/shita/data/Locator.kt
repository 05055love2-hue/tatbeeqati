package sa.abunawaf.shita.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

sealed class LocError(message: String) : Exception(message) {
    class NoPermission : LocError("ما سمحت للتطبيق بالموقع")
    class Off : LocError("خدمة الموقع مقفلة في جوالك")
    class NotFound : LocError("ما قدرت أحدد موقعك الحين. جرّب مرة ثانية أو اختر مدينتك")
}

object Locator {
    fun allowed(c: Context) = ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    suspend fun find(c: Context): Location {
        if (!allowed(c)) throw LocError.NoPermission()
        val lm = c.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: throw LocError.NotFound()
        if (!LocationManagerCompat.isLocationEnabled(lm)) throw LocError.Off()
        val want = buildList {
            if (Build.VERSION.SDK_INT >= 31) add(LocationManager.FUSED_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            // قبل أندرويد 12 الـ GPS يحتاج إذن الموقع الدقيق، واحنا ما نطلبه
            if (Build.VERSION.SDK_INT >= 31) add(LocationManager.GPS_PROVIDER)
        }.filter { p -> runCatching { lm.isProviderEnabled(p) }.getOrDefault(false) }
        for (p in want) {
            val l = withTimeoutOrNull(12_000) { ask(c, lm, p) }
            if (l != null) return l
        }
        return (want + LocationManager.PASSIVE_PROVIDER).firstNotNullOfOrNull { p -> runCatching { lm.getLastKnownLocation(p) }.getOrNull() } ?: throw LocError.NotFound()
    }

    @SuppressLint("MissingPermission")
    private suspend fun ask(c: Context, lm: LocationManager, p: String): Location? = suspendCancellableCoroutine { k ->
        val sig = CancellationSignal()
        k.invokeOnCancellation { sig.cancel() }
        try {
            LocationManagerCompat.getCurrentLocation(lm, p, sig, ContextCompat.getMainExecutor(c)) { l: Location? -> if (k.isActive) k.resume(l) }
        } catch (e: Exception) {
            if (k.isActive) k.resume(null)
        }
    }
}
