package com.minimalist.wavelauncher.ui.search

import android.app.SearchManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SubdirectoryArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.minimalist.wavelauncher.domain.model.AppItem
import com.minimalist.wavelauncher.domain.model.AppShortcutItem
import com.minimalist.wavelauncher.domain.model.ContactSearchItem
import com.minimalist.wavelauncher.domain.model.LauncherSettings
import com.minimalist.wavelauncher.domain.model.UniversalSearchState
import com.minimalist.wavelauncher.ui.components.AppRowItem

@Composable
fun UniversalSearchOverlay(
    searchState: UniversalSearchState,
    recentOrSuggestedApps: List<AppItem>,
    settings: LauncherSettings,
    getCachedIcon: (AppItem, LauncherSettings) -> ImageBitmap?,
    loadIconAsync: suspend (AppItem, LauncherSettings) -> ImageBitmap?,
    onQueryChange: (String) -> Unit,
    onLaunchApp: (AppItem) -> Unit,
    onLaunchAppWithBounds: ((AppItem, Rect?, Bundle?) -> Unit)? = null,
    onLongPressApp: (AppItem) -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onOpenLauncherSettings: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE80A101A))
            .statusBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            OutlinedTextField(
                value = searchState.query,
                onValueChange = onQueryChange,
                singleLine = true,
                placeholder = {
                    Text(
                        text = "Apps, atalhos, contatos ou cálculo (ex: 25*4)…",
                        color = Color.White.copy(alpha = 0.55f)
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onOpenLauncherSettings != null) {
                            IconButton(onClick = {
                                onDismiss()
                                onOpenLauncherSettings()
                            }) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = "Configurações do Wave",
                                    tint = Color.White.copy(alpha = 0.75f)
                                )
                            }
                        }
                        IconButton(onClick = {
                            if (searchState.query.isNotEmpty()) {
                                onQueryChange("")
                            } else {
                                onDismiss()
                            }
                        }) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Fechar",
                                tint = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(
                    onGo = {
                        val topApp = searchState.matchingApps.firstOrNull()
                        if (topApp != null) {
                            onLaunchApp(topApp)
                        } else if (searchState.query.isNotBlank()) {
                            openWebSearch(context, searchState.query)
                            onDismiss()
                        }
                    }
                ),
                shape = RoundedCornerShape(28.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedContainerColor = Color.White.copy(alpha = 0.08f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.06f),
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.18f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )

            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // 1. Inline Calculator Result Card
                searchState.calculatorResult?.let { calc ->
                    item(key = "calc_result") {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    copyToClipboard(context, calc.formattedValue)
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.Calculate,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "${calc.expression} =",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White.copy(alpha = 0.7f)
                                        )
                                        Text(
                                            text = calc.formattedValue,
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = "Copiar resultado",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                // 2. Empty query -> quick access apps
                if (searchState.query.isBlank()) {
                    item(key = "suggested_header") {
                        SectionLabel("Acesso rápido")
                    }
                    itemsIndexed(
                        items = recentOrSuggestedApps.take(8),
                        key = { _, it -> "quick_${it.componentKey}" }
                    ) { index, app ->
                        AppRowItem(
                            app = app,
                            settings = settings,
                            foregroundColor = Color.White,
                            staggerIndex = index,
                            getCachedIcon = getCachedIcon,
                            loadIconAsync = loadIconAsync,
                            onClick = { onLaunchApp(app) },
                            onClickWithBounds = if (onLaunchAppWithBounds != null) {
                                { rect, opts -> onLaunchAppWithBounds(app, rect, opts) }
                            } else null,
                            onLongClick = { onLongPressApp(app) },
                            modifier = Modifier.animateItem()
                        )
                    }
                } else {
                    // 3. Matching Installed Apps
                    if (searchState.matchingApps.isNotEmpty()) {
                        item(key = "apps_header") {
                            SectionLabel("Aplicativos")
                        }
                        itemsIndexed(
                            items = searchState.matchingApps,
                            key = { _, it -> "app_${it.componentKey}" }
                        ) { index, app ->
                            AppRowItem(
                                app = app,
                                settings = settings,
                                foregroundColor = Color.White,
                                staggerIndex = index,
                                getCachedIcon = getCachedIcon,
                                loadIconAsync = loadIconAsync,
                                onClick = { onLaunchApp(app) },
                                onClickWithBounds = if (onLaunchAppWithBounds != null) {
                                    { rect, opts -> onLaunchAppWithBounds(app, rect, opts) }
                                } else null,
                                onLongClick = { onLongPressApp(app) },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }

                    // 4. Matching App Shortcuts
                    if (searchState.matchingShortcuts.isNotEmpty()) {
                        item(key = "shortcuts_header") {
                            SectionLabel("Atalhos de apps")
                        }
                        items(
                            items = searchState.matchingShortcuts,
                            key = { "sc_${it.packageName}_${it.id}" }
                        ) { sc ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onLaunchShortcut(sc) }
                                    .padding(horizontal = 16.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.SubdirectoryArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column {
                                    Text(
                                        text = sc.shortLabel,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White
                                    )
                                    Text(
                                        text = sc.appLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.6f)
                                    )
                                }
                            }
                        }
                    }

                    // 5. Matching Contacts
                    if (searchState.matchingContacts.isNotEmpty()) {
                        item(key = "contacts_header") {
                            SectionLabel("Contatos")
                        }
                        items(
                            items = searchState.matchingContacts,
                            key = { "contact_${it.id}" }
                        ) { contact ->
                            ContactResultRow(
                                contact = contact,
                                onClick = {
                                    openContact(context, contact)
                                    onDismiss()
                                }
                            )
                        }
                    }

                    // 6. Web Search Shortcut
                    item(key = "web_search_action") {
                        Spacer(modifier = Modifier.height(6.dp))
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = Color.White.copy(alpha = 0.08f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    openWebSearch(context, searchState.query)
                                    onDismiss()
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.Public,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Text(
                                        text = "Buscar \"${searchState.query.trim()}\" na Web",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = Color.White
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = Color.White.copy(alpha = 0.55f),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
    )
}

@Composable
private fun ContactResultRow(
    contact: ContactSearchItem,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.Person,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column {
            Text(
                text = contact.displayName,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )
            if (!contact.phoneNumber.isNullOrBlank()) {
                Text(
                    text = contact.phoneNumber,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.65f)
                )
            }
        }
    }
}

private fun copyToClipboard(context: Context, value: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Resultado", value))
    Toast.makeText(context, "Copiado: $value", Toast.LENGTH_SHORT).show()
}

private fun openContact(context: Context, contact: ContactSearchItem) {
    val uri = ContactsContract.Contacts.getLookupUri(contact.id, contact.lookupKey)
    val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }.onFailure {
        contact.phoneNumber?.let { phone ->
            val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(dial) }
        }
    }
}

private fun openWebSearch(context: Context, query: String) {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return
    val searchIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
        putExtra(SearchManager.QUERY, trimmed)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(searchIntent) }.onFailure {
        val browserUrl = "https://www.google.com/search?q=${Uri.encode(trimmed)}"
        val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(browserUrl))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(browserIntent) }
    }
}
