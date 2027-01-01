package com.chao.mandarin.data.ai

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AiBindingsModule {
    @Binds
    @Singleton
    abstract fun bindLlmGateway(impl: DefaultLlmGateway): LlmGateway
}
