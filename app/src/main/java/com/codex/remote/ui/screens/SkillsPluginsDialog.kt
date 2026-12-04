package com.codex.remote.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.codex.remote.domain.AppUiState
import com.codex.remote.domain.RemotePlugin
import com.codex.remote.domain.RemoteSkill
import com.codex.remote.ui.theme.CodexRadius
import com.codex.remote.ui.theme.CodexSpacing

private enum class CatalogTab { SKILLS, PLUGINS }

@Composable
internal fun SkillsPluginsDialog(
    state: AppUiState,
    onDismiss: () -> Unit,
    onReloadSkills: () -> Unit,
    onLoadPluginCatalog: () -> Unit,
    onSetSkillEnabled: (RemoteSkill, Boolean) -> Unit,
    onInstallPlugin: (RemotePlugin) -> Unit,
    onUninstallPlugin: (RemotePlugin) -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(CatalogTab.SKILLS) }
    var query by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(tab) {
        if (tab == CatalogTab.PLUGINS && state.marketplacePlugins.isEmpty()) {
            onLoadPluginCatalog()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                Modifier.fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                Row(
                    Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "关闭 Skills 与插件")
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Skills 与插件", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${state.skills.size} 个 Skills · ${state.plugins.size} 个已安装插件",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = {
                            if (tab == CatalogTab.SKILLS) onReloadSkills() else onLoadPluginCatalog()
                        },
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "刷新")
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = tab == CatalogTab.SKILLS,
                        onClick = { tab = CatalogTab.SKILLS },
                        label = { Text("Skills") },
                        leadingIcon = { Icon(Icons.Outlined.Psychology, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    )
                    FilterChip(
                        selected = tab == CatalogTab.PLUGINS,
                        onClick = { tab = CatalogTab.PLUGINS },
                        label = { Text("插件") },
                        leadingIcon = { Icon(Icons.Outlined.Extension, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    )
                }
                HorizontalDivider()
                when (tab) {
                    CatalogTab.SKILLS -> SkillsList(
                        state = state,
                        query = query,
                        onQueryChange = { query = it },
                        onSetEnabled = onSetSkillEnabled,
                    )
                    CatalogTab.PLUGINS -> PluginsList(
                        state = state,
                        query = query,
                        onQueryChange = { query = it },
                        onLoadCatalog = onLoadPluginCatalog,
                        onInstall = onInstallPlugin,
                        onUninstall = onUninstallPlugin,
                    )
                }
            }
        }
    }
}

@Composable
private fun SkillsList(
    state: AppUiState,
    query: String,
    onQueryChange: (String) -> Unit,
    onSetEnabled: (RemoteSkill, Boolean) -> Unit,
) {
    val filtered = remember(state.skills, query) {
        val normalized = query.trim()
        if (normalized.isEmpty()) state.skills
        else state.skills.filter {
            it.name.contains(normalized, true) ||
                it.displayName.contains(normalized, true) ||
                it.description.contains(normalized, true)
        }
    }
    Column(Modifier.fillMaxSize()) {
        CatalogSearch(query, onQueryChange, "搜索 Skills")
        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("没有匹配的 Skills", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = CodexSpacing.pageGutter, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(filtered, key = { "${it.name}\u0000${it.path}" }) { skill ->
                    SkillCard(skill, onSetEnabled)
                }
            }
        }
    }
}

@Composable
private fun SkillCard(skill: RemoteSkill, onSetEnabled: (RemoteSkill, Boolean) -> Unit) {
    Surface(
        shape = RoundedCornerShape(CodexRadius.card),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Psychology, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(skill.displayName, style = MaterialTheme.typography.bodyLarge)
                Text(
                    skill.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    skill.path,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Switch(
                checked = skill.enabled,
                onCheckedChange = { onSetEnabled(skill, it) },
            )
        }
    }
}

@Composable
private fun PluginsList(
    state: AppUiState,
    query: String,
    onQueryChange: (String) -> Unit,
    onLoadCatalog: () -> Unit,
    onInstall: (RemotePlugin) -> Unit,
    onUninstall: (RemotePlugin) -> Unit,
) {
    val normalized = query.trim()
    val installed = remember(state.plugins, normalized) {
        state.plugins.filter {
            normalized.isEmpty() ||
                it.displayName.contains(normalized, true) ||
                it.description.contains(normalized, true)
        }
    }
    val marketplace = remember(state.marketplacePlugins, normalized) {
        state.marketplacePlugins.filter {
            !it.installed && (
                normalized.isEmpty() ||
                    it.displayName.contains(normalized, true) ||
                    it.description.contains(normalized, true)
                )
        }
    }
    Column(Modifier.fillMaxSize()) {
        CatalogSearch(query, onQueryChange, "搜索插件市场")
        if (state.isPluginCatalogLoading && state.marketplacePlugins.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(Modifier.size(26.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.height(10.dp))
                    Text("正在读取插件市场…")
                }
            }
            return@Column
        }
        if (!state.pluginCatalogError.isNullOrBlank()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    state.pluginCatalogError,
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
                TextButton(onClick = onLoadCatalog) { Text("重试") }
            }
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = CodexSpacing.pageGutter, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { CatalogSectionLabel("已安装") }
            if (installed.isEmpty()) {
                item {
                    Text(
                        "还没有安装插件",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 10.dp),
                    )
                }
            } else {
                items(installed, key = { "installed-${it.id}" }) { plugin ->
                    PluginCard(
                        plugin = plugin,
                        installed = true,
                        busy = state.isPluginActionRunning,
                        onInstall = { onInstall(plugin) },
                        onUninstall = { onUninstall(plugin) },
                    )
                }
            }
            item { CatalogSectionLabel("插件市场") }
            if (marketplace.isEmpty()) {
                item {
                    Text(
                        "没有可安装的插件",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 10.dp),
                    )
                }
            } else {
                items(marketplace, key = { "market-${it.id}" }) { plugin ->
                    PluginCard(
                        plugin = plugin,
                        installed = false,
                        busy = state.isPluginActionRunning,
                        onInstall = { onInstall(plugin) },
                        onUninstall = { onUninstall(plugin) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PluginCard(
    plugin: RemotePlugin,
    installed: Boolean,
    busy: Boolean,
    onInstall: () -> Unit,
    onUninstall: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(CodexRadius.card),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Extension, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(plugin.displayName, style = MaterialTheme.typography.bodyLarge)
                    plugin.version?.let {
                        Spacer(Modifier.width(6.dp))
                        Text("v$it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text(
                    plugin.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    listOf(plugin.marketplace, plugin.name).filter(String::isNotBlank).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (installed) {
                OutlinedButton(onClick = onUninstall, enabled = !busy) { Text("卸载") }
            } else {
                Button(onClick = onInstall, enabled = !busy && plugin.availability != "DISABLED_BY_ADMIN") {
                    Text("安装")
                }
            }
        }
    }
}

@Composable
private fun CatalogSearch(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(CodexRadius.card),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            Modifier.fillMaxWidth().height(42.dp).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(placeholder, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
                )
            }
        }
    }
}

@Composable
private fun CatalogSectionLabel(text: String) {
    Text(
        text,
        modifier = Modifier.padding(top = 10.dp, bottom = 2.dp),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
