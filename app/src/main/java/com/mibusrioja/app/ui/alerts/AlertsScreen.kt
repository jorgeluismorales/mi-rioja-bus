package com.mibusrioja.app.ui.alerts

import com.mibusrioja.app.R
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mibusrioja.app.domain.model.Alert
import com.mibusrioja.app.domain.model.BusLine
import com.mibusrioja.app.domain.model.LineGroup
import com.mibusrioja.app.domain.model.RouteNode
import com.mibusrioja.app.ui.components.AppBottomSheet
import com.mibusrioja.app.ui.components.AppCard
import com.mibusrioja.app.ui.components.AppTextField
import com.mibusrioja.app.ui.components.Dimens
import com.mibusrioja.app.ui.components.EmptyState
import com.mibusrioja.app.ui.components.ErrorBanner
import com.mibusrioja.app.ui.components.PrimaryButton
import com.mibusrioja.app.ui.components.ScreenHeader
import com.mibusrioja.app.ui.components.StatusPill
import com.mibusrioja.app.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertsScreen(
    viewModel: AlertViewModel = hiltViewModel()
) {
    val alerts by viewModel.alerts.collectAsStateWithLifecycle()
    val lineGroups by viewModel.lineGroups.collectAsStateWithLifecycle()
    val lineNames by viewModel.lineNames.collectAsStateWithLifecycle()
    val selectedLine by viewModel.selectedLine.collectAsStateWithLifecycle()
    val stopsForLine by viewModel.stopsForLine.collectAsStateWithLifecycle()
    val internosEnServicio by viewModel.internosEnServicio.collectAsStateWithLifecycle()
    val isCreating by viewModel.isCreating.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    val context = LocalContext.current
    var editingAlert by remember { mutableStateOf<Alert?>(null) }

    // Pedir permisos de ubicación antes de abrir el sheet de creación
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        viewModel.showCreateDialog()
    }

    fun requestCreateAlert() {
        val fine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (fine || coarse) {
            viewModel.showCreateDialog()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    Scaffold(
        containerColor = Background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(Dimens.lg))

            ScreenHeader(
                title = stringResource(R.string.alerts_title),
                subtitle = stringResource(R.string.alerts_subtitle),
                trailing = {
                    if (alerts.isNotEmpty()) {
                        val activeCount = alerts.count { it.activa }
                        StatusPill(
                            text = pluralStringResource(R.plurals.alerts_active_count, activeCount, activeCount),
                            color = if (activeCount > 0) RiojaOrange else TextMuted
                        )
                    }
                }
            )

            Spacer(modifier = Modifier.height(Dimens.lg))

            if (error != null) {
                ErrorBanner(
                    message = error.orEmpty(),
                    onDismiss = { viewModel.clearError() }
                )
                Spacer(modifier = Modifier.height(Dimens.md))
            }

            if (alerts.isEmpty()) {
                EmptyState(
                    icon = Icons.Outlined.DirectionsBus,
                    title = stringResource(R.string.alerts_empty_title),
                    message = stringResource(R.string.alerts_empty_message),
                    actionLabel = stringResource(R.string.alerts_empty_action),
                    onAction = { requestCreateAlert() },
                    modifier = Modifier.weight(1f)
                )
            } else {
                PrimaryButton(
                    text = stringResource(R.string.alerts_new),
                    onClick = { requestCreateAlert() },
                    icon = Icons.Default.Add
                )
                Spacer(modifier = Modifier.height(Dimens.md))
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(
                        items = alerts,
                        key = { it.id }
                    ) { alert ->
                        AnimatedVisibility(
                            visible = true,
                            enter = fadeIn() + slideInVertically(initialOffsetY = { 40 })
                        ) {
                            AlertCard(
                                alert = alert,
                                lineName = lineNames[alert.codLinea],
                                onToggle = { activa -> viewModel.toggleAlert(alert.id, activa) },
                                onDelete = { viewModel.deleteAlert(alert.id) },
                                onEditDistance = { editingAlert = alert }
                            )
                        }
                    }
                }
            }
        }

        editingAlert?.let { alert ->
            EditDistanceDialog(
                currentDistance = alert.distanciaMetros,
                onDismiss = { editingAlert = null },
                onConfirm = { meters ->
                    viewModel.updateAlertDistance(alert.id, meters)
                    editingAlert = null
                }
            )
        }

        // Bottom Sheet para crear nueva alerta
        if (isCreating) {
            CreateAlertBottomSheet(
                lineGroups = lineGroups,
                selectedLine = selectedLine,
                stopsForLine = stopsForLine,
                internosEnServicio = internosEnServicio,
                onDismiss = { viewModel.hideCreateDialog() },
                onSelectLine = { line -> viewModel.selectLineForAlert(line) },
                onConfirmAlert = { codParada, descParada, lat, lng, dist, interno ->
                    viewModel.createAlert(codParada, descParada, lat, lng, dist, interno)
                }
            )
        }
    }
}

