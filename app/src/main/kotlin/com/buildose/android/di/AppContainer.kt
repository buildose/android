package com.buildose.android.di

import android.app.Application
import android.content.Context
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.apollographql.apollo.ApolloClient
import com.buildose.android.BuildConfig
import com.buildose.android.auth.AuthRepository
import com.buildose.android.data.AccountRepository
import com.buildose.android.data.CatalogRepository
import com.buildose.android.data.OrdersRepository
import com.buildose.android.data.ProjectsRepository
import com.buildose.android.data.RfqsRepository
import com.buildose.android.data.SavedProductsRepository
import com.buildose.android.data.TokenRepository
import com.buildose.android.data.TokenRepositoryImpl
import com.buildose.android.graphql.ApolloClientProvider
import okhttp3.OkHttpClient
import timber.log.Timber

class AppContainer(context: Context) {

  private val appContext: Context = context.applicationContext
  private val okHttpClient: OkHttpClient = ApolloClientProvider.provideOkHttpClient(appContext)
  private val tokenRepository: TokenRepository = TokenRepositoryImpl(appContext)
  val authRepository: AuthRepository = AuthRepository(appContext, tokenRepository)
  private val apolloClient: ApolloClient = ApolloClientProvider.provideApolloClient(
    context = appContext,
    tokenRepository = tokenRepository,
    okHttpClient = okHttpClient,
    tokenRefresher = { authRepository.refreshAccessToken() },
  )
  val projectsRepository: ProjectsRepository = ProjectsRepository(apolloClient)
  val catalogRepository: CatalogRepository = CatalogRepository(apolloClient)
  val savedProductsRepository: SavedProductsRepository = SavedProductsRepository(appContext, catalogRepository)
  val rfqsRepository: RfqsRepository = RfqsRepository(apolloClient)
  val ordersRepository: OrdersRepository = OrdersRepository(apolloClient)
  val accountRepository: AccountRepository = AccountRepository(apolloClient)

  fun clearSessionCaches() {
    catalogRepository.clearCaches()
  }
}

class BuildoseApplication : Application(), ImageLoaderFactory {
  private var container: AppContainer? = null
  @Volatile
  private var appImageLoader: ImageLoader? = null

  override fun onCreate() {
    super.onCreate()
    if (BuildConfig.DEBUG) {
      Timber.plant(Timber.DebugTree())
      android.os.StrictMode.setThreadPolicy(
        android.os.StrictMode.ThreadPolicy.Builder()
          .detectDiskReads()
          .detectDiskWrites()
          .detectNetwork()
          .penaltyLog()
          .build(),
      )
      android.os.StrictMode.setVmPolicy(
        android.os.StrictMode.VmPolicy.Builder()
          .detectLeakedSqlLiteObjects()
          .detectLeakedClosableObjects()
          .penaltyLog()
          .build(),
      )
    }
    instance = this
    container = AppContainer(this)
  }

  override fun newImageLoader(): ImageLoader {
    return ImageLoader.Builder(this)
      .memoryCache {
        MemoryCache.Builder(this)
          .maxSizePercent(0.18)
          .build()
      }
      .diskCache {
        DiskCache.Builder()
          .directory(cacheDir.resolve("coil_image_cache"))
          .maxSizeBytes(50L * 1024L * 1024L)
          .build()
      }
      .allowRgb565(true)
      .crossfade(80)
      .build()
      .also { appImageLoader = it }
  }

  override fun onTrimMemory(level: Int) {
    super.onTrimMemory(level)
    if (level >= TRIM_MEMORY_UI_HIDDEN) {
      container?.catalogRepository?.trimCaches()
    }
    if (level >= TRIM_MEMORY_BACKGROUND) {
      appImageLoader?.memoryCache?.clear()
    }
  }

  override fun onLowMemory() {
    super.onLowMemory()
    container?.catalogRepository?.clearCaches()
    appImageLoader?.memoryCache?.clear()
  }

  companion object {
    lateinit var instance: BuildoseApplication
      private set

    fun getContainer(): AppContainer = instance.container!!
  }
}
