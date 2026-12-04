package com.hanshar.prayertime

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive

private val TimezoneOptions = listOf(
    "Asia/Jakarta" to "Asia/Jakarta (UTC+07:00)",
    "Asia/Makassar" to "Asia/Makassar (UTC+08:00)",
    "Asia/Jayapura" to "Asia/Jayapura (UTC+09:00)",
)

@Composable
fun LocationScreen(
    settings: AppSettings,
    repository: PrayerRepository,
    onSave: (CityDto, String, String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var allCities by remember { mutableStateOf<List<CityDto>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var selectedCity by remember {
        mutableStateOf(CityDto(JsonPrimitive(settings.cityId), settings.city, settings.province.ifBlank { null }))
    }
    var timezone by remember { mutableStateOf(settings.timezone) }
    var search by remember { mutableStateOf("") }
    var pickingCity by remember { mutableStateOf(false) }
    var pickingTimezone by remember { mutableStateOf(false) }

    val titleLabel = stringResource(R.string.loc_title)
    val subtitleLabel = stringResource(R.string.loc_subtitle)
    val countryLabel = stringResource(R.string.loc_country)
    val searchLabel = stringResource(R.string.loc_search_label)
    val searchHint = stringResource(R.string.loc_search_hint)
    val cityLabel = stringResource(R.string.loc_city)
    val timezoneTitle = stringResource(R.string.loc_timezone)
    val loadingLabel = stringResource(R.string.loc_loading)
    val refreshLabel = stringResource(R.string.loc_refresh)
    val saveLabel = stringResource(R.string.loc_save)
    val lastSavedLabel = stringResource(R.string.loc_last_saved, settings.city)

    fun loadCities() {
        scope.launch {
            loading = true
            loadError = null
            try {
                allCities = repository.allCities()
            } catch (error: Exception) {
                loadError = error.message ?: "Gagal memuat daftar kota"
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        if (allCities.isEmpty()) loadCities()
    }

    val cityCandidates = remember(allCities, search) {
        val term = search.trim().lowercase()
        allCities.filter { city -> term.isEmpty() || city.name.lowercase().contains(term) }
    }
    val timezoneLabel = TimezoneOptions.firstOrNull { it.first == timezone }?.second ?: timezone

    Column(
        Modifier
            .fillMaxSize()
            .background(ScreenBg)
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, top = 20.dp, end = 20.dp, bottom = 110.dp),
    ) {
        Text(
            text = titleLabel,
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            color = TextMain,
        )
        Text(
            text = subtitleLabel,
            modifier = Modifier.padding(top = 4.dp),
            fontSize = 13.sp,
            color = Muted,
        )

        Column(
            Modifier
                .padding(top = 16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(CardBg)
                .border(1.dp, LineColor, RoundedCornerShape(22.dp))
                .padding(16.dp),
        ) {
            PlaceLabel(countryLabel, top = 0)
            PlaceBox(text = "Indonesia", showChevron = false)

            PlaceLabel(searchLabel, top = 12)
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(searchHint, color = Muted, fontSize = 14.sp) },
                trailingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Muted) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextMain,
                    unfocusedTextColor = TextMain,
                    focusedContainerColor = FieldBg,
                    unfocusedContainerColor = FieldBg,
                    focusedBorderColor = Pink,
                    unfocusedBorderColor = LineColor,
                    cursorColor = Pink,
                ),
            )

            PlaceLabel(cityLabel, top = 12)
            PlaceBox(
                text = selectedCity.name,
                onClick = { pickingCity = true },
            )

            PlaceLabel(timezoneTitle, top = 12)
            PlaceBox(
                text = timezoneLabel,
                onClick = { pickingTimezone = true },
            )
        }

        if (loading) {
            Text(loadingLabel, modifier = Modifier.padding(top = 10.dp), color = Muted, fontSize = 12.sp)
        }
        loadError?.let {
            Text(it, modifier = Modifier.padding(top = 10.dp), color = Red, fontSize = 12.sp)
        }

        Row(
            Modifier.fillMaxWidth().padding(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(CardBg)
                    .border(1.dp, SyncBorder, RoundedCornerShape(16.dp))
                    .clickable(enabled = !loading) { loadCities() },
                contentAlignment = Alignment.Center,
            ) {
                Text(refreshLabel, color = TextMain, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
            Box(
                Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Pink)
                    .clickable { onSave(selectedCity, settings.province, timezone) },
                contentAlignment = Alignment.Center,
            ) {
                Text(saveLabel, color = OnPink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }

        Text(
            text = lastSavedLabel,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            textAlign = TextAlign.Center,
            color = Muted,
            fontSize = 12.sp,
        )
    }

    if (pickingCity) {
        PlacePickerDialog(
            title = cityLabel,
            options = cityCandidates,
            label = { it.name },
            selected = selectedCity,
            onPick = { city ->
                selectedCity = city
                pickingCity = false
            },
            onDismiss = { pickingCity = false },
        )
    }

    if (pickingTimezone) {
        PlacePickerDialog(
            title = timezoneTitle,
            options = TimezoneOptions,
            label = { it.second },
            selected = TimezoneOptions.firstOrNull { it.first == timezone },
            onPick = { option ->
                timezone = option.first
                pickingTimezone = false
            },
            onDismiss = { pickingTimezone = false },
        )
    }
}

@Composable
private fun PlaceLabel(text: String, top: Int) {
    Text(
        text = text,
        modifier = Modifier.padding(top = top.dp, bottom = 6.dp),
        fontSize = 12.sp,
        color = Muted,
    )
}

@Composable
private fun PlaceBox(text: String, enabled: Boolean = true, showChevron: Boolean = true, onClick: () -> Unit = {}) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(FieldBg)
            .border(1.dp, LineColor, RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = text,
            color = if (enabled) TextMain else Muted,
            fontSize = 14.sp,
            maxLines = 1,
        )
        if (showChevron) {
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = Pink)
        }
    }
}

@Composable
private fun <T> PlacePickerDialog(
    title: String,
    options: List<T>,
    label: (T) -> String,
    selected: T?,
    onPick: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    val noResults = stringResource(R.string.loc_no_results)
    val closeLabel = stringResource(R.string.loc_close)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardBg,
        title = {
            Text(title, color = TextMain, fontWeight = FontWeight.Bold)
        },
        text = {
            if (options.isEmpty()) {
                Text(noResults, color = Muted, fontSize = 14.sp)
            } else {
                LazyColumn(Modifier.heightIn(max = 380.dp)) {
                    items(options) { option ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clickable { onPick(option) },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = option == selected,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = Pink,
                                    unselectedColor = Muted,
                                ),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(label(option), color = TextMain, fontSize = 14.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(closeLabel, color = Pink)
            }
        },
    )
}