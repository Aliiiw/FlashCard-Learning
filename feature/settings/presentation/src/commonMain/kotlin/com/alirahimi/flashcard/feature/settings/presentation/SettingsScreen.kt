package com.alirahimi.flashcard.feature.settings.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alirahimi.flashcard.core.designsystem.component.AppCard
import com.alirahimi.flashcard.core.designsystem.component.PrimaryButton
import com.alirahimi.flashcard.core.designsystem.component.ResponsiveContentColumn
import com.alirahimi.flashcard.core.designsystem.component.SegmentedSelectionRow
import com.alirahimi.flashcard.core.designsystem.component.TopBarHeader
import com.alirahimi.flashcard.core.designsystem.theme.AppTheme
import com.alirahimi.flashcard.core.designsystem.theme.CustomThemePresets
import com.alirahimi.flashcard.core.designsystem.theme.ThemeMode
import com.alirahimi.flashcard.core.domain.model.ReviewAlgorithm
import com.alirahimi.flashcard.core.domain.model.SupportProduct
import com.alirahimi.flashcard.core.presentation.ObserveAsEvents
import com.alirahimi.flashcard.core.presentation.rememberExternalUrlOpener
import com.alirahimi.flashcard.core.presentation.rememberNotificationPermissionRequester
import com.alirahimi.flashcard.core.presentation.resources.Res
import com.alirahimi.flashcard.core.presentation.resources.back_label
import com.alirahimi.flashcard.core.presentation.resources.cd_select_custom_color
import com.alirahimi.flashcard.core.presentation.resources.settings_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettingsRoot(
    onNavigateBack: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val openUrl = rememberExternalUrlOpener()
    val requestNotificationPermission = rememberNotificationPermissionRequester { granted ->
        viewModel.onNotificationPermissionResult(granted)
    }

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            SettingsEvent.NavigateBack -> onNavigateBack()
            is SettingsEvent.OpenUrl -> openUrl(event.url)
            SettingsEvent.RequestNotificationPermission -> requestNotificationPermission()
        }
    }

    SettingsScreen(
        state = state,
        onAction = viewModel::onAction
    )
}

