package com.zimparkspos.mobile.di

import com.zimparkspos.mobile.BuildConfig
import com.zimparkspos.mobile.core.network.AuthInterceptor
import com.zimparkspos.mobile.core.network.SessionExpiredInterceptor
import com.zimparkspos.mobile.data.remote.api.AuthApiService
import com.zimparkspos.mobile.data.remote.api.BankApiService
import com.zimparkspos.mobile.data.remote.api.CashupApiService
import com.zimparkspos.mobile.data.remote.api.CreditNoteApiService
import com.zimparkspos.mobile.data.remote.api.CurrencyApiService
import com.zimparkspos.mobile.data.remote.api.CustomerApiService
import com.zimparkspos.mobile.data.remote.api.DashboardApiService
import com.zimparkspos.mobile.data.remote.api.DeviceApiService
import com.zimparkspos.mobile.data.remote.api.FiscalizationApiService
import com.zimparkspos.mobile.data.remote.api.ProductApiService
import com.zimparkspos.mobile.data.remote.api.QuotationApiService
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

    @Provides @Singleton
    fun provideLoggingInterceptor(): HttpLoggingInterceptor =
        HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY }

    @Provides @Singleton
    fun provideSessionExpiredInterceptor(): SessionExpiredInterceptor =
        SessionExpiredInterceptor()

    @Provides @Singleton
    fun provideOkHttpClient(
        loggingInterceptor: HttpLoggingInterceptor,
        authInterceptor: AuthInterceptor,
        sessionExpiredInterceptor: SessionExpiredInterceptor
    ): OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .addInterceptor(sessionExpiredInterceptor)
        .addInterceptor(loggingInterceptor)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    @Provides @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient): Retrofit = Retrofit.Builder()
        .baseUrl(BuildConfig.BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    @Provides @Singleton
    fun provideAuthApiService(retrofit: Retrofit): AuthApiService =
        retrofit.create(AuthApiService::class.java)

    @Provides @Singleton
    fun provideDashboardApiService(retrofit: Retrofit): DashboardApiService =
        retrofit.create(DashboardApiService::class.java)

    @Provides @Singleton
    fun provideShiftApiService(retrofit: Retrofit): ShiftApiService =
        retrofit.create(ShiftApiService::class.java)

    @Provides @Singleton
    fun provideCashupApiService(retrofit: Retrofit): CashupApiService =
        retrofit.create(CashupApiService::class.java)

    @Provides @Singleton
    fun provideCreditNoteApiService(retrofit: Retrofit): CreditNoteApiService =
        retrofit.create(CreditNoteApiService::class.java)

    @Provides @Singleton
    fun provideTransactionApiService(retrofit: Retrofit): TransactionApiService =
        retrofit.create(TransactionApiService::class.java)

    @Provides @Singleton
    fun provideProductApiService(retrofit: Retrofit): ProductApiService =
        retrofit.create(ProductApiService::class.java)

    @Provides @Singleton
    fun provideCustomerApiService(retrofit: Retrofit): CustomerApiService =
        retrofit.create(CustomerApiService::class.java)

    @Provides @Singleton
    fun provideCurrencyApiService(retrofit: Retrofit): CurrencyApiService =
        retrofit.create(CurrencyApiService::class.java)

    @Provides @Singleton
    fun provideVatApiService(retrofit: Retrofit): VatApiService =
        retrofit.create(VatApiService::class.java)

    @Provides @Singleton
    fun provideFiscalizationApiService(retrofit: Retrofit): FiscalizationApiService =
        retrofit.create(FiscalizationApiService::class.java)

    @Provides @Singleton
    fun provideBankApiService(retrofit: Retrofit): BankApiService =
        retrofit.create(BankApiService::class.java)

    @Provides @Singleton
    fun provideDeviceApiService(retrofit: Retrofit): DeviceApiService =
        retrofit.create(DeviceApiService::class.java)

    @Provides @Singleton
    fun provideQuotationApiService(retrofit: Retrofit): QuotationApiService =
        retrofit.create(QuotationApiService::class.java)
}
