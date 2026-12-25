package com.music.bitchord.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.music.bitchord.R
import com.music.bitchord.auth.GoogleAccountSession
import com.music.bitchord.auth.YouTubeProfile
import com.music.bitchord.ui.icons.SfIcons

/**
 * Drunova: the account panel. It rises from the bottom with the account in use
 * large in the middle, every other profile as a circle in a strip that ends in
 * "add", and the two remaining actions as tiles side by side. Managing turns
 * the strip into a list with a sign-out on each account.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountProfileSelector(
    accounts: List<GoogleAccountSession>,
    activeAccountId: String?,
    activeProfileId: String?,
    onSelect: (GoogleAccountSession, YouTubeProfile) -> Unit,
    onAddAccount: () -> Unit,
    onRemoveAccount: (GoogleAccountSession) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    var managing by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val profiles = accounts.flatMap { account -> account.profiles.map { account to it } }
    fun active(account: GoogleAccountSession, profile: YouTubeProfile) =
        account.accountId == activeAccountId && profile.profileId == activeProfileId
    val current = profiles.firstOrNull { (account, profile) -> active(account, profile) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = scheme.surface,
        contentColor = scheme.onSurface,
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .size(38.dp, 4.dp)
                    .clip(CircleShape)
                    .background(scheme.onSurfaceVariant.copy(alpha = 0.5f)),
            )
        },
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(12.dp))
            ProfileFace(current?.second, 84.dp, ringed = true)
            Spacer(Modifier.height(12.dp))
            Text(
                current?.second?.name ?: stringResource(R.string.not_signed_in),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            current?.let { (account, profile) ->
                // The handle, and the address too when it says something else.
                val lines = listOf(profileKind(profile), account.email)
                    .filter { it.isNotBlank() }.distinct()
                Text(
                    lines.joinToString("  ·  "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 2.dp),
                )
            }

            Text(
                stringResource(if (managing) R.string.manage_accounts else R.string.switch_account),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 22.dp, bottom = 10.dp),
            )
            if (managing) {
                profiles.forEach { (account, profile) ->
                    ManagedRow(account, profile) { onRemoveAccount(account) }
                }
            } else {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    profiles.forEach { (account, profile) ->
                        val selected = active(account, profile)
                        val description = profile.name + ". " +
                            stringResource(if (selected) R.string.selected_account else R.string.switch_account)
                        StripItem(profile.name, description, { onSelect(account, profile); onDismiss() }) {
                            ProfileFace(profile, 56.dp, ringed = selected)
                            if (selected) {
                                Box(
                                    Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(scheme.onSurface),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(SfIcons.Check, null, Modifier.size(11.dp), tint = scheme.surface)
                                }
                            }
                        }
                    }
                    val add = stringResource(R.string.add_account)
                    StripItem(add, add, onAddAccount) {
                        Box(
                            Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, scheme.onSurfaceVariant, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) { Icon(SfIcons.Add, null, Modifier.size(22.dp)) }
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PanelTile(
                    if (managing) SfIcons.Check else SfIcons.Groups,
                    stringResource(if (managing) R.string.done else R.string.manage_accounts),
                    Modifier.weight(1f),
                ) { managing = !managing }
                PanelTile(SfIcons.Settings, stringResource(R.string.settings), Modifier.weight(1f), onOpenSettings)
            }
        }
    }
}

@Composable
private fun profileKind(profile: YouTubeProfile): String = profile.handle.ifBlank {
    stringResource(if (profile.isBrandAccount) R.string.brand_account else R.string.personal)
}

@Composable
private fun ProfileFace(profile: YouTubeProfile?, size: Dp, ringed: Boolean) {
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier
            .size(size)
            .then(if (ringed) Modifier.border(2.dp, scheme.onSurface, CircleShape).padding(5.dp) else Modifier)
            .clip(CircleShape)
            .background(scheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (profile?.avatar != null) {
            AsyncImage(profile.avatar, null, Modifier.size(size), contentScale = ContentScale.Crop)
        } else {
            Icon(SfIcons.Person, null, Modifier.size(size * 0.45f), tint = scheme.onSurfaceVariant)
        }
    }
}

/** A circle with its name under it; the strip's one shape. */
@Composable
private fun StripItem(
    label: String,
    description: String,
    onClick: () -> Unit,
    face: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    Column(
        Modifier
            .width(92.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(content = face)
        Spacer(Modifier.height(8.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ManagedRow(account: GoogleAccountSession, profile: YouTubeProfile, onRemove: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProfileFace(profile, 42.dp, ringed = false)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(profile.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                account.email.ifBlank { profileKind(profile) },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            stringResource(R.string.sign_out),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier
                .clip(CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f), CircleShape)
                .clickable(role = Role.Button, onClick = onRemove)
                .padding(horizontal = 14.dp, vertical = 9.dp),
        )
    }
}

@Composable
private fun PanelTile(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
    ) {
        Icon(icon, null, Modifier.size(22.dp))
        Spacer(Modifier.height(14.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
