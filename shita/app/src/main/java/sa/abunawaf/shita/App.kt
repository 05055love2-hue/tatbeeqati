package sa.abunawaf.shita

import android.app.Application
import sa.abunawaf.shita.data.CityDb
import sa.abunawaf.shita.data.Repo
import sa.abunawaf.shita.data.Store

/** الشتاء • برمجة أبو نواف */
class App : Application() {
    val store by lazy { Store(this) }
    val repo by lazy { Repo(store) }
    val cities by lazy { CityDb(this) }
}
