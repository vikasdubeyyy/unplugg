package com.vikasdubey.unplugg.ui.features

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vikasdubey.unplugg.data.repository.AppRepository
import com.vikasdubey.unplugg.data.repository.FolderRepository
import com.vikasdubey.unplugg.data.repository.buildFoldersWithApps
import com.vikasdubey.unplugg.domain.model.FolderWithApps
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FoldersViewModel @Inject constructor(
    private val folderRepository: FolderRepository,
    appRepository: AppRepository
) : ViewModel() {

    /**
     * Uses the raw installed-app list rather than Home's filtered one, on purpose: this screen shows
     * how many apps a folder holds, and a count that silently dropped hidden apps would make a folder
     * look emptier than it is while the user is deciding whether to delete it.
     */
    val folders: StateFlow<List<FolderWithApps>> = combine(
        folderRepository.folders,
        folderRepository.folderApps,
        appRepository.installedApps
    ) { folders, memberships, apps ->
        buildFoldersWithApps(folders, memberships, apps)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onCreateFolder(name: String) {
        viewModelScope.launch { folderRepository.createFolder(name) }
    }

    fun onRenameFolder(folderId: Long, newName: String) {
        viewModelScope.launch {
            val folder = folderRepository.folderById(folderId) ?: return@launch
            folderRepository.renameFolder(folder, newName)
        }
    }

    /** The apps inside stay installed and simply become unfiled. */
    fun onDeleteFolder(folderId: Long) {
        viewModelScope.launch { folderRepository.deleteFolder(folderId) }
    }
}
