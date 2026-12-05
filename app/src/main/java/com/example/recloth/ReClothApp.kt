package com.example.recloth

import android.app.Application
import android.content.Context
import com.example.recloth.data.auth.AuthRepository
import com.example.recloth.data.auth.FirebaseAuthRepository
import com.example.recloth.data.catalog.AssetCatalogRepository
import com.example.recloth.data.catalog.ProductSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class ReClothApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/** App-wide singletons. Small enough that a DI framework isn't worth it yet. */
class AppContainer(context: Context) {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val catalog: ProductSource = AssetCatalogRepository(context.assets)
    val auth: AuthRepository = FirebaseAuthRepository(context, appScope)
}

val Context.appContainer: AppContainer
    get() = (applicationContext as ReClothApp).container
