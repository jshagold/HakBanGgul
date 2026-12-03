package com.hak.hakbanggul.feature.marketdata.di

import com.hak.hakbanggul.core.di.FredAuthorizedRetrofit
import com.hak.hakbanggul.core.di.TwelveDataAuthorizedRetrofit
import com.hak.hakbanggul.feature.marketdata.data.FredObservationsApi
import com.hak.hakbanggul.feature.marketdata.data.MarketDataRepositoryImpl
import com.hak.hakbanggul.feature.marketdata.data.MarketDataRulesRepositoryImpl
import com.hak.hakbanggul.feature.marketdata.data.TwelveDataTimeSeriesApi
import com.hak.hakbanggul.feature.marketdata.domain.FetchPacing
import com.hak.hakbanggul.feature.marketdata.domain.MarketDataRepository
import com.hak.hakbanggul.feature.marketdata.domain.MarketDataRulesRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import javax.inject.Singleton
import kotlin.time.Duration.Companion.seconds

@Module
@InstallIn(SingletonComponent::class)
abstract class MarketDataModule {

    @Binds
    @Singleton
    abstract fun bindMarketDataRepository(impl: MarketDataRepositoryImpl): MarketDataRepository

    @Binds
    @Singleton
    abstract fun bindMarketDataRulesRepository(impl: MarketDataRulesRepositoryImpl): MarketDataRulesRepository

    companion object {
        // Twelve Data 무료 요금제의 분당 한도(8)에 맞춘 값. 묶음 하나 7개, 65초 간격, 요청마다 10초 제한
        @Provides
        fun provideFetchPacing(): FetchPacing = FetchPacing(batchSize = 7, batchInterval = 65.seconds, requestTimeout = 10.seconds)

        // 두 Api는 요청에 키를 붙이는 출처별 Retrofit으로 만든다.
        @Provides
        @Singleton
        fun provideTwelveDataTimeSeriesApi(@TwelveDataAuthorizedRetrofit retrofit: Retrofit): TwelveDataTimeSeriesApi =
            retrofit.create(TwelveDataTimeSeriesApi::class.java)

        @Provides
        @Singleton
        fun provideFredObservationsApi(@FredAuthorizedRetrofit retrofit: Retrofit): FredObservationsApi =
            retrofit.create(FredObservationsApi::class.java)
    }
}
