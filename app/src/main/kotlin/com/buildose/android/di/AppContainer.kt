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

  private val okHttpClient: OkHttpClient = ApolloClientProvider.provideOkHttpClient(context)
  private val tokenRepository: TokenRepository = TokenRepositoryImpl(context)
  val authRepository: AuthRepository = AuthRepository(context, tokenRepository, okHttpClient)
  private val apolloClient: ApolloClient = ApolloClientProvider.provideApolloClient(
    context = context,
    tokenRepository = tokenRepository,
    okHttpClient = okHttpClient,
    tokenRefresher = { authRepository.refreshAccessToken() },
  )
  val projectsRepository: ProjectsRepository = ProjectsRepository(apolloClient)
  val catalogRepository: CatalogRepository = CatalogRepository(apolloClient)
  val savedProductsRepository: SavedProductsRepository = SavedProductsRepository(context, catalogRepository)
  val rfqsRepository: RfqsRepository = RfqsRepository(apolloClient)
  val ordersRepository: OrdersRepository = OrdersRepository(apolloClient)
  val accountRepository: AccountRepository = AccountRepository(apolloClient)
}

class BuildoseApplication : Application(), ImageLoaderFactory {
  private var container: AppContainer? = null

  override fun onCreate() {
    super.onCreate()
    if (BuildConfig.DEBUG) {
      Timber.plant(Timber.DebugTree())
    }
    instance = this
    container = AppContainer(this)
  }

  override fun newImageLoader(): ImageLoader {
    return ImageLoader.Builder(this)
      .memoryCache {
        MemoryCache.Builder(this)
          .maxSizePercent(0.25)
          .build()
      }
      .diskCache {
        DiskCache.Builder()
          .directory(cacheDir.resolve("coil_image_cache"))
          .maxSizeBytes(50L * 1024L * 1024L)
          .build()
      }
      .crossfade(150)
      .build()
  }

  companion object {
    lateinit var instance: BuildoseApplication
      private set

    fun getContainer(): AppContainer = instance.container!!
  }
}
