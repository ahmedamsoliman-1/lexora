package com.lexora.app.core.network

import android.content.Context
import com.lexora.app.BuildConfig
import com.lexora.app.core.storage.SecureStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Named
import javax.inject.Singleton
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import okhttp3.MediaType.Companion.toMediaType

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    @Named("auth")
    fun provideAuthStore(@ApplicationContext context: Context): SecureStore =
        SecureStore(context, "lexora_auth")

    @Provides
    @Singleton
    @Named("cookies")
    fun provideCookieStore(@ApplicationContext context: Context): SecureStore =
        SecureStore(context, "lexora_cookies")

    @Provides
    @Singleton
    fun provideCookieJar(@Named("cookies") store: SecureStore): PersistentCookieJar =
        PersistentCookieJar(store)

    @Provides
    @Singleton
    fun provideOkHttpClient(cookieJar: PersistentCookieJar): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
        }
        return OkHttpClient.Builder()
            .cookieJar(cookieJar)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("Accept", "application/json")
                    .header("User-Agent", "Lexora-Android/${BuildConfig.APP_VERSION}")
                    .build()
                chain.proceed(request)
            }
            .addInterceptor(logging)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(client: OkHttpClient): Retrofit {
        val baseUrl = (BuildConfig.API_BASE_URL.ifBlank { EmptyBaseUrl }).asBaseUrl()
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(NetworkJson.asConverterFactory("application/json".toMediaType()))
            .build()
    }

    @Provides
    @Singleton
    fun provideLexoraApi(retrofit: Retrofit): LexoraApi = retrofit.create(LexoraApi::class.java)
}
