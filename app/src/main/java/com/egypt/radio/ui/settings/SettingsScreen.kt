package com.egypt.radio.ui.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.egypt.radio.BuildConfig
import com.egypt.radio.R
import com.egypt.radio.ads.GoogleConsentManager
import com.egypt.radio.data.local.ThemeState
import com.egypt.radio.ui.home.HomeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: HomeViewModel,
    consentManager: GoogleConsentManager,
    onBackClick: () -> Unit,
    onEqualizerClick: () -> Unit
) {
    val themeState by viewModel.themeState.collectAsState()
    val languageCode by viewModel.languageCode.collectAsState()
    val sleepTimer by viewModel.sleepTimerRemaining.collectAsState()
    val personalizedAds by viewModel.personalizedAdsAllowed.collectAsState()

    var showThemeDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val activity = context.findActivity()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings), fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            contentPadding = PaddingValues(bottom = 120.dp)
        ) {
            item {
                SettingsItem(
                    icon = Icons.Default.Palette,
                    title = stringResource(R.string.theme),
                    subtitle = stringResource(
                        when (themeState) {
                            ThemeState.DARK -> R.string.theme_dark
                            ThemeState.LIGHT -> R.string.theme_light
                            ThemeState.SYSTEM -> R.string.theme_system
                        }
                    ),
                    onClick = { showThemeDialog = true }
                )
            }
            item {
                SettingsItem(
                    icon = Icons.Default.Language,
                    title = stringResource(R.string.language),
                    subtitle = if (languageCode == "en") "English" else "العربية",
                    onClick = { showLanguageDialog = true }
                )
            }
            item {
                SettingsItem(
                    icon = Icons.Default.Equalizer,
                    title = stringResource(R.string.equalizer),
                    subtitle = stringResource(R.string.equalizer_subtitle),
                    onClick = onEqualizerClick
                )
            }
            item {
                SettingsItem(
                    icon = Icons.Default.Timer,
                    title = stringResource(R.string.sleep_timer),
                    subtitle = sleepTimer?.let { stringResource(R.string.sleep_timer_active, it) }
                        ?: stringResource(R.string.sleep_timer_off),
                    onClick = { showSleepTimerDialog = true }
                )
            }

            item { SectionHeader(stringResource(R.string.legal)) }

            item {
                SettingsItem(
                    icon = Icons.Default.PrivacyTip,
                    title = stringResource(R.string.privacy_policy),
                    subtitle = stringResource(R.string.privacy_short),
                    onClick = { showPrivacyDialog = true }
                )
            }
            item {
                SettingsItem(
                    icon = Icons.Default.Shield,
                    title = stringResource(R.string.ad_privacy),
                    subtitle = if (personalizedAds) {
                        stringResource(R.string.ads_personalized)
                    } else {
                        stringResource(R.string.ad_privacy_subtitle)
                    },
                    onClick = {
                        activity?.let {
                            consentManager.showPrivacyOptions(it) { }
                        }
                    }
                )
            }
            item {
                SettingsItem(
                    icon = Icons.AutoMirrored.Filled.Article,
                    title = stringResource(R.string.notices),
                    subtitle = stringResource(R.string.attribution_radio_browser),
                    onClick = { openUrl(context, BuildConfig.SUPPORT_URL) }
                )
            }
            item {
                SettingsItem(
                    icon = Icons.Default.MailOutline,
                    title = stringResource(R.string.contact_support),
                    subtitle = BuildConfig.SUPPORT_EMAIL,
                    onClick = {
                        val intent = Intent(
                            Intent.ACTION_SENDTO,
                            Uri.parse("mailto:${BuildConfig.SUPPORT_EMAIL}")
                        )
                        runCatching { context.startActivity(intent) }
                            .onFailure { toast(context, context.getString(R.string.open_link_failed)) }
                    }
                )
            }
            item {
                SettingsItem(
                    icon = Icons.Default.Info,
                    title = stringResource(R.string.about),
                    subtitle = stringResource(
                        R.string.about_version,
                        stringResource(R.string.version),
                        "Android"
                    ),
                    onClick = { showAboutDialog = true }
                )
            }
        }
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text(stringResource(R.string.choose_theme)) },
            text = {
                Column {
                    ThemeState.entries.forEach { state ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setTheme(state)
                                    showThemeDialog = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = themeState == state, onClick = null)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                stringResource(
                                    when (state) {
                                        ThemeState.DARK -> R.string.theme_dark
                                        ThemeState.LIGHT -> R.string.theme_light
                                        ThemeState.SYSTEM -> R.string.theme_system
                                    }
                                )
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text(stringResource(R.string.choose_language)) },
            text = {
                Column {
                    listOf("en" to "English", "ar" to "العربية").forEach { (code, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setLanguage(code)
                                    showLanguageDialog = false
                                    // The app is recreated by LocaleManager on next launch;
                                    // recreate now so the switch feels instant.
                                    activity?.recreate()
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = languageCode == code, onClick = null)
                            Spacer(Modifier.width(12.dp))
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showSleepTimerDialog) {
        var minutes by remember { mutableIntStateOf(15) }
        AlertDialog(
            onDismissRequest = { showSleepTimerDialog = false },
            title = { Text(stringResource(R.string.sleep_timer)) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Slider(
                        value = minutes.toFloat(),
                        onValueChange = { minutes = it.toInt() },
                        valueRange = 5f..120f,
                        steps = 22
                    )
                    Text(stringResource(R.string.minutes, minutes))
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.setSleepTimer(minutes)
                    showSleepTimerDialog = false
                    toast(context, context.getString(R.string.timer_activated, minutes))
                }) { Text(stringResource(R.string.set)) }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        viewModel.setSleepTimer(0)
                        showSleepTimerDialog = false
                    }) { Text(stringResource(R.string.cancel_timer)) }
                    TextButton(onClick = { showSleepTimerDialog = false }) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text(stringResource(R.string.privacy_policy)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = stringResource(R.string.privacy_policy_text),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text(stringResource(R.string.close))
                }
            },
            dismissButton = {
                TextButton(onClick = { openUrl(context, BuildConfig.PRIVACY_POLICY_URL) }) {
                    Text(stringResource(R.string.privacy_short))
                }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text(stringResource(R.string.about)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.app_name), fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.version))
                    Text(stringResource(R.string.attribution_radio_browser))
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text(stringResource(R.string.close))
                }
            }
        )
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 24.dp, bottom = 4.dp)
    )
}

@Composable
fun SettingsItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
    }
}

private fun Context.findActivity(): android.app.Activity? {
    var ctx = this
    while (ctx is android.content.ContextWrapper) {
        if (ctx is android.app.Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

private fun openUrl(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (e: ActivityNotFoundException) {
        toast(context, context.getString(R.string.open_link_failed))
    } catch (e: Exception) {
        toast(context, context.getString(R.string.open_link_failed))
    }
}

private fun toast(context: Context, message: String) {
    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
}
