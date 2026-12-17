package ir.azanten.app.di

import ir.azanten.app.data.repository.MediaRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    
    @Binds
    @Singleton
    abstract fun bindMediaRepository(
        mediaRepository: MediaRepository
    ): ir.azanten.app.domain.repository.MediaRepository
}