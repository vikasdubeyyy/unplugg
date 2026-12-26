package com.vikasdubey.unplugg.ui.features

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import com.vikasdubey.unplugg.R

@Composable
fun FavouritesScreen(
    onBack: () -> Unit,
    viewModel: AppManagementViewModel = hiltViewModel()
) {
    val favourites by viewModel.favourites.collectAsState()

    FeatureDetailScaffold(
        title = stringResource(R.string.favourites_title),
        description = stringResource(R.string.favourites_description),
        onBack = onBack
    ) {
        if (favourites.isEmpty()) {
            EmptyState(stringResource(R.string.favourites_empty))
        } else {
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(favourites, key = { it.packageName }) { app ->
                    AppRow(displayName = app.displayName) {
                        TextButton(onClick = { viewModel.onToggleFavourite(app.packageName) }) {
                            Text(stringResource(R.string.favourites_remove))
                        }
                    }
                }
            }
        }
    }
}
