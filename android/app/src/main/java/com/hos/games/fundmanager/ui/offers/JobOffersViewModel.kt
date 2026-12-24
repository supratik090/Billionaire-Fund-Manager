package com.hos.games.fundmanager.ui.offers

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.hos.games.fundmanager.data.local.JobOfferEntity
import com.hos.games.fundmanager.data.local.ObjectiveEntity
import com.hos.games.fundmanager.data.repository.JobOfferRepository
import com.hos.games.fundmanager.data.repository.ObjectiveRepository
import kotlinx.coroutines.launch

class JobOffersViewModel(
    private val repository: JobOfferRepository,
    private val objectiveRepository: ObjectiveRepository
) : ViewModel() {

    var offers by mutableStateOf<List<JobOfferEntity>>(emptyList())
        private set

    var isLoading by mutableStateOf(true)
        private set

    var playerStars by mutableIntStateOf(0)
        private set

    fun updatePlayerStars(stars: Int) {
        playerStars = stars
    }

    var selectedOffer by mutableStateOf<JobOfferEntity?>(null)
        private set

    var acceptedOffer by mutableStateOf<JobOfferEntity?>(null)
        private set

    var assignedObjectives by mutableStateOf<List<ObjectiveEntity>>(emptyList())
        private set

    init {
        loadOffers()
    }

    fun loadOffers() {
        isLoading = true
        viewModelScope.launch {
            offers = repository.getOffers()
            isLoading = false
        }
    }

    fun selectOffer(offer: JobOfferEntity) {
        selectedOffer = offer
    }

    fun acceptOffer(offer: JobOfferEntity, onReady: () -> Unit) {
        if (playerStars < offer.unlockStarsRequired) return
        viewModelScope.launch {
            acceptedOffer = offer
            assignedObjectives = objectiveRepository.pickRandomInitialObjectives(
                riskAppetite = offer.riskAppetite,
                count = 5
            )
            onReady()
        }
    }

    fun clearAcceptedOffer() {
        acceptedOffer = null
        assignedObjectives = emptyList()
    }

    class Factory(
        private val repository: JobOfferRepository,
        private val objectiveRepository: ObjectiveRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return JobOffersViewModel(repository, objectiveRepository) as T
        }
    }
}
