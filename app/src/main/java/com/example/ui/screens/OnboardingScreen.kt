package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.LocalExtendedStrings
import com.example.data.extendedStringsFor
import com.example.ui.components.PillBadge

@Composable
fun OnboardingScreen(
    initialLanguage: AppLanguage,
    initialName: String,
    onLanguagePreviewChange: (AppLanguage) -> Unit,
    onComplete: (
        language: AppLanguage,
        displayName: String,
        age: Int,
        country: String,
        region: String,
        city: String,
        address: String
    ) -> Unit
) {
    var step by remember { mutableIntStateOf(0) } // 0=Language, 1=Name+Age (req), 2=Location (opt)
    var selectedLang by remember { mutableStateOf(initialLanguage) }
    var name by remember { mutableStateOf(initialName.take(80)) }
    var ageText by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("") }
    var region by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var showIdentityError by remember { mutableStateOf(false) }

    val ex = extendedStringsFor(selectedLang)
    val parsedAge = ageText.trim().toIntOrNull()
    val ageValid = parsedAge != null && parsedAge in 10..120
    val nameValid = name.trim().length >= 2

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // Top bar with Back and progress
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (step > 0) {
                    IconButton(
                        onClick = { step -= 1 },
                        modifier = Modifier.testTag("onboarding_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null)
                    }
                } else {
                    Spacer(Modifier.size(48.dp))
                }
                PillBadge(
                    text = ex.onboardStepLabel(step + 1, 3),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(Modifier.size(48.dp))
            }

            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (step + 1) / 3f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                strokeCap = StrokeCap.Round
            )

            Spacer(Modifier.height(24.dp))

            AnimatedContent(
                targetState = step,
                label = "onboardingStep",
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) { currentStep ->
                when (currentStep) {
                    0 -> {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Outlined.Translate,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Text(
                                ex.onboardLangTitle,
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                ex.onboardLangSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            AppLanguage.entries.forEach { lang ->
                                val selected = selectedLang == lang
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                    else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedLang = lang
                                            onLanguagePreviewChange(lang)
                                        }
                                        .testTag("onboard_lang_${lang.name.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 18.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.surfaceVariant,
                                                modifier = Modifier.size(40.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        lang.shortCode,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.width(14.dp))
                                            Text(
                                                lang.nativeLabel,
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        if (selected) {
                                            Icon(
                                                Icons.Outlined.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Outlined.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Text(
                                ex.onboardIdentityTitle,
                                style = MaterialTheme.typography.displaySmall
                            )
                            Text(
                                ex.onboardIdentitySubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it.take(80); showIdentityError = false },
                                label = { Text(ex.onboardNameLabel) },
                                singleLine = true,
                                isError = showIdentityError && !nameValid,
                                supportingText = if (showIdentityError && !nameValid) {
                                    { Text(ex.onboardNameRequiredErr) }
                                } else null,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboard_name_input")
                            )
                            OutlinedTextField(
                                value = ageText,
                                onValueChange = { raw ->
                                    ageText = raw.filter { it.isDigit() }.take(3)
                                    showIdentityError = false
                                },
                                label = { Text(ex.onboardAgeLabel) },
                                singleLine = true,
                                isError = showIdentityError && !ageValid,
                                supportingText = if (showIdentityError && !ageValid) {
                                    { Text(ex.onboardAgeRequiredErr) }
                                } else null,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboard_age_input")
                            )
                            if (ageValid) {
                                val adult = (parsedAge ?: 0) >= 18
                                Surface(
                                    color = if (adult) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Outlined.Shield,
                                            contentDescription = null,
                                            tint = if (adult) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            if (adult) ex.onboardAgeAdultNotice else ex.onboardAgeMinorNotice,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.size(52.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Outlined.LocationOn,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                                PillBadge(
                                    text = ex.onboardOptionalBadge,
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                ex.onboardLocationTitle,
                                style = MaterialTheme.typography.displaySmall
                            )
                            Text(
                                ex.onboardLocationSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = country,
                                onValueChange = { country = it.take(80) },
                                label = { Text(ex.onboardCountryLabel) },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth().testTag("onboard_country_input")
                            )
                            OutlinedTextField(
                                value = region,
                                onValueChange = { region = it.take(80) },
                                label = { Text(ex.onboardRegionLabel) },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth().testTag("onboard_region_input")
                            )
                            OutlinedTextField(
                                value = city,
                                onValueChange = { city = it.take(80) },
                                label = { Text(ex.onboardCityLabel) },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth().testTag("onboard_city_input")
                            )
                            OutlinedTextField(
                                value = address,
                                onValueChange = { address = it.take(160) },
                                label = { Text(ex.onboardAddressLabel) },
                                maxLines = 2,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth().testTag("onboard_address_input")
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Bottom buttons
            if (step == 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onComplete(selectedLang, name.trim(), parsedAge ?: 18, "", "", "", "")
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("onboard_skip_button")
                    ) {
                        Text(ex.onboardSkipFinish, maxLines = 1)
                    }
                    Button(
                        onClick = {
                            onComplete(
                                selectedLang,
                                name.trim(),
                                parsedAge ?: 18,
                                country.trim(),
                                region.trim(),
                                city.trim(),
                                address.trim()
                            )
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("onboard_finish_button")
                    ) {
                        Text(ex.onboardFinish, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            } else {
                Button(
                    onClick = {
                        when (step) {
                            0 -> step = 1
                            1 -> {
                                if (nameValid && ageValid) {
                                    step = 2
                                } else {
                                    showIdentityError = true
                                }
                            }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("onboard_next_button")
                ) {
                    Text(ex.onboardNext, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null)
                }
            }
        }
    }
}