@Composable
fun SettingsScreen(
    state: SettingsState,
    onAction: (SettingsAction) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val scrollState = rememberScrollState()
    val extraThemesUnlocked = !state.isAdsEnabled || state.entitlements.isPro || state.hasUnlockedExtraThemes

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .systemBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ResponsiveContentColumn(
                horizontalAlignment = Alignment.Start
            ) {
                TopBarHeader(
                    title = stringResource(Res.string.settings_title),
                    backLabel = stringResource(Res.string.back_label),
                    onBackClick = { onAction(SettingsAction.OnBackClick) }
                )

                Spacer(modifier = Modifier.height(8.dp))

                state.statusMessage?.let { msg ->
                    Text(
                        text = msg.asString(),
                        color = colorScheme.secondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                }

                // 1. Spaced Repetition Algorithm
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Spaced Repetition Engine",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Choose classic 5-box Leitner or Anki-style SM-2 (Again / Hard / Good / Easy).",
                            fontSize = 13.sp,
                            color = colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        SegmentedSelectionRow(
                            options = listOf(
                                ReviewAlgorithm.LEITNER.name to "Leitner 5-Box",
                                ReviewAlgorithm.SM2.name to "SM-2 (Anki)"
                            ),
                            selectedKey = state.algorithm.name,
                            onSelect = { key ->
                                val alg = ReviewAlgorithm.entries.first { it.name == key }
                                onAction(SettingsAction.OnAlgorithmSelect(alg))
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 2. Theme & Appearance
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Appearance",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                val isSelected = state.themeMode == mode
                                Button(
                                    onClick = { onAction(SettingsAction.OnThemeModeSelect(mode)) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isSelected) colorScheme.primary else colorScheme.outline.copy(alpha = 0.2f),
                                        contentColor = if (isSelected) Color.White else colorScheme.onSurface
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(mode.name, fontSize = 13.sp, maxLines = 1)
                                }
                            }
                        }

                        if (state.themeMode == ThemeMode.Custom) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                CustomThemePresets.forEachIndexed { index, preset ->
                                    val colorDesc = stringResource(Res.string.cd_select_custom_color, preset.name)
                                    val isSelected = state.customPrimaryColor == preset.color
                                    val isLocked = index >= SettingsViewModel.FREE_CUSTOM_PRESETS_COUNT && !extraThemesUnlocked
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .then(
                                                if (isSelected) Modifier.border(2.5.dp, Color.White, CircleShape)
                                                else Modifier
                                            )
                                            .padding(3.dp)
                                            .background(preset.color, shape = CircleShape)
                                            .semantics { contentDescription = colorDesc }
                                            .clickable { onAction(SettingsAction.OnCustomColorSelect(preset.color, index)) }
                                    ) {
                                        if (isLocked) {
                                            Text("🔒", fontSize = 12.sp)
                                        }
                                    }
                                }
                            }

                            if (!extraThemesUnlocked && state.isAdsEnabled) {
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedButton(
                                    onClick = { onAction(SettingsAction.OnWatchRewardedAdForThemes) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("🎬 Watch 1 Short Ad to Unlock All Colors", fontSize = 13.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 3. Daily Reminder
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Daily Study Reminder",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onBackground
                                )
                                Text(
                                    text = "Only notifies when cards are due.",
                                    fontSize = 13.sp,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = state.isReminderEnabled,
                                onCheckedChange = { onAction(SettingsAction.OnReminderToggle(it)) }
                            )
                        }
                        if (state.isReminderEnabled) {
                            Spacer(modifier = Modifier.height(12.dp))
                            SegmentedSelectionRow(
                                options = listOf("8" to "08:00", "13" to "13:00", "19" to "19:00", "21" to "21:00"),
                                selectedKey = state.reminderHour.toString(),
                                onSelect = { onAction(SettingsAction.OnReminderHourSelect(it.toInt())) },
                                selectedContainerColor = colorScheme.secondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 4. Support & Monetization
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (state.showExternalDonationLinks) {
                                "Open-Source & Support"
                            } else {
                                "Pro & Support Developer"
                            },
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onBackground
                        )

                        if (state.showExternalDonationLinks) {
                            Text(
                                text = "You're using the 100% open-source FOSS edition — zero ads, zero trackers. If this app helps you learn, consider supporting development!",
                                fontSize = 13.sp,
                                color = colorScheme.onSurfaceVariant
                            )
                            PrimaryButton(
                                text = "☕ Buy Me a Coffee",
                                onClick = { onAction(SettingsAction.OnOpenExternalUrl(state.supportLinks.buyMeACoffeeUrl)) },
                                containerColor = Color(0xFFF59E0B),
                                modifier = Modifier.fillMaxWidth()
                            )
                            state.supportLinks.githubSponsorsUrl?.takeIf { it.isNotBlank() }?.let { sponsorsUrl ->
                                OutlinedButton(
                                    onClick = { onAction(SettingsAction.OnOpenExternalUrl(sponsorsUrl)) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("❤️ GitHub Sponsors", maxLines = 1)
                                }
                            }
                        } else {
                            if (state.entitlements.isPro) {
                                Text(
                                    text = "✨ Pro Active — Ads are permanently removed. Thank you!",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colorScheme.secondary
                                )
                            } else {
                                val proLabel = state.entitlements.proPriceLabel?.let { " ($it)" }.orEmpty()
                                PrimaryButton(
                                    text = "✨ Remove Ads & Unlock Pro$proLabel",
                                    onClick = { onAction(SettingsAction.OnPurchaseClick(SupportProduct.REMOVE_ADS_PRO)) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val smallLabel = state.entitlements.smallCoffeePriceLabel?.let { " $it" }.orEmpty()
                                val largeLabel = state.entitlements.largeCoffeePriceLabel?.let { " $it" }.orEmpty()
                                OutlinedButton(
                                    onClick = { onAction(SettingsAction.OnPurchaseClick(SupportProduct.TIP_COFFEE_SMALL)) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("☕ Coffee$smallLabel", fontSize = 13.sp, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onAction(SettingsAction.OnPurchaseClick(SupportProduct.TIP_COFFEE_LARGE)) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("☕☕ Big$largeLabel", fontSize = 13.sp, maxLines = 1)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TextButton(onClick = { onAction(SettingsAction.OnRestorePurchasesClick) }) {
                                    Text("Restore Purchases", fontSize = 13.sp)
                                }
                                if (state.isPrivacyOptionsRequired) {
                                    TextButton(onClick = { onAction(SettingsAction.OnOpenPrivacyOptionsClick) }) {
                                        Text("Ad Privacy (GDPR)", fontSize = 13.sp)
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TextButton(onClick = { onAction(SettingsAction.OnOpenExternalUrl(state.supportLinks.githubRepoUrl)) }) {
                                Text("GitHub Open Source", fontSize = 13.sp, color = colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = { onAction(SettingsAction.OnOpenExternalUrl(state.supportLinks.privacyPolicyUrl)) }) {
                                Text("Privacy Policy", fontSize = 13.sp, color = colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Preview
@Composable
private fun SettingsScreenPreview() {
    AppTheme {
        SettingsScreen(
            state = SettingsState(showExternalDonationLinks = false, isReminderEnabled = true),
            onAction = {}
        )
    }
}
