package com.vikasdubey.unplugg.ui.inbox

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vikasdubey.unplugg.data.db.FilteredNotification
import com.vikasdubey.unplugg.data.repository.NotificationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FilteredInboxViewModel @Inject constructor(
    private val notificationRepository: NotificationRepository
) : ViewModel() {

    val notifications: StateFlow<List<FilteredNotification>> =
        notificationRepository.filteredNotifications
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        // Opening the inbox clears the unseen count driving the home-screen badge.
        viewModelScope.launch { notificationRepository.markAllSeen() }
    }

    fun onDismiss(id: Long) {
        viewModelScope.launch { notificationRepository.dismiss(id) }
    }
}
