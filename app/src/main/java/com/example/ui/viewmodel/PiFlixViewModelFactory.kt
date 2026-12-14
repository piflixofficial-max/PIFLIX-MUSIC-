package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.AppContainer

class PiFlixViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(AuthViewModel::class.java) -> {
                AuthViewModel(container.repository, container.settingsDataStore) as T
            }
            modelClass.isAssignableFrom(LibraryViewModel::class.java) -> {
                LibraryViewModel(
                    repository = container.repository,
                    playerController = container.playerController,
                    settingsDataStore = container.settingsDataStore
                ) as T
            }
            modelClass.isAssignableFrom(PlayerViewModel::class.java) -> {
                PlayerViewModel(
                    appContext = container.appContext,
                    imageLoader = container.networkModule.imageLoader,
                    repository = container.repository,
                    playerController = container.playerController,
                    settingsDataStore = container.settingsDataStore
                ) as T
            }
            modelClass.isAssignableFrom(PartyAndStatsViewModel::class.java) -> {
                PartyAndStatsViewModel(
                    repository = container.repository,
                    playerController = container.playerController
                ) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
