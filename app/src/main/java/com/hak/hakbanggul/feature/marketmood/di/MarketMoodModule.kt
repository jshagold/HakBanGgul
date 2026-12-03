package com.hak.hakbanggul.feature.marketmood.di

import com.hak.hakbanggul.feature.marketmood.data.MoodRulesRepositoryImpl
import com.hak.hakbanggul.feature.marketmood.domain.MoodRulesRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class MarketMoodModule {

    @Binds
    @Singleton
    abstract fun bindMoodRulesRepository(impl: MoodRulesRepositoryImpl): MoodRulesRepository
}
