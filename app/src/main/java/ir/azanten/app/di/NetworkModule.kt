package ir.azanten.app.di

import android.content.Context
import ir.azanten.app.BuildConfig
import ir.azanten.app.data.remote.api.AzAntenApiService
import ir.azanten.app.data.remote.api.HomeFlixApiService
import ir.azanten.app.data.remote.api.auth.AuthInterceptor
import ir.azanten.app.data.remote.api.auth.KeycloakApiService
import ir.azanten.app.data.remote.api.auth.TokenAuthenticator
import ir.azanten.app.data.remote.api.auth.TvAuthApiService
import ir.azanten.app.util.NetworkMonitor
import ir.azanten.app.util.ServerFailoverInterceptor
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideConnectionPool(): ConnectionPool {
        return ConnectionPool(8, 5, TimeUnit.MINUTES)
    }

    @Provides
    @Singleton
    fun provideNetworkMonitor(@ApplicationContext context: Context): NetworkMonitor {
        return NetworkMonitor(context)
    }

    @Provides
    @Singleton
    fun provideHttpLoggingInterceptor(): HttpLoggingInterceptor {
        return HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
        }
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        connectionPool: ConnectionPool,
        loggingInterceptor: HttpLoggingInterceptor,
        authInterceptor: AuthInterceptor,
        tokenAuthenticator: TokenAuthenticator
    ): OkHttpClient {
        return OkHttpClient.Builder()
            .connectionPool(connectionPool)
            .addInterceptor(authInterceptor)
            .authenticator(tokenAuthenticator)
            .addInterceptor(ServerFailoverInterceptor())
            .addInterceptor(loggingInterceptor)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient): Retrofit {
        return Retrofit.Builder()
            .baseUrl(BuildConfig.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideAzAntenApiService(retrofit: Retrofit): AzAntenApiService {
        return retrofit.create(AzAntenApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideHomeFlixApiService(retrofit: Retrofit): HomeFlixApiService {
        return retrofit.create(HomeFlixApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideTvAuthApiService(retrofit: Retrofit): TvAuthApiService {
        return retrofit.create(TvAuthApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideKeycloakApiService(
        loggingInterceptor: HttpLoggingInterceptor
    ): KeycloakApiService {
        val keycloakOkHttpClient = OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()

        val keycloakRetrofit = Retrofit.Builder()
            .baseUrl("https://keycloak.azanten.ir/realms/az-anten/")
            .client(keycloakOkHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        return keycloakRetrofit.create(KeycloakApiService::class.java)
    }
}
