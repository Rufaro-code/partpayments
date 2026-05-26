package com.zimparkspos.mobile.di

import com.zimparkspos.mobile.BuildConfig
import com.zimparkspos.mobile.core.device.DevicePreferences
import com.zimparkspos.mobile.core.network.AuthInterceptor
import com.zimparkspos.mobile.core.network.DynamicUrlInterceptor
import com.zimparkspos.mobile.core.network.SessionExpiredInterceptor
import com.zimparkspos.mobile.data.remote.api.AppSettingsApiService
import com.zimparkspos.mobile.data.remote.api.BookingApiService
import com.zimparkspos.mobile.data.remote.api.PartPaymentApiService
import com.zimparkspos.mobile.data.remote.api.AuthApiService
import com.zimparkspos.mobile.data.remote.api.BankApiService
import com.zimparkspos.mobile.data.remote.api.CashupApiService
import com.zimparkspos.mobile.data.remote.api.CreditNoteApiService
import com.zimparkspos.mobile.data.remote.api.CurrencyApiService
import com.zimparkspos.mobile.data.remote.api.CustomerApiService
import com.zimparkspos.mobile.data.remote.api.DashboardApiService
import com.zimparkspos.mobile.data.remote.api.DeviceApiService
import com.zimparkspos.mobile.data.remote.api.FiscalizationApiService
import com.zimparkspos.mobile.data.remote.api.HsCodeApiService
import com.zimparkspos.mobile.data.remote.api.OnlinePaymentApiService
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
    fun provideDynamicUrlInterceptor(devicePreferences: DevicePreferences): DynamicUrlInterceptor =
        DynamicUrlInterceptor(devicePreferences)

    @Provides @Singleton
    fun provideOkHttpClient(
        loggingInterceptor: HttpLoggingInterceptor,
        authInterceptor: AuthInterceptor,              // AuthInterceptor uses Lazy<TokenRefreshManager>
        sessionExpiredInterceptor: SessionExpiredInterceptor,
        dynamicUrlInterceptor: DynamicUrlInterceptor
    ): OkHttpClient = OkHttpClient.Builder()
        // URL rewrite must come first so downstream interceptors see the correct host
        .addInterceptor(dynamicUrlInterceptor)
        .addInterceptor(authInterceptor)
        .addInterceptor(sessionExpiredInterceptor)
        .addInterceptor(loggingInterceptor)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    @Provides @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient): Retrofit = Retrofit.Builder()
        // BuildConfig.BASE_URL is the compile-time placeholder.
        // DynamicUrlInterceptor swaps in the device-configured URL at request time.
        .baseUrl(BuildConfig.BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    @Provides @Singleton fun provideAppSettingsApiService(r: Retrofit): AppSettingsApiService = r.create(AppSettingsApiService::class.java)
    @Provides @Singleton fun provideBookingApiService(r: Retrofit): BookingApiService = r.create(BookingApiService::class.java)
    @Provides @Singleton fun provideAuthApiService(r: Retrofit): AuthApiService = r.create(AuthApiService::class.java)
    @Provides @Singleton fun provideDashboardApiService(r: Retrofit): DashboardApiService = r.create(DashboardApiService::class.java)
    @Provides @Singleton fun provideShiftApiService(r: Retrofit): ShiftApiService = r.create(ShiftApiService::class.java)
    @Provides @Singleton fun provideCashupApiService(r: Retrofit): CashupApiService = r.create(CashupApiService::class.java)
    @Provides @Singleton fun provideCreditNoteApiService(r: Retrofit): CreditNoteApiService = r.create(CreditNoteApiService::class.java)
    @Provides @Singleton fun provideTransactionApiService(r: Retrofit): TransactionApiService = r.create(TransactionApiService::class.java)
    @Provides @Singleton fun provideProductApiService(r: Retrofit): ProductApiService = r.create(ProductApiService::class.java)
    @Provides @Singleton fun provideCustomerApiService(r: Retrofit): CustomerApiService = r.create(CustomerApiService::class.java)
    @Provides @Singleton fun provideCurrencyApiService(r: Retrofit): CurrencyApiService = r.create(CurrencyApiService::class.java)
    @Provides @Singleton fun provideVatApiService(r: Retrofit): VatApiService = r.create(VatApiService::class.java)
    @Provides @Singleton fun provideFiscalizationApiService(r: Retrofit): FiscalizationApiService = r.create(FiscalizationApiService::class.java)
    @Provides @Singleton fun provideBankApiService(r: Retrofit): BankApiService = r.create(BankApiService::class.java)
    @Provides @Singleton fun provideDeviceApiService(r: Retrofit): DeviceApiService = r.create(DeviceApiService::class.java)
    @Provides @Singleton fun provideQuotationApiService(r: Retrofit): QuotationApiService = r.create(QuotationApiService::class.java)
    @Provides @Singleton fun provideOnlinePaymentApiService(r: Retrofit): OnlinePaymentApiService = r.create(OnlinePaymentApiService::class.java)
    @Provides @Singleton fun provideUserApiService(r: Retrofit): UserApiService = r.create(UserApiService::class.java)
    @Provides @Singleton fun provideHsCodeApiService(r: Retrofit): HsCodeApiService = r.create(HsCodeApiService::class.java)
    @Provides @Singleton fun providePartPaymentApiService(r: Retrofit): PartPaymentApiService = r.create(PartPaymentApiService::class.java)
}