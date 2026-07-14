package com.example.ui

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.SoundEffectConstants
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.CalculationEntity
import com.example.data.SettingsEntity
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(
    viewModel: CalculatorViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    
    val expression by viewModel.expression.collectAsStateWithLifecycle()
    val result by viewModel.result.collectAsStateWithLifecycle()
    val isError by viewModel.isError.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val historyList by viewModel.history.collectAsStateWithLifecycle()

    var showHistorySheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }

    // Resolve specific theme properties
    val themeColorMap = remember(settings.themeName) {
        getThemeColors(settings.themeName)
    }

    // Helper for haptics/audio click feedback
    val triggerFeedback = {
        if (settings.soundEnabled) {
            view.playSoundEffect(SoundEffectConstants.CLICK)
        }
        if (settings.vibrationEnabled) {
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (vibrator != null && vibrator.hasVibrator()) {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(15, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(15)
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(themeColorMap.backgroundColor)
    ) {
        // High-fidelity generated liquid-glass wallpaper (only for dark themes)
        if (!themeColorMap.isLightTheme) {
            Image(
                painter = painterResource(id = R.drawable.img_liquid_bg_1783951981114),
                contentDescription = "Liquid glass background",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alpha = 0.85f
            )
        }

        // Subtly blended colored orb highlights on top of the background
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    if (themeColorMap.isLightTheme) {
                        // Top-right soft blue blob (equivalent to Tailwind's blue-300 with blur)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFF93C5FD).copy(alpha = 0.45f), Color.Transparent),
                                center = Offset(size.width * 0.95f, size.height * 0.05f),
                                radius = size.width * 0.75f
                            )
                        )
                        // Bottom-left soft indigo blob (equivalent to Tailwind's indigo-300 with blur)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFA5B4FC).copy(alpha = 0.35f), Color.Transparent),
                                center = Offset(size.width * 0.05f, size.height * 0.95f),
                                radius = size.width * 0.85f
                            )
                        )
                    } else {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(themeColorMap.primaryColor.copy(alpha = 0.18f), Color.Transparent),
                                center = Offset(size.width * 0.2f, size.height * 0.3f),
                                radius = size.width * 0.6f
                            )
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(themeColorMap.secondaryColor.copy(alpha = 0.15f), Color.Transparent),
                                center = Offset(size.width * 0.8f, size.height * 0.7f),
                                radius = size.width * 0.7f
                            )
                        )
                    }
                }
        )

        // Safe Area Main Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            
            // Header Section
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Degree/Radian toggle bubble
                Box(
                    modifier = Modifier
                        .glassmorphic(themeColorMap.surfaceColor, themeColorMap.borderColor, borderRadius = 12.dp)
                        .clickable {
                            triggerFeedback()
                            viewModel.toggleDegreeMode()
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("deg_rad_toggle")
                ) {
                    Text(
                        text = if (settings.isDegreeMode) "DEG" else "RAD",
                        color = themeColorMap.primaryColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp
                    )
                }

                // Brand text
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "LIQUID GLASS",
                        color = if (themeColorMap.isLightTheme) Color(0xFF475569) else Color.White.copy(alpha = 0.6f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.SansSerif,
                        letterSpacing = 2.sp
                    )
                    Text(
                        text = "PROFESSIONAL",
                        color = if (themeColorMap.isLightTheme) Color(0xFF2563EB) else themeColorMap.primaryColor.copy(alpha = 0.7f),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Light,
                        fontFamily = FontFamily.SansSerif,
                        letterSpacing = 1.5.sp
                    )
                }

                // Sightings (History) & Settings icons
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = {
                            triggerFeedback()
                            showHistorySheet = true
                        },
                        modifier = Modifier
                            .glassmorphic(themeColorMap.surfaceColor, themeColorMap.borderColor, borderRadius = 12.dp)
                            .size(38.dp)
                            .testTag("history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = "Sightings History",
                            tint = if (themeColorMap.isLightTheme) Color(0xFF334155) else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            triggerFeedback()
                            showSettingsSheet = true
                        },
                        modifier = Modifier
                            .glassmorphic(themeColorMap.surfaceColor, themeColorMap.borderColor, borderRadius = 12.dp)
                            .size(38.dp)
                            .testTag("settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Settings",
                            tint = if (themeColorMap.isLightTheme) Color(0xFF334155) else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Display Monitor Section (Translucent Glass Panel)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.2f)
                    .padding(vertical = 12.dp)
                    .glassmorphic(themeColorMap.surfaceColor, themeColorMap.borderColor, borderRadius = 24.dp)
                    .glassHighlight(24.dp, themeColorMap.borderColor)
                    .padding(20.dp),
                verticalArrangement = Arrangement.Bottom
            ) {
                // Expression Row
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    val scrollState = rememberScrollState()
                    // Auto-scroll expression row to end when user adds keys
                    LaunchedEffect(expression) {
                        scrollState.animateScrollTo(scrollState.maxValue)
                    }
                    Text(
                        text = expression.ifEmpty { "0" },
                        color = if (themeColorMap.isLightTheme) Color(0xFF0F172A) else Color.White,
                        fontSize = if (expression.length > 12) 32.sp else 46.sp,
                        fontWeight = FontWeight.Light,
                        fontFamily = FontFamily.SansSerif,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        modifier = Modifier
                            .horizontalScroll(scrollState)
                            .fillMaxWidth()
                            .testTag("expression_text")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Result Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Small operational indicators (e.g. error, RAD mode active)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (!settings.isDegreeMode) {
                            Badge(containerColor = themeColorMap.primaryColor.copy(alpha = 0.2f)) {
                                Text("RAD", color = themeColorMap.primaryColor, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (settings.scientificModeEnabled) {
                            Badge(containerColor = themeColorMap.secondaryColor.copy(alpha = 0.2f)) {
                                Text("SCI", color = themeColorMap.secondaryColor, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Text(
                        text = result,
                        color = if (isError) Color(0xFFFF5252) else if (themeColorMap.isLightTheme) Color(0xFF4F46E5) else themeColorMap.primaryColor,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.End,
                        modifier = Modifier.testTag("result_text")
                    )
                }
            }

            // Scientific expander card transition
            AnimatedVisibility(
                visible = settings.scientificModeEnabled,
                enter = expandVertically(animationSpec = spring(stiffness = 300f)) + fadeIn(animationSpec = tween(150)),
                exit = shrinkVertically(animationSpec = spring(stiffness = 300f)) + fadeOut(animationSpec = tween(150))
            ) {
                ScientificPanel(
                    onKeyClick = { key ->
                        triggerFeedback()
                        viewModel.onKeyPress(key)
                    },
                    themeColors = themeColorMap
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Main Keypad Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(3f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val gridLayout = remember {
                    listOf(
                        listOf("C", "( )", "%", "÷"),
                        listOf("7", "8", "9", "×"),
                        listOf("4", "5", "6", "-"),
                        listOf("1", "2", "3", "+"),
                        listOf("+/-", "0", ".", "=")
                    )
                }

                // Row representing toggling scientific mode directly at top of keypad
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            triggerFeedback()
                            viewModel.toggleScientificMode()
                        }
                        .glassmorphic(themeColorMap.surfaceColor, themeColorMap.borderColor, borderRadius = 12.dp)
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (settings.scientificModeEnabled) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Toggle Scientific Functions",
                        tint = themeColorMap.primaryColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (settings.scientificModeEnabled) "HIDE SCIENTIFIC FUNCTIONS" else "SHOW SCIENTIFIC FUNCTIONS",
                        color = if (themeColorMap.isLightTheme) Color(0xFF475569) else Color.White.copy(alpha = 0.7f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                gridLayout.forEach { rowKeys ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowKeys.forEach { key ->
                            CalculatorKey(
                                label = key,
                                onClick = {
                                    triggerFeedback()
                                    viewModel.onKeyPress(key)
                                },
                                modifier = Modifier.weight(1f),
                                themeColors = themeColorMap
                            )
                        }
                    }
                }
            }
        }

        // --- SIGHTINGS (HISTORY) BOTTOM SHEET ---
        if (showHistorySheet) {
            ModalBottomSheet(
                onDismissRequest = { showHistorySheet = false },
                containerColor = themeColorMap.backgroundColor.copy(alpha = 0.95f),
                tonalElevation = 8.dp,
                scrimColor = Color.Black.copy(alpha = 0.75f),
                dragHandle = { BottomSheetDefaults.DragHandle(color = Color.White.copy(alpha = 0.3f)) }
            ) {
                HistoryPanel(
                    historyList = historyList,
                    onItemSelect = { expressionSelected ->
                        triggerFeedback()
                        viewModel.onKeyPress("C") // Clear first
                        expressionSelected.forEach { char ->
                            // Handle words like sin(, log( etc
                            viewModel.onKeyPress(char.toString())
                        }
                        showHistorySheet = false
                    },
                    onDeleteItem = { id ->
                        triggerFeedback()
                        viewModel.deleteHistoryItem(id)
                    },
                    onClearAll = {
                        triggerFeedback()
                        viewModel.clearAllHistory()
                    },
                    themeColors = themeColorMap
                )
            }
        }

        // --- SETTINGS BOTTOM SHEET ---
        if (showSettingsSheet) {
            ModalBottomSheet(
                onDismissRequest = { showSettingsSheet = false },
                containerColor = themeColorMap.backgroundColor.copy(alpha = 0.95f),
                tonalElevation = 8.dp,
                scrimColor = Color.Black.copy(alpha = 0.75f),
                dragHandle = { BottomSheetDefaults.DragHandle(color = Color.White.copy(alpha = 0.3f)) }
            ) {
                SettingsPanel(
                    settings = settings,
                    onThemeChange = { theme ->
                        triggerFeedback()
                        viewModel.updateTheme(theme)
                    },
                    onSoundToggle = { sound ->
                        triggerFeedback()
                        viewModel.toggleSound(sound)
                    },
                    onVibrationToggle = { vib ->
                        triggerFeedback()
                        viewModel.toggleVibration(vib)
                    },
                    onPrecisionChange = { prec ->
                        triggerFeedback()
                        viewModel.updatePrecision(prec.toInt())
                    },
                    themeColors = themeColorMap
                )
            }
        }
    }
}

// --- SUB-COMPONENTS ---

@Composable
fun ScientificPanel(
    onKeyClick: (String) -> Unit,
    themeColors: ThemeColorMap
) {
    val sciKeys = remember {
        listOf(
            listOf("sin(", "cos(", "tan(", "^"),
            listOf("asin(", "acos(", "atan(", "!"),
            listOf("log(", "ln(", "sqrt(", "e"),
            listOf("π", "cbrt(", "(", ")")
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassmorphic(themeColors.surfaceColor, themeColors.borderColor, borderRadius = 20.dp)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        sciKeys.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { key ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .glassmorphic(
                                themeColors.surfaceColor.copy(alpha = 0.15f),
                                themeColors.borderColor.copy(alpha = 0.25f),
                                borderRadius = 10.dp
                            )
                            .clickable { onKeyClick(key) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = key.replace("(", ""),
                            color = themeColors.primaryColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CalculatorKey(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    themeColors: ThemeColorMap
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val animatedScale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1.0f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 800f),
        label = "Button click scale"
    )

    // Determine specific key coloring
    val isLight = themeColors.isLightTheme
    val borderRadius = if (isLight) 28.dp else 20.dp

    val keyBg = when (label) {
        "=" -> themeColors.primaryColor
        "C" -> if (isLight) Color(0xFFFEE2E2).copy(alpha = 0.85f) else Color(0xFFE53935).copy(alpha = 0.35f)
        "⌫" -> if (isLight) Color.White.copy(alpha = 0.85f) else Color(0xFFFF9100).copy(alpha = 0.35f)
        "+", "-", "×", "÷" -> if (isLight) themeColors.secondaryColor else themeColors.secondaryColor.copy(alpha = 0.3f)
        "%", "( )" -> if (isLight) Color(0xFFDBEAFE).copy(alpha = 0.85f) else themeColors.secondaryColor.copy(alpha = 0.3f)
        else -> if (isLight) Color.White.copy(alpha = 0.85f) else themeColors.surfaceColor
    }

    val keyBorder = when (label) {
        "=" -> themeColors.primaryColor.copy(alpha = 0.8f)
        "C" -> if (isLight) Color(0xFFFCA5A5).copy(alpha = 0.5f) else Color(0xFFE53935).copy(alpha = 0.6f)
        "⌫" -> if (isLight) Color(0xFFE2E8F0).copy(alpha = 0.5f) else Color(0xFFFF9100).copy(alpha = 0.6f)
        "+", "-", "×", "÷" -> if (isLight) themeColors.secondaryColor else themeColors.secondaryColor.copy(alpha = 0.5f)
        "%", "( )" -> if (isLight) Color(0xFF93C5FD).copy(alpha = 0.5f) else themeColors.secondaryColor.copy(alpha = 0.5f)
        else -> themeColors.borderColor
    }

    val labelColor = when (label) {
        "=" -> Color.White
        "C" -> if (isLight) Color(0xFFDC2626) else Color(0xFFFF8A80)
        "⌫" -> if (isLight) Color(0xFF475569) else Color(0xFFFFD180)
        "+", "-", "×", "÷" -> if (isLight) Color.White else themeColors.primaryColor
        "%", "( )" -> if (isLight) Color(0xFF2563EB) else themeColors.primaryColor
        else -> if (isLight) Color(0xFF334155) else Color.White
    }

    Box(
        modifier = modifier
            .aspectRatio(1.2f)
            .scale(animatedScale)
            .glassmorphic(keyBg, keyBorder, borderRadius = borderRadius)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag("key_$label"),
        contentAlignment = Alignment.Center
    ) {
        if (label == "⌫") {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Backspace,
                contentDescription = "Backspace",
                tint = labelColor,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Text(
                text = label,
                color = labelColor,
                fontSize = if (label.length > 2) 16.sp else 22.sp,
                fontWeight = if (label == "=") FontWeight.ExtraBold else FontWeight.Medium,
                fontFamily = FontFamily.SansSerif
            )
        }
    }
}

@Composable
fun HistoryPanel(
    historyList: List<CalculationEntity>,
    onItemSelect: (String) -> Unit,
    onDeleteItem: (Int) -> Unit,
    onClearAll: () -> Unit,
    themeColors: ThemeColorMap
) {
    val isLight = themeColors.isLightTheme
    val textColor = if (isLight) Color(0xFF0F172A) else Color.White
    val subTextColor = if (isLight) Color(0xFF475569) else Color.White.copy(alpha = 0.5f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.7f)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Calculation History",
                color = textColor,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            if (historyList.isNotEmpty()) {
                TextButton(onClick = onClearAll) {
                    Text("Clear All", color = Color(0xFFFF5252), fontSize = 14.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (historyList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = "Empty",
                        tint = if (isLight) Color(0xFF94A3B8) else Color.White.copy(alpha = 0.2f),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No calculations found",
                        color = subTextColor,
                        fontSize = 14.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(historyList, key = { it.id }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassmorphic(
                                themeColors.surfaceColor,
                                themeColors.borderColor.copy(alpha = 0.3f),
                                borderRadius = 16.dp
                            )
                            .clickable { onItemSelect(item.expression) }
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.expression,
                                color = if (isLight) Color(0xFF1E293B) else Color.White.copy(alpha = 0.8f),
                                fontSize = 16.sp,
                                fontFamily = FontFamily.SansSerif
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "= ${item.result}",
                                color = themeColors.primaryColor,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        IconButton(onClick = { onDeleteItem(item.id) }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete",
                                tint = if (isLight) Color(0xFF64748B) else Color.White.copy(alpha = 0.4f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsPanel(
    settings: SettingsEntity,
    onThemeChange: (String) -> Unit,
    onSoundToggle: (Boolean) -> Unit,
    onVibrationToggle: (Boolean) -> Unit,
    onPrecisionChange: (Float) -> Unit,
    themeColors: ThemeColorMap
) {
    val isLight = themeColors.isLightTheme
    val textColor = if (isLight) Color(0xFF0F172A) else Color.White
    val subTextColor = if (isLight) Color(0xFF475569) else Color.White.copy(alpha = 0.5f)
    val dividerColor = if (isLight) Color(0x1F000000) else Color.White.copy(alpha = 0.1f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp)
            .navigationBarsPadding()
    ) {
        Text(
            text = "Liquid Customization",
            color = textColor,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Theme Selector
        Text(
            text = "SELECT LIQUID SYSTEM",
            color = subTextColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        val themes = listOf("Sleek Interface", "Liquid Glass", "Liquid Neon", "Liquid Emerald", "Liquid Sunset")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // First Row: 3 items
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                themes.take(3).forEach { theme ->
                    val isSelected = settings.themeName == theme
                    val colors = getThemeColors(theme)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isSelected) colors.primaryColor.copy(alpha = 0.25f)
                                else if (isLight) Color.Black.copy(alpha = 0.04f)
                                else Color.White.copy(alpha = 0.05f)
                            )
                            .border(
                                width = 1.5.dp,
                                color = if (isSelected) colors.primaryColor else Color.Transparent,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onThemeChange(theme) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = theme.substringAfter(" "),
                            color = if (isSelected) colors.primaryColor else if (isLight) Color(0xFF334155) else Color.White.copy(alpha = 0.7f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Second Row: Remaining items
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                themes.drop(3).forEach { theme ->
                    val isSelected = settings.themeName == theme
                    val colors = getThemeColors(theme)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isSelected) colors.primaryColor.copy(alpha = 0.25f)
                                else if (isLight) Color.Black.copy(alpha = 0.04f)
                                else Color.White.copy(alpha = 0.05f)
                            )
                            .border(
                                width = 1.5.dp,
                                color = if (isSelected) colors.primaryColor else Color.Transparent,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onThemeChange(theme) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = theme.substringAfter(" "),
                            color = if (isSelected) colors.primaryColor else if (isLight) Color(0xFF334155) else Color.White.copy(alpha = 0.7f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                // Spacer item to align the row nicely
                Spacer(modifier = Modifier.weight(1f))
            }
        }

        HorizontalDivider(color = dividerColor, modifier = Modifier.padding(bottom = 16.dp))

        // Precision adjustment slider
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Decimal Precision",
                color = textColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "${settings.decimalPrecision} places",
                color = themeColors.primaryColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }
        Slider(
            value = settings.decimalPrecision.toFloat(),
            onValueChange = onPrecisionChange,
            valueRange = 2f..10f,
            steps = 7,
            colors = SliderDefaults.colors(
                thumbColor = themeColors.primaryColor,
                activeTrackColor = themeColors.primaryColor,
                inactiveTrackColor = if (isLight) Color.Black.copy(alpha = 0.1f) else Color.White.copy(alpha = 0.1f)
            ),
            modifier = Modifier.padding(bottom = 16.dp)
        )

        HorizontalDivider(color = dividerColor, modifier = Modifier.padding(bottom = 16.dp))

        // Sound Feedback toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Keypad Sound Effects",
                    color = textColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Play dynamic clicks on touch",
                    color = subTextColor,
                    fontSize = 12.sp
                )
            }
            Switch(
                checked = settings.soundEnabled,
                onCheckedChange = onSoundToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = themeColors.primaryColor,
                    checkedTrackColor = themeColors.primaryColor.copy(alpha = 0.4f),
                    uncheckedThumbColor = if (isLight) Color(0xFF94A3B8) else Color.White.copy(alpha = 0.3f),
                    uncheckedTrackColor = if (isLight) Color(0xFFCBD5E1) else Color.White.copy(alpha = 0.1f)
                )
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Vibration / Tactile feedback toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Haptic Vibration",
                    color = textColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Gentle physical click vibrations",
                    color = subTextColor,
                    fontSize = 12.sp
                )
            }
            Switch(
                checked = settings.vibrationEnabled,
                onCheckedChange = onVibrationToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = themeColors.primaryColor,
                    checkedTrackColor = themeColors.primaryColor.copy(alpha = 0.4f),
                    uncheckedThumbColor = if (isLight) Color(0xFF94A3B8) else Color.White.copy(alpha = 0.3f),
                    uncheckedTrackColor = if (isLight) Color(0xFFCBD5E1) else Color.White.copy(alpha = 0.1f)
                )
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Engine Version: 1.2.0 • Solid Room DB Cash",
            color = if (isLight) Color(0xFF94A3B8) else Color.White.copy(alpha = 0.25f),
            fontSize = 10.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// --- RENDERING MODIFIERS ---

fun Modifier.glassmorphic(
    backgroundColor: Color,
    borderColor: Color,
    borderRadius: Dp = 24.dp
) = this
    .clip(RoundedCornerShape(borderRadius))
    .background(backgroundColor)
    .border(width = 1.dp, color = borderColor, shape = RoundedCornerShape(borderRadius))

fun Modifier.glassHighlight(
    borderRadius: Dp = 24.dp,
    borderColor: Color
) = this.drawBehind {
    val strokeWidth = 1.dp.toPx()
    val path = Path().apply {
        addRoundRect(
            RoundRect(
                rect = Rect(0f, 0f, size.width, size.height),
                cornerRadius = CornerRadius(borderRadius.toPx())
            )
        )
    }
    drawPath(
        path = path,
        color = borderColor,
        style = Stroke(width = strokeWidth)
    )
    
    // Smooth diagonal gloss highlight imitating liquid glass surface reflection
    val glossBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.12f),
            Color.White.copy(alpha = 0.02f),
            Color.Transparent
        ),
        start = Offset(0f, 0f),
        end = Offset(size.width * 0.35f, size.height * 0.35f)
    )
    drawRoundRect(
        brush = glossBrush,
        cornerRadius = CornerRadius(borderRadius.toPx())
    )
}

// --- COLORS DATA MODEL ---

data class ThemeColorMap(
    val primaryColor: Color,
    val secondaryColor: Color,
    val backgroundColor: Color,
    val surfaceColor: Color,
    val borderColor: Color,
    val isLightTheme: Boolean = false
)

fun getThemeColors(themeName: String): ThemeColorMap {
    return when (themeName) {
        "Sleek Interface" -> ThemeColorMap(
            primaryColor = Color(0xFF4F46E5), // Indigo-600
            secondaryColor = Color(0xFF2563EB), // Blue-500
            backgroundColor = Color(0xFFE8F0F7), // Light Slate Blue
            surfaceColor = Color(0x66FFFFFF), // Translucent white/40
            borderColor = Color(0x3E3B82F6), // Soft blue-tinted border / 25% opacity
            isLightTheme = true
        )
        "Liquid Neon" -> ThemeColorMap(
            primaryColor = Color(0xFFFF007F),
            secondaryColor = Color(0xFF9400FF),
            backgroundColor = Color(0xFF0B0515),
            surfaceColor = Color(0x28230B33),
            borderColor = Color(0x3EFFFF007F)
        )
        "Liquid Emerald" -> ThemeColorMap(
            primaryColor = Color(0xFF00FF88),
            secondaryColor = Color(0xFF00A254),
            backgroundColor = Color(0xFF020E09),
            surfaceColor = Color(0x28032412),
            borderColor = Color(0x3E00FF88)
        )
        "Liquid Sunset" -> ThemeColorMap(
            primaryColor = Color(0xFFFF7B00),
            secondaryColor = Color(0xFFFF3300),
            backgroundColor = Color(0xFF0E0704),
            surfaceColor = Color(0x282D0C03),
            borderColor = Color(0x3EFFFF7B00)
        )
        else -> ThemeColorMap( // "Liquid Glass"
            primaryColor = Color(0xFF00F0FF),
            secondaryColor = Color(0xFF007BFF),
            backgroundColor = Color(0xFF070B12),
            surfaceColor = Color(0x28102235),
            borderColor = Color(0x3E00F0FF)
        )
    }
}