@Composable
fun AlertCard(
    alert: Alert,
    lineName: String? = null,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onEditDistance: () -> Unit,
    modifier: Modifier = Modifier
) {
    AppCard(
        modifier = modifier,
        containerColor = if (alert.activa) SurfaceCard else SurfaceDark.copy(alpha = 0.6f),
        border = BorderStroke(
            width = 1.dp,
            color = if (alert.activa) GlassBorder else DividerColor.copy(alpha = 0.4f)
        )
    ) {
            // Fila superior: Línea, Botón eliminar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // El chip cede ancho para que el botón eliminar nunca quede fuera de la fila
                Box(modifier = Modifier.weight(1f)) {
                    // Chip de Línea
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = RiojaOrange.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, RiojaOrange.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = lineName ?: stringResource(R.string.line_with_code, alert.codLinea),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.Bold,
                            color = RiojaOrange,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Botón eliminar
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = stringResource(R.string.alerts_delete),
                        tint = ErrorRed.copy(alpha = 0.8f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Nombre de la parada
            Text(
                text = alert.paradaDescripcion.ifBlank { stringResource(R.string.stop_with_code, alert.codParada) },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (alert.activa) TextPrimary else TextMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (alert.lineaDescripcion.isNotBlank()) {
                Text(
                    text = alert.lineaDescripcion,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            alert.interno?.let {
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DirectionsBus,
                        contentDescription = null,
                        tint = if (alert.activa) RiojaOrange else TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(R.string.alerts_only_bus, it),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (alert.activa) TextSecondary else TextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Fila inferior: Umbral de distancia + Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClickLabel = stringResource(R.string.alerts_edit_distance), onClick = onEditDistance)
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = if (alert.activa) RiojaOrange else TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.alerts_notify_at, alert.distanciaMetros),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (alert.activa) TextSecondary else TextMuted
                    )
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                }

                Switch(
                    checked = alert.activa,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = RiojaOrange,
                        uncheckedThumbColor = TextMuted,
                        uncheckedTrackColor = SurfaceVariant,
                        uncheckedBorderColor = DividerColor
                    )
                )
            }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateAlertBottomSheet(
    lineGroups: List<LineGroup>,
    selectedLine: BusLine?,
    stopsForLine: List<RouteNode>,
    internosEnServicio: List<String>,
    onDismiss: () -> Unit,
    onSelectLine: (BusLine) -> Unit,
    onConfirmAlert: (codParada: String, paradaDesc: String, lat: Double, lng: Double, distanciaMetros: Int, interno: String?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var currentStep by remember { mutableIntStateOf(1) }
    var selectedStop by remember { mutableStateOf<RouteNode?>(null) }
    var selectedDistance by remember { mutableIntStateOf(100) }
    // Un interno elegido es de la línea elegida: si cambia la línea, se vuelve a elegir.
    var soloUnInterno by remember(selectedLine?.codLinea) { mutableStateOf(false) }
    var interno by remember(selectedLine?.codLinea) { mutableStateOf("") }
    val internoElegido = interno.trim().takeIf { soloUnInterno && it.isNotEmpty() }

    // Helper para aplanar líneas de un grupo y sus subgrupos
    fun flattenLines(group: LineGroup): List<BusLine> {
        return group.lineas + group.subGrupos.flatMap { flattenLines(it) }
    }

    AppBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
            // Cabecera: título y, debajo, indicador de pasos
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.alerts_new),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Indicador de pasos (1, 2, 3)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StepBadge(stepNumber = 1, currentStep = currentStep, label = stringResource(R.string.alerts_step_line))
                    Box(
                        modifier = Modifier
                            .width(12.dp)
                            .height(1.dp)
                            .background(if (currentStep > 1) RiojaOrange else DividerColor)
                    )
                    StepBadge(stepNumber = 2, currentStep = currentStep, label = stringResource(R.string.alerts_step_stop))
                    Box(
                        modifier = Modifier
                            .width(12.dp)
                            .height(1.dp)
                            .background(if (currentStep > 2) RiojaOrange else DividerColor)
                    )
                    StepBadge(stepNumber = 3, currentStep = currentStep, label = stringResource(R.string.alerts_step_distance))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (currentStep) {
                // ── PASO 1: Seleccionar línea ──────────────────────────────────────────
                1 -> {
                    Text(
                        text = stringResource(R.string.alerts_select_line),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    var selectedGroupIndex by remember { mutableIntStateOf(0) }
                    val currentGroup = lineGroups.getOrNull(selectedGroupIndex)
                    val linesInGroup = currentGroup?.let { flattenLines(it) } ?: emptyList()

                    if (lineGroups.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(lineGroups.size) { index ->
                                val group = lineGroups[index]
                                val isSelected = selectedGroupIndex == index
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedGroupIndex = index },
                                    label = { Text(group.nombre) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RiojaOrange,
                                        selectedLabelColor = Color.White,
                                        containerColor = SurfaceVariant,
                                        labelColor = TextSecondary
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        borderColor = if (isSelected) RiojaOrange else DividerColor,
                                        enabled = true,
                                        selected = isSelected
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    var lineFilter by remember { mutableStateOf("") }
                    AppTextField(
                        value = lineFilter,
                        onValueChange = { lineFilter = it },
                        placeholder = stringResource(R.string.alerts_search_line),
                        leadingIcon = Icons.Default.Search
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    val filteredLines = linesInGroup.filter {
                        lineFilter.isBlank() ||
                                it.codLinea.contains(lineFilter, ignoreCase = true) ||
                                it.descripcion.contains(lineFilter, ignoreCase = true)
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredLines) { line ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectLine(line)
                                        currentStep = 2
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = SurfaceCard,
                                border = BorderStroke(1.dp, GlassBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = RiojaOrange.copy(alpha = 0.15f),
                                        border = BorderStroke(1.dp, RiojaOrange.copy(alpha = 0.4f))
                                    ) {
                                        Text(
                                            text = line.codLinea,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = RiojaOrange,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = line.descripcion,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (line.grupo.isNotBlank()) {
                                            Text(
                                                text = line.grupo,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextMuted
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = null,
                                        tint = TextMuted
                                    )
                                }
                            }
                        }
                    }
                }

                // ── PASO 2: Seleccionar parada ─────────────────────────────────────────
                2 -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = selectedLine?.descripcion ?: "",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = RiojaOrange
                            )
                            Text(
                                text = stringResource(R.string.alerts_select_stop),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }

                        TextButton(onClick = { currentStep = 1 }) {
                            Text(stringResource(R.string.alerts_change_line), color = RiojaOrange, style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    var stopSearch by remember { mutableStateOf("") }
                    AppTextField(
                        value = stopSearch,
                        onValueChange = { stopSearch = it },
                        placeholder = stringResource(R.string.alerts_search_stop),
                        leadingIcon = Icons.Default.Place
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    if (stopsForLine.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = RiojaOrange, modifier = Modifier.size(36.dp))
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = stringResource(R.string.alerts_loading_stops),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    } else {
                        val filteredStops = stopsForLine.filter {
                            stopSearch.isBlank() ||
                                    (it.nombreParada?.contains(stopSearch, ignoreCase = true) == true) ||
                                    (it.codParada?.contains(stopSearch, ignoreCase = true) == true)
                        }

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filteredStops) { stop ->
                                val isSelected = selectedStop?.codParada == stop.codParada && stop.codParada != null
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedStop = stop
                                            currentStep = 3
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) RiojaOrange.copy(alpha = 0.15f) else SurfaceCard,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) RiojaOrange else GlassBorder
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DirectionsBus,
                                            contentDescription = null,
                                            tint = if (isSelected) RiojaOrange else TextSecondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stop.nombreParada ?: stringResource(R.string.stop_with_code, stop.codParada.orEmpty()),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = TextPrimary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (stop.codParada != null) {
                                                Text(
                                                    text = stringResource(R.string.stop_code, stop.codParada),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextMuted
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = null,
                                            tint = TextMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ── PASO 3: Distancia y Confirmación ────────────────────────────────────
                3 -> Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = stringResource(R.string.alerts_notification_distance),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Text(
                        text = stringResource(R.string.alerts_distance_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    DistanceOptions(
                        selected = selectedDistance,
                        onSelect = { selectedDistance = it }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    InternoOption(
                        enabled = soloUnInterno,
                        onEnabledChange = { soloUnInterno = it },
                        interno = interno,
                        onInternoChange = { interno = it },
                        internosEnServicio = internosEnServicio
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Resumen de la alerta
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceVariant,
                        border = BorderStroke(1.dp, DividerColor)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = stringResource(R.string.alerts_summary),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = RiojaOrange
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(
                                    R.string.alerts_summary_line,
                                    selectedLine?.descripcion ?: selectedLine?.codLinea ?: ""
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                            Text(
                                text = stringResource(
                                    R.string.alerts_summary_stop,
                                    selectedStop?.nombreParada ?: selectedStop?.codParada ?: ""
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                            Text(
                                text = stringResource(R.string.alerts_summary_distance, selectedDistance),
                                style = MaterialTheme.typography.bodySmall,
                                color = RiojaOrangeLight
                            )
                            Text(
                                text = internoElegido?.let { stringResource(R.string.alerts_summary_bus_one, it) }
                                    ?: stringResource(R.string.alerts_summary_bus_any),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { currentStep = 2 },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, DividerColor),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary)
                        ) {
                            Text(stringResource(R.string.back))
                        }

                        val defaultStopName = stringResource(R.string.default_stop_name)
                        Button(
                            onClick = {
                                val stop = selectedStop
                                if (stop != null) {
                                    onConfirmAlert(
                                        stop.codParada ?: "PARADA",
                                        stop.nombreParada ?: defaultStopName,
                                        stop.lat,
                                        stop.lng,
                                        selectedDistance,
                                        internoElegido
                                    )
                                }
                            },
                            enabled = !soloUnInterno || internoElegido != null,
                            modifier = Modifier.weight(2f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RiojaOrange)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.alerts_create),
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
    }
}

@Composable
private fun StepBadge(
    stepNumber: Int,
    currentStep: Int,
    label: String
) {
    val isCurrent = stepNumber == currentStep
    val isDone = stepNumber < currentStep

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(
                    when {
                        isDone -> SuccessGreen
                        isCurrent -> RiojaOrange
                        else -> SurfaceVariant
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isDone) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            } else {
                Text(
                    text = stepNumber.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    fontWeight = FontWeight.Bold,
                    color = if (isCurrent) Color.White else TextMuted
                )
            }
        }

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            softWrap = false,
            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
            color = if (isCurrent) RiojaOrange else if (isDone) TextPrimary else TextMuted
        )
    }
}

@Composable
private fun InternoOption(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    interno: String,
    onInternoChange: (String) -> Unit,
    internosEnServicio: List<String>
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, if (enabled) RiojaOrange else GlassBorder)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.alerts_only_one_bus),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.alerts_only_one_bus_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = onEnabledChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = RiojaOrange,
                        uncheckedThumbColor = TextMuted,
                        uncheckedTrackColor = SurfaceVariant,
                        uncheckedBorderColor = DividerColor
                    )
                )
            }

            if (enabled) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (internosEnServicio.isEmpty()) {
                        stringResource(R.string.alerts_no_buses_running)
                    } else {
                        stringResource(R.string.alerts_running_now)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                if (internosEnServicio.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(internosEnServicio) { opcion ->
                            val isSelected = interno.trim().equals(opcion, ignoreCase = true)
                            FilterChip(
                                selected = isSelected,
                                onClick = { onInternoChange(opcion) },
                                label = { Text(opcion) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RiojaOrange,
                                    selectedLabelColor = Color.White,
                                    containerColor = SurfaceVariant,
                                    labelColor = TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    borderColor = if (isSelected) RiojaOrange else DividerColor,
                                    enabled = true,
                                    selected = isSelected
                                )
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                AppTextField(
                    value = interno,
                    onValueChange = { onInternoChange(it.take(10)) },
                    placeholder = stringResource(R.string.alerts_bus_number),
                    leadingIcon = Icons.Default.DirectionsBus,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        }
    }
}

private val ALERT_DISTANCES = listOf(
    50 to R.string.distance_50,
    100 to R.string.distance_100,
    200 to R.string.distance_200,
    500 to R.string.distance_500
)

@Composable
private fun DistanceOptions(selected: Int, onSelect: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ALERT_DISTANCES.forEach { (dist, desc) ->
            val isSelected = selected == dist
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(dist) },
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) RiojaOrange.copy(alpha = 0.15f) else SurfaceCard,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isSelected) RiojaOrange else GlassBorder
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = isSelected,
                        onClick = { onSelect(dist) },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = RiojaOrange,
                            unselectedColor = TextMuted
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(desc),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) TextPrimary else TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun EditDistanceDialog(
    currentDistance: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var selected by remember { mutableIntStateOf(currentDistance) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = { Text(stringResource(R.string.alerts_alert_distance), color = TextPrimary) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = stringResource(R.string.alerts_distance_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                Spacer(modifier = Modifier.height(12.dp))
                DistanceOptions(selected = selected, onSelect = { selected = it })
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(selected) },
                enabled = selected != currentDistance
            ) { Text(stringResource(R.string.save), color = RiojaOrange) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = TextSecondary) }
        }
    )
}
