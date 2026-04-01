package com.zimparkspos.mobile.di
import com.zimparkspos.mobile.BuildConfig
import com.zimparkspos.mobile.core.network.AuthInterceptor
import com.zimparkspos.mobile.core.network.SessionExpiredInterceptor
import com.zimparkspos.mobile.data.remote.api.AuthApiService
import com.zimparkspos.mobile.data.remote.api.CreditNoteApiService
import com.zimparkspos.mobile.data.remote.api.CurrencyApiService
import com.zimparkspos.mobile.data.remote.api.CustomerApiService
import com.zimparkspos.mobile.data.remote.api.DashboardApiService
import com.zimparkspos.mobile.data.remote.api.ProductApiService
import com.zimparkspos.mobile.data.remote.api.ShiftApiService
import com.zimparkspos.mobile.data.remote.api.TransactionApiService
import com.zimparkspos.mobile.data.remote.api.UserApiService
import com.zimparkspos.mobile.data.remote.api.VatApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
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
    fun provideLoggingInterceptor(): HttpLoggingInterceptor {
        return HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
    }

    @Provides
    @Singleton
    fun provideSessionExpiredInterceptor(): SessionExpiredInterceptor {
        return SessionExpiredInterceptor()
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        authInterceptor: AuthInterceptor,
        sessionExpiredInterceptor: SessionExpiredInterceptor,
        loggingInterceptor: HttpLoggingInterceptor
    ): OkHttpClient {
        return OkHttpClient.Builder()
            .addInterceptor(authInterceptor)            // ← Attach JWT
            .addInterceptor(sessionExpiredInterceptor)  // ← Handle 401
            .addInterceptor(loggingInterceptor)         // ← Log requests
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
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
    fun provideAuthApiService(retrofit: Retrofit): AuthApiService {
        return retrofit.create(AuthApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideDashboardApiService(retrofit: Retrofit): DashboardApiService {
        return retrofit.create(DashboardApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideShiftApiService(retrofit: Retrofit): ShiftApiService {
        return retrofit.create(ShiftApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideCreditNoteApiService(retrofit: Retrofit): CreditNoteApiService {
        return retrofit.create(CreditNoteApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideTransactionApiService(retrofit: Retrofit): TransactionApiService {
        return retrofit.create(TransactionApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideUserApiService(retrofit: Retrofit): UserApiService {
        return retrofit.create(UserApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideProductApiService(retrofit: Retrofit): ProductApiService {
        return retrofit.create(ProductApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideCustomerApiService(retrofit: Retrofit): CustomerApiService {
        return retrofit.create(CustomerApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideCurrencyApiService(retrofit: Retrofit): CurrencyApiService {
        return retrofit.create(CurrencyApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideVatApiService(retrofit: Retrofit): VatApiService {
        return retrofit.create(VatApiService::class.java)
    }
}