package com.tejas.passvault.ui.hidden

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.tejas.passvault.VaultViewModel
import com.tejas.passvault.ui.photos.PhotoVaultScreen
import com.tejas.passvault.ui.vault.AddEditEntryScreen
import com.tejas.passvault.ui.vault.EntryDetailScreen
import com.tejas.passvault.ui.vault.VaultListScreen

private sealed interface HiddenMode {
    object Home : HiddenMode
    class Detail(val id: String) : HiddenMode
    class Edit(val id: String?) : HiddenMode
    object Photos : HiddenMode
    object Notes : HiddenMode
}

/**
 * The hidden vault. Its home screen is the very same screen as the main vault (so the two look
 * identical), fed from the hidden vault's separately-encrypted store. Reachable only by drawing
 * the hidden vault's pattern on the login screen.
 */
@Composable
fun HiddenVaultScreen(vm: VaultViewModel, onLock: () -> Unit) {
    val credentials by vm.hiddenCredentials.collectAsState()
    var mode by remember { mutableStateOf<HiddenMode>(HiddenMode.Home) }

    BackHandler(enabled = mode !is HiddenMode.Home) { mode = HiddenMode.Home }

    when (val current = mode) {
        is HiddenMode.Home -> VaultListScreen(
            vm = vm,
            onAddEntry = { mode = HiddenMode.Edit(null) },
            onOpenEntry = { mode = HiddenMode.Detail(it) },
            onOpenSettings = {},
            onViewLoginActivity = {},
            onOpenPhotoVault = { mode = HiddenMode.Photos },
            onLock = onLock,
            hidden = true,
            onOpenNotes = { mode = HiddenMode.Notes }
        )

        is HiddenMode.Detail -> {
            val credential = credentials.firstOrNull { it.id == current.id }
            if (credential == null) {
                LaunchedEffect(Unit) { mode = HiddenMode.Home }
            } else {
                EntryDetailScreen(
                    credential = credential,
                    onBack = { mode = HiddenMode.Home },
                    onEdit = { mode = HiddenMode.Edit(credential.id) },
                    onDelete = {
                        vm.deleteHiddenCredential(credential.id)
                        mode = HiddenMode.Home
                    }
                )
            }
        }

        is HiddenMode.Edit -> AddEditEntryScreen(
            existing = credentials.firstOrNull { it.id == current.id },
            onSave = { credential ->
                vm.saveHiddenCredential(credential)
                mode = HiddenMode.Home
            },
            onBack = { mode = HiddenMode.Home }
        )

        is HiddenMode.Photos -> {
            val photos by vm.hiddenPhotos.collectAsState()
            PhotoVaultScreen(
                photos = photos,
                onAddPhoto = { vm.addHiddenPhoto(it) },
                onDeletePhoto = { vm.deleteHiddenPhoto(it) },
                loadPhotoBytes = { vm.loadHiddenPhotoBytes(it) },
                onBack = { mode = HiddenMode.Home }
            )
        }

        is HiddenMode.Notes -> HiddenNotesScreen(vm = vm, onBack = { mode = HiddenMode.Home })
    }
}
