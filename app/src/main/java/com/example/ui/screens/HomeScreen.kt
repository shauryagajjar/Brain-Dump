package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.BrainDump
import com.example.data.model.CategorizedItem
import com.example.data.repository.SortingResult
import com.example.ui.viewmodel.BrainDumpViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

// --- Magnificent Translucent Light-Glass Visual Theme ---
val DarkSpaceBg = Color(0xFFF3F5F8) // Soft alabaster white base canvas
val GlassCardColor = Color(0x7FFFFFFF) // Soft light translucent white frosted glass panel
val GlassBorderColor = Color(0x60FFFFFF) // Delicate frosted bright white edge line
val TranslucentBlack = Color(0xF2FFFFFF) // Rich frosted white backdrop for actions/modals

// High-contrast, elegant dark-slate colors for text readability
val GlassPrimaryText = Color(0xFF1C1C1E) // Pure charcoal slate (extremely legible)
val GlassMutedText = Color(0xFF5A5F6E) // Soft carbon gray for secondary subheadings
val GlassHighlightText = Color(0xFF000000) // Complete pure black

// Saturated, Beautiful Pastel Category Accent Colors (high contrast, extremely readable)
val GlassGreen = Color(0xFF1E824C)   // Deep Forest Emerald (for To-dos)
val GlassPink = Color(0xFFB82E6C)    // Royal Rose Magenta (for Shopping Cores)
val GlassYellow = Color(0xFFC06A00)  // Noble Amber Bronze (for Actions & Ideas)
val GlassCyan = Color(0xFF0C5F90)    // Brilliant Ocean Cobalt (for Bookmarks & Links)

// Inspiring curated quotes list
val INSPIRING_QUOTES = listOf(
    "Your mind is for having ideas, not holding them." to "David Allen",
    "Clutter in your mind is like static on the radio. Clear the frequency." to "Modern Zen Wisdom",
    "Simplicity is the ultimate sophistication of clear thoughts." to "Leonardo da Vinci",
    "Out of clutter, find simplicity. From discord, find harmony." to "Albert Einstein",
    "Focus is a matter of deciding what things you're not going to do." to "John Carmack",
    "Write it down, let it go, and make space for what truly matters." to "Thought Architect",
    "Simplicity is completion. Order is the shape upon which beauty depends." to "Pearl S. Buck",
    "A clear mind leads to clear decisions and outstanding craft." to "Mindfulness Rule",
    "Your brain is a processor, not a hard drive. Free the stream." to "Cognitive Theory",
    "Simplify your thoughts, amplify your results, enjoy the flow." to "Productivity Law"
)

sealed interface TabScreen {
    object Home : TabScreen
    object Capture : TabScreen
    object Boards : TabScreen
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: BrainDumpViewModel,
    modifier: Modifier = Modifier
) {
    var currentTab by remember { mutableStateOf<TabScreen>(TabScreen.Home) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val context = LocalContext.current

    val unsortedDumps by viewModel.rawDumps.collectAsStateWithLifecycle()
    val sortedItems by viewModel.categorizedItems.collectAsStateWithLifecycle()
    val isSorting by viewModel.isSorting.collectAsStateWithLifecycle()
    val sortingStatus by viewModel.sortingStatus.collectAsStateWithLifecycle()
    val rawText by viewModel.rawInputText.collectAsStateWithLifecycle()

    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotificationPermission = isGranted
        if (isGranted) {
            Toast.makeText(context, "🔔 Notification alarms configured successfully!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "⚠️ Notifications blocked. Scheduled alerts will be silent.", Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(Unit) {
        if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(sortingStatus) {
        sortingStatus?.let {
            when (it) {
                is SortingResult.Success -> {
                    Toast.makeText(context, "✨ [SORTED]: ${it.addedCount} items magically categorized by AI!", Toast.LENGTH_LONG).show()
                }
                is SortingResult.NoDumps -> {
                    Toast.makeText(context, "🔍 No raw thoughts found to sort.", Toast.LENGTH_SHORT).show()
                }
                is SortingResult.Error -> {
                    Toast.makeText(context, "❌ Error: ${it.message}", Toast.LENGTH_LONG).show()
                }
            }
            viewModel.clearSortingStatus()
        }
    }

    var showStartingPage by remember { mutableStateOf(false) }

    GlassmorphicBackground {
        AnimatedContent(
            targetState = showStartingPage,
            transitionSpec = {
                fadeIn(animationSpec = tween(400)) togetherWith fadeOut(animationSpec = tween(400))
            },
            label = "starting_page_transition"
        ) { isStarting ->
            if (isStarting) {
                StartingPage(onEnterClick = { showStartingPage = false })
            } else {
                Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(GlassPink.copy(alpha = 0.9f))
                            .clickable { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "🔔 REQUIRE ALARM PERMISSIONS: CLICK TO ENABLE",
                            color = Color.White,
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            },
            bottomBar = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = 16.dp, start = 16.dp, end = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(32.dp))
                            .background(Color.White.copy(alpha = 0.6f))
                            .border(1.dp, GlassBorderColor.copy(alpha = 0.6f), RoundedCornerShape(32.dp))
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // HOME BUTTON
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(28.dp))
                                .background(if (currentTab == TabScreen.Home) GlassPrimaryText else Color.Transparent)
                                .clickable { currentTab = TabScreen.Home }
                                .padding(vertical = 12.dp)
                                .testTag("home_tab"),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Home,
                                contentDescription = "Home screen tab",
                                tint = if (currentTab == TabScreen.Home) Color.White else GlassMutedText
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "HOME",
                                fontSize = 12.sp,
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (currentTab == TabScreen.Home) Color.White else GlassMutedText
                            )
                        }

                        // CAPTURE BUTTON
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(28.dp))
                                .background(if (currentTab == TabScreen.Capture) GlassPrimaryText else Color.Transparent)
                                .clickable { currentTab = TabScreen.Capture }
                                .padding(vertical = 12.dp)
                                .testTag("capture_tab"),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.FlashOn,
                                contentDescription = "Capture screen tab",
                                tint = if (currentTab == TabScreen.Capture) Color.White else GlassMutedText
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "CAPTURE",
                                fontSize = 12.sp,
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (currentTab == TabScreen.Capture) Color.White else GlassMutedText
                            )
                        }

                        // BOARDS BUTTON
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(28.dp))
                                .background(if (currentTab == TabScreen.Boards) GlassPrimaryText else Color.Transparent)
                                .clickable { currentTab = TabScreen.Boards }
                                .padding(vertical = 12.dp)
                                .testTag("dashboard_tab"),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Dashboard,
                                contentDescription = "Dashboard screen tab",
                                tint = if (currentTab == TabScreen.Boards) Color.White else GlassMutedText
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "BOARDS",
                                fontSize = 12.sp,
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (currentTab == TabScreen.Boards) Color.White else GlassMutedText
                            )
                        }
                    }
                }
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(300)) togetherWith fadeOut(animationSpec = tween(300))
                    },
                    modifier = Modifier.fillMaxSize(),
                    label = "tab_animation"
                ) { targetState ->
                    when (targetState) {
                        is TabScreen.Home -> {
                            HomeTab(
                                viewModel = viewModel,
                                sortedItems = sortedItems,
                                isSorting = isSorting,
                                onNavigateToCapture = {
                                    currentTab = TabScreen.Capture
                                }
                            )
                        }
                        is TabScreen.Capture -> {
                            CaptureTab(
                                rawText = rawText,
                                onTextChange = viewModel::onInputChange,
                                onSave = {
                                    viewModel.saveRawDump()
                                    keyboardController?.hide()
                                },
                                unsortedDumps = unsortedDumps,
                                onDeleteDump = viewModel::deleteRawDump,
                                onTriggerSort = {
                                    currentTab = TabScreen.Home
                                    viewModel.triggerSort()
                                }
                            )
                        }
                        is TabScreen.Boards -> {
                            DashboardTab(
                                viewModel = viewModel,
                                sortedItems = sortedItems,
                                unsortedCount = unsortedDumps.filter { !it.isSorted }.size,
                                isSorting = isSorting,
                                onTriggerSort = viewModel::triggerSort
                            )
                        }
                    }
                }
            }
        }
            }
        }
    }
}

@Composable
fun StartingPage(
    onEnterClick: () -> Unit
) {
    val context = LocalContext.current
    // Select inspiring dynamic quote every time
    val activeQuote = remember { INSPIRING_QUOTES.random() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(28.dp),
            modifier = Modifier.widthIn(max = 480.dp)
        ) {
            // Elegant Brain Wave Animated Orbs/Canvas styled for Light theme
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .clip(RoundedCornerShape(55.dp))
                    .background(Color.White.copy(alpha = 0.5f))
                    .border(1.5.dp, GlassBorderColor.copy(alpha = 0.8f), RoundedCornerShape(55.dp)),
                contentAlignment = Alignment.Center
            ) {
                val infiniteTransition = rememberInfiniteTransition(label = "pulse_icon")
                val scale by infiniteTransition.animateFloat(
                    initialValue = 0.92f,
                    targetValue = 1.08f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1500, easing = EaseInOutSine),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "scale"
                )
                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .clip(RoundedCornerShape(45.dp))
                        .background(Color.White.copy(alpha = 0.3f * scale))
                        .border(1.dp, GlassBorderColor.copy(alpha = 0.4f * scale), RoundedCornerShape(45.dp))
                )
                Icon(
                    imageVector = Icons.Default.Psychology,
                    contentDescription = "Brain Dump Symbol",
                    tint = GlassPrimaryText,
                    modifier = Modifier.size(56.dp)
                )
            }

            // Beautiful styled branding and central inspiring quote
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "BRAIN DUMP",
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Black,
                    fontSize = 42.sp,
                    color = GlassPrimaryText,
                    letterSpacing = 4.sp,
                    textAlign = TextAlign.Center
                )

                // Elegant quote rendering card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "“${activeQuote.first}”",
                            fontFamily = FontFamily.Serif,
                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                            fontWeight = FontWeight.Medium,
                            fontSize = 22.sp,
                            lineHeight = 30.sp,
                            color = GlassPrimaryText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                        )
                        Text(
                            text = "— ${activeQuote.second}",
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = GlassMutedText,
                            letterSpacing = 1.2.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Explanatory premium frosted glass card in Light style
            GlassContainer(
                borderColor = GlassBorderColor.copy(alpha = 0.7f),
                backgroundColor = Color.White.copy(alpha = 0.35f)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Text(
                        text = "ZERO-FRICTION COGNITIVE MATRIX",
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp,
                        color = GlassCyan,
                        letterSpacing = 1.5.sp,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "Unburden your thoughts. Capture messy ideas, tasks, lists, or URLs completely unformatted. Our background Gemini cognitive engine will classify, file, and schedule alerts with absolute precision.",
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        color = GlassPrimaryText.copy(alpha = 0.9f),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Simple micro metric indicators in vibrant light-mode colors
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(GlassGreen)
                            )
                            Text(
                                text = "OFFLINE SECURE",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = GlassMutedText,
                                fontFamily = FontFamily.SansSerif
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(GlassCyan)
                            )
                            Text(
                                text = "GEMINI ACTIVE",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = GlassMutedText,
                                fontFamily = FontFamily.SansSerif
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Massive sleek primary black button to enter
            Button(
                onClick = onEnterClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GlassPrimaryText,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("launch_workspace_button")
            ) {
                Text(
                    text = "INITIATE COGNITIVE DUMP",
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Default.ArrowForward,
                    contentDescription = "Forward Icon",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

// --- Fluent Glass Container (Frosted Panel) ---
@Composable
fun GlassContainer(
    modifier: Modifier = Modifier,
    borderColor: Color = GlassBorderColor,
    backgroundColor: Color = GlassCardColor,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = backgroundColor
        ),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            content()
        }
    }
}

// --- Glowing Pastel Ambient Background Highlights ---
@Composable
fun GlassmorphicBackground(content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkSpaceBg)
    ) {
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            // Soft emerald upper right ambient glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x241E824C), Color.Transparent),
                    center = androidx.compose.ui.geometry.Offset(size.width * 0.85f, size.height * 0.15f),
                    radius = size.width * 0.75f
                ),
                radius = size.width * 0.75f,
                center = androidx.compose.ui.geometry.Offset(size.width * 0.85f, size.height * 0.15f)
            )

            // Soft royal rose magenta lower left ambient glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x20B82E6C), Color.Transparent),
                    center = androidx.compose.ui.geometry.Offset(size.width * 0.12f, size.height * 0.80f),
                    radius = size.width * 0.85f
                ),
                radius = size.width * 0.85f,
                center = androidx.compose.ui.geometry.Offset(size.width * 0.12f, size.height * 0.80f)
            )

            // Soft warm gold/amber center-right ambient glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x18C06A00), Color.Transparent),
                    center = androidx.compose.ui.geometry.Offset(size.width * 0.75f, size.height * 0.60f),
                    radius = size.width * 0.70f
                ),
                radius = size.width * 0.70f,
                center = androidx.compose.ui.geometry.Offset(size.width * 0.75f, size.height * 0.60f)
            )
        }

        content()
    }
}

// --- Elegant Pulsing Ambient Text Warning ---
@Composable
fun PulsingStatusText(
    text: String,
    color: Color,
    fontSize: androidx.compose.ui.unit.TextUnit = 11.sp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    Text(
        text = text,
        color = color.copy(alpha = alpha),
        fontFamily = FontFamily.SansSerif,
        fontSize = fontSize,
        fontWeight = FontWeight.Bold
    )
}

@Composable
fun CaptureTab(
    rawText: String,
    onTextChange: (String) -> Unit,
    onSave: () -> Unit,
    unsortedDumps: List<BrainDump>,
    onDeleteDump: (Int) -> Unit,
    onTriggerSort: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Clean Minimalist Header (no quotes)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            Text(
                text = "CAPTURE THOUGHTS",
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Black,
                fontSize = 28.sp,
                color = GlassPrimaryText,
                letterSpacing = (-0.5).sp
            )
            Text(
                text = "Dump unstructured speech, tasks, ideas or items below",
                fontFamily = FontFamily.SansSerif,
                fontSize = 14.sp,
                color = GlassMutedText,
                fontWeight = FontWeight.SemiBold
            )
        }

        // Sleek Input Panel inside Frosted Card
        GlassContainer(
            borderColor = GlassBorderColor.copy(alpha = 0.7f),
            backgroundColor = Color.White.copy(alpha = 0.35f)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                Icon(Icons.Default.Insights, contentDescription = "Ai core input", tint = GlassCyan, modifier = Modifier.size(18.dp))
                Text(
                    text = "COGNITIVE CAPTURE MATRIX",
                    color = GlassCyan,
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
            }

            OutlinedTextField(
                value = rawText,
                onValueChange = onTextChange,
                placeholder = {
                    Text(
                        text = "Dump whatever is on your mind...\ne.g., 'remind me to buy milk tomorrow at 5pm'\n'get grocery items weekend'\n'awesome project idea for localized LLMs'",
                        color = GlassMutedText.copy(alpha = 0.55f),
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 16.sp,
                        lineHeight = 24.sp
                    )
                },
                textStyle = LocalTextStyle.current.copy(
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 18.sp,
                    color = GlassPrimaryText
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    cursorColor = GlassPrimaryText
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .testTag("thought_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SIZE: ${rawText.length} CHARS",
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 13.sp,
                    color = GlassMutedText,
                    fontWeight = FontWeight.Bold
                )

                Button(
                    onClick = onSave,
                    enabled = rawText.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GlassPrimaryText,
                        contentColor = Color.White,
                        disabledContainerColor = GlassPrimaryText.copy(alpha = 0.12f),
                        disabledContentColor = GlassPrimaryText.copy(alpha = 0.35f)
                    ),
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("dump_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Save icon", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "SAVE THOUGHT",
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp
                    )
                }
            }
        }

        // Action Quick Sorter Banner (Pulsing warm-yellow card)
        val pendingCount = unsortedDumps.filter { !it.isSorted }.size
        if (pendingCount > 0) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onTriggerSort() }
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                GlassYellow.copy(alpha = 0.18f),
                                GlassYellow.copy(alpha = 0.08f)
                            )
                        )
                    )
                    .border(1.5.dp, GlassYellow.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PulsingStatusText(text = "⚡ PENDING:", color = GlassYellow, fontSize = 13.sp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$pendingCount UNSORTED THOUGHTS RECEIVED",
                            color = GlassPrimaryText,
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Tap to execute Gemini sorting routine now",
                            color = GlassMutedText,
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        tint = GlassYellow,
                        contentDescription = "Run Sorter Action",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Thoughts heap header
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "THOUGHTS CAPTURE BUFFER",
                color = GlassPrimaryText,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Black,
                fontSize = 15.sp,
                letterSpacing = 1.sp
            )
            Surface(
                color = Color.White.copy(alpha = 0.5f),
                border = BorderStroke(1.2.dp, GlassBorderColor.copy(alpha = 0.8f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "${unsortedDumps.size} ITEMS",
                    color = GlassCyan,
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        if (unsortedDumps.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AllInbox,
                        contentDescription = "Empty memory buffer",
                        tint = GlassMutedText.copy(alpha = 0.4f),
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        text = "BUFFER CLEAR",
                        color = GlassPrimaryText,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Type text ideas above. AI will automatically sort and category schedule precise reminder notifications.",
                        color = GlassMutedText,
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(unsortedDumps, key = { it.id }) { dump ->
                    MessyDumpItem(
                        dump = dump,
                        onDelete = { onDeleteDump(dump.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun MessyDumpItem(
    dump: BrainDump,
    onDelete: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.45f))
            .border(1.2.dp, if (dump.isSorted) GlassBorderColor.copy(alpha = 0.8f) else GlassYellow.copy(alpha = 0.62f), RoundedCornerShape(16.dp))
            .testTag("messy_item_${dump.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (dump.isSorted) GlassMutedText else GlassYellow)
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = dump.content,
                    color = GlassPrimaryText,
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (dump.isSorted) "ORGANIZED BY AI" else "PENDING SORTING",
                    color = if (dump.isSorted) GlassMutedText else GlassYellow,
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Remove thought",
                    tint = GlassPink,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun HomeTab(
    viewModel: BrainDumpViewModel,
    sortedItems: List<CategorizedItem>,
    isSorting: Boolean,
    onNavigateToCapture: () -> Unit
) {
    var selectedItemForEdit by remember { mutableStateOf<CategorizedItem?>(null) }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Modern Premium Header (Bigger fonts and better fonts)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            Text(
                text = "MY WORKSPACE",
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Black,
                fontSize = 32.sp,
                color = GlassPrimaryText,
                letterSpacing = (-0.5).sp
            )
            Text(
                text = "Unified stream of all your sorted, actionable items",
                fontFamily = FontFamily.SansSerif,
                fontSize = 14.sp,
                color = GlassMutedText,
                fontWeight = FontWeight.Bold
            )
        }

        // Summary Statistics Bar inside a beautiful translucent glassy row
        GlassContainer(
            borderColor = GlassBorderColor.copy(alpha = 0.7f),
            backgroundColor = Color.White.copy(alpha = 0.35f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "TOTAL ACTION ITEMS",
                        color = GlassPrimaryText,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "Across all customized boards",
                        color = GlassMutedText,
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                
                Surface(
                    color = GlassGreen.copy(alpha = 0.15f),
                    border = BorderStroke(1.2.dp, GlassGreen.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "${sortedItems.size} PLANNED",
                        color = GlassGreen,
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // List of all items
        if (sortedItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "No tasks",
                        tint = GlassGreen,
                        modifier = Modifier.size(64.dp)
                    )
                    Text(
                        text = "ALL CLEAR!",
                        color = GlassPrimaryText,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Black,
                        fontSize = 20.sp,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "Capture some raw stream ideas of yours, toggle AI sorter, and see them rendered cleanly.",
                        color = GlassMutedText,
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onNavigateToCapture,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GlassPrimaryText,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Default.FlashOn, contentDescription = "Capture", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "START CAPTURING",
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(sortedItems, key = { it.id }) { item ->
                    DashboardItemRow(
                        item = item,
                        onCompletedToggle = { isChecked ->
                            viewModel.toggleItemCompletion(item, isChecked)
                        },
                        onEditClicked = {
                            selectedItemForEdit = item
                        },
                        onDeleteClicked = {
                            viewModel.deleteCategorizedItem(item.id)
                        }
                    )
                }
            }
        }
    }

    // Reuse existing Edit item dialog
    selectedItemForEdit?.let { item ->
        var editContent by remember { mutableStateOf(item.content) }
        Dialog(onDismissRequest = { selectedItemForEdit = null }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(TranslucentBlack)
                    .border(1.2.dp, GlassBorderColor.copy(alpha = 0.85f), RoundedCornerShape(24.dp))
                    .padding(20.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "MODIFY ITEM RECORDS",
                        color = GlassPrimaryText,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp,
                        letterSpacing = 1.sp
                    )

                    OutlinedTextField(
                        value = editContent,
                        onValueChange = { editContent = it },
                        textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.SansSerif, fontSize = 16.sp, color = GlassPrimaryText),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = GlassPrimaryText,
                            unfocusedTextColor = GlassPrimaryText,
                            focusedBorderColor = GlassPrimaryText,
                            unfocusedBorderColor = GlassBorderColor.copy(alpha = 0.8f),
                            cursorColor = GlassPrimaryText
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { selectedItemForEdit = null }) {
                            Text("CANCEL", color = GlassPink, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (editContent.isNotBlank()) {
                                    viewModel.editItemContent(item, editContent)
                                    selectedItemForEdit = null
                                }
                            },
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = GlassPrimaryText, contentColor = Color.White)
                        ) {
                            Text("UPDATE", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DashboardTab(
    viewModel: BrainDumpViewModel,
    sortedItems: List<CategorizedItem>,
    unsortedCount: Int,
    isSorting: Boolean,
    onTriggerSort: () -> Unit
) {
    var selectedCategoryFilter by remember { mutableStateOf("All") }
    var selectedItemForEdit by remember { mutableStateOf<CategorizedItem?>(null) }
    var showingAddDialog by remember { mutableStateOf(false) }
    var targetAddCategory by remember { mutableStateOf("todos") }
    var searchQuery by remember { mutableStateOf("") }

    val categories = listOf("All", "todos", "shopping_list", "project_ideas", "bookmarks")
    val categoryDisplayNames = mapOf(
        "All" to "ALL CORES",
        "todos" to "⚡ TO-DO",
        "shopping_list" to "🛒 STORE",
        "project_ideas" to "💡 IDEAS",
        "bookmarks" to "🔖 WEB"
    )

    val filteredItems = sortedItems.filter { item ->
        val categoryMatch = selectedCategoryFilter == "All" || item.category == selectedCategoryFilter
        val textMatch = searchQuery.isBlank() || item.content.contains(searchQuery, ignoreCase = true)
        categoryMatch && textMatch
    }

    val terminalLines = listOf(
        "> Syncing local storage cache...",
        "> Initializing secure direct REST pipeline...",
        "> Dispatching daily dataset to Gemini model processor...",
        "> Parsing chronological parameters relative to local time...",
        "> Extracting alarm triggers & scheduling native system notifications...",
        "> Committing results secure offline-first..."
    )
    var visibleLinesCount by remember { mutableStateOf(1) }

    LaunchedEffect(isSorting) {
        if (isSorting) {
            visibleLinesCount = 1
            while (isSorting) {
                delay(650)
                if (visibleLinesCount < terminalLines.size) {
                    visibleLinesCount++
                } else {
                    visibleLinesCount = 1
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // AI Classifier Control Console inside Frosted Glass
        GlassContainer(
            borderColor = GlassBorderColor.copy(alpha = 0.7f),
            backgroundColor = Color.White.copy(alpha = 0.35f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "ORGANIZATION HUB",
                        color = GlassPrimaryText,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "GEMINI COGNITIVE SORTING ENGINES",
                        color = GlassMutedText,
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    color = if (unsortedCount > 0) GlassPink.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.5f),
                    border = BorderStroke(1.2.dp, if (unsortedCount > 0) GlassPink else GlassBorderColor.copy(alpha = 0.8f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (unsortedCount > 0) "$unsortedCount PENDING" else "SYSTEM STABLE",
                        color = if (unsortedCount > 0) GlassPink else GlassGreen,
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (isSorting) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.6f))
                        .border(1.2.dp, GlassGreen.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PulsingStatusText(text = "● EXECUTING AI ROUTINE", color = GlassGreen, fontSize = 12.sp)
                    
                    for (i in 0 until visibleLinesCount) {
                        Text(
                            text = terminalLines[i],
                            color = GlassPrimaryText.copy(alpha = 0.85f),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    LinearProgressIndicator(
                        color = GlassGreen,
                        trackColor = GlassGreen.copy(alpha = 0.12f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .padding(top = 8.dp)
                    )
                }
            } else {
                Button(
                    onClick = onTriggerSort,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GlassPrimaryText,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("sort_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Psychology,
                        contentDescription = "Ai sorting",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "SORT MY DAY",
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        letterSpacing = 0.5.sp
                    )
                }
            }
        }

        // Modern Glass Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Filter categorized boards...", color = GlassMutedText.copy(alpha = 0.6f), fontFamily = FontFamily.SansSerif, fontSize = 16.sp) },
            leadingIcon = { Icon(Icons.Default.FilterList, contentDescription = "Search", tint = GlassMutedText.copy(alpha = 0.7f)) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear", tint = GlassPrimaryText)
                    }
                }
            },
            shape = RoundedCornerShape(16.dp),
            textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.SansSerif, fontSize = 16.sp, color = GlassPrimaryText),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White.copy(alpha = 0.5f),
                unfocusedContainerColor = Color.White.copy(alpha = 0.5f),
                focusedBorderColor = GlassBorderColor.copy(alpha = 0.8f),
                unfocusedBorderColor = GlassBorderColor.copy(alpha = 0.5f),
                cursorColor = GlassPrimaryText
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("search_bar")
        )

        // Selectable Category Filter Chips
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 2.dp)
        ) {
            items(categories) { category ->
                val isSelected = selectedCategoryFilter == category
                val tagColor = when (category) {
                    "todos" -> GlassGreen
                    "shopping_list" -> GlassPink
                    "project_ideas" -> GlassYellow
                    "bookmarks" -> GlassCyan
                    else -> GlassPrimaryText
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { selectedCategoryFilter = category }
                        .background(if (isSelected) tagColor.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.4f))
                        .border(
                            1.2.dp,
                            if (isSelected) tagColor else GlassBorderColor.copy(alpha = 0.7f),
                            RoundedCornerShape(20.dp)
                        )
                        .testTag("filter_chip_$category")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = categoryDisplayNames[category] ?: category,
                            color = if (isSelected) tagColor else GlassMutedText,
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        val count = if (category == "All") sortedItems.size else sortedItems.filter { it.category == category }.size
                        if (count > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) tagColor.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.05f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = count.toString(),
                                    color = if (isSelected) tagColor else GlassMutedText,
                                    fontFamily = FontFamily.SansSerif,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Listing Boards list Cards
        if (filteredItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Inbox,
                        contentDescription = "Empty board",
                        tint = GlassMutedText.copy(alpha = 0.4f),
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        text = "EMPTY CORES",
                        color = GlassPrimaryText,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Type text ideas in the raw capture buffer input, click 'Sort My Day' and watch the magic classification.",
                        color = GlassMutedText,
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredItems, key = { it.id }) { item ->
                    DashboardItemRow(
                        item = item,
                        onCompletedToggle = { isChecked ->
                            viewModel.toggleItemCompletion(item, isChecked)
                        },
                        onEditClicked = {
                            selectedItemForEdit = item
                        },
                        onDeleteClicked = {
                            viewModel.deleteCategorizedItem(item.id)
                        }
                    )
                }
            }
        }

        // Quick Manual add FAB
        if (selectedCategoryFilter != "All") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.End
            ) {
                Button(
                    onClick = {
                        targetAddCategory = selectedCategoryFilter
                        showingAddDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = when (selectedCategoryFilter) {
                            "todos" -> GlassGreen
                            "shopping_list" -> GlassPink
                            "project_ideas" -> GlassYellow
                            "bookmarks" -> GlassCyan
                            else -> GlassYellow
                        },
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("add_item_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add manual item", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "ADD ITEM",
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }

    // --- Elegant Glass Dialog Popups ---

    if (showingAddDialog) {
        Dialog(onDismissRequest = { showingAddDialog = false }) {
            var inputContent by remember { mutableStateOf("") }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(TranslucentBlack)
                    .border(1.2.dp, GlassBorderColor.copy(alpha = 0.85f), RoundedCornerShape(24.dp))
                    .padding(20.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "MANUAL INSERTION",
                        color = GlassPrimaryText,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp,
                        letterSpacing = 1.sp
                    )

                    OutlinedTextField(
                        value = inputContent,
                        onValueChange = { inputContent = it },
                        placeholder = { Text("What element is on your mind?", color = GlassMutedText.copy(alpha = 0.55f), fontFamily = FontFamily.SansSerif, fontSize = 16.sp) },
                        textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.SansSerif, fontSize = 16.sp, color = GlassPrimaryText),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = GlassPrimaryText,
                            unfocusedTextColor = GlassPrimaryText,
                            focusedBorderColor = GlassPrimaryText,
                            unfocusedBorderColor = GlassBorderColor.copy(alpha = 0.8f),
                            cursorColor = GlassPrimaryText
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { showingAddDialog = false }) {
                            Text("ABORT", color = GlassPink, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                  if (inputContent.isNotBlank()) {
                                      viewModel.insertManualItem(inputContent, targetAddCategory)
                                      showingAddDialog = false
                                  }
                            },
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = GlassPrimaryText, contentColor = Color.White)
                        ) {
                            Text("COMMIT", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    selectedItemForEdit?.let { item ->
        Dialog(onDismissRequest = { selectedItemForEdit = null }) {
            var inputContent by remember { mutableStateOf(item.content) }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(TranslucentBlack)
                    .border(1.2.dp, GlassBorderColor.copy(alpha = 0.85f), RoundedCornerShape(24.dp))
                    .padding(20.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "MODIFY ITEM RECORDS",
                        color = GlassPrimaryText,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp,
                        letterSpacing = 1.sp
                    )

                    OutlinedTextField(
                        value = inputContent,
                        onValueChange = { inputContent = it },
                        textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.SansSerif, fontSize = 16.sp, color = GlassPrimaryText),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = GlassPrimaryText,
                            unfocusedTextColor = GlassPrimaryText,
                            focusedBorderColor = GlassPrimaryText,
                            unfocusedBorderColor = GlassBorderColor.copy(alpha = 0.8f),
                            cursorColor = GlassPrimaryText
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { selectedItemForEdit = null }) {
                            Text("CANCEL", color = GlassPink, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                  if (inputContent.isNotBlank()) {
                                      viewModel.editItemContent(item, inputContent)
                                      selectedItemForEdit = null
                                  }
                            },
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = GlassPrimaryText, contentColor = Color.White)
                        ) {
                            Text("UPDATE", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DashboardItemRow(
    item: CategorizedItem,
    onCompletedToggle: (Boolean) -> Unit,
    onEditClicked: () -> Unit,
    onDeleteClicked: () -> Unit
) {
    val context = LocalContext.current
    val accentColor = when (item.category) {
        "todos" -> GlassGreen
        "shopping_list" -> GlassPink
        "project_ideas" -> GlassYellow
        "bookmarks" -> GlassCyan
        else -> GlassYellow
    }

    val isLink = item.category == "bookmarks" ||
             item.content.startsWith("http://", ignoreCase = true) ||
             item.content.startsWith("https://", ignoreCase = true)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.45f))
            .border(1.2.dp, GlassBorderColor.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
            .testTag("sorted_item_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (item.category == "todos" || item.category == "shopping_list") {
                Checkbox(
                    checked = item.isCompleted,
                    onCheckedChange = onCompletedToggle,
                    colors = CheckboxDefaults.colors(
                        checkedColor = accentColor,
                        uncheckedColor = GlassMutedText.copy(alpha = 0.5f),
                        checkmarkColor = Color.White
                    ),
                    modifier = Modifier.testTag("checkbox_${item.id}").size(24.dp)
                )
            } else {
                IconButton(
                    onClick = {
                        if (isLink) {
                            try {
                                val urlStr = if (!item.content.startsWith("http://", ignoreCase = true) &&
                                    !item.content.startsWith("https://", ignoreCase = true)) {
                                    "https://" + item.content
                                } else {
                                    item.content
                                }
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(urlStr))
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                Toast.makeText(context, "Link blocked or browser unavailable", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = if (isLink) Icons.AutoMirrored.Filled.Launch else when (item.category) {
                            "project_ideas" -> Icons.Default.Lightbulb
                            else -> Icons.Default.Adjust
                        },
                        contentDescription = "Category",
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable {
                        if (isLink) {
                            try {
                                val urlStr = if (!item.content.startsWith("http://", ignoreCase = true) &&
                                    !item.content.startsWith("https://", ignoreCase = true)) {
                                    "https://" + item.content
                                } else {
                                    item.content
                                }
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(urlStr))
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                onEditClicked()
                            }
                        } else {
                            onEditClicked()
                        }
                    }
            ) {
                Text(
                    text = item.content,
                    color = if (item.isCompleted) GlassMutedText.copy(alpha = 0.5f) else GlassPrimaryText,
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                )

                // Render Relative Temporal Reminders Badge beautifully if resolved!
                if (item.reminderTime != null) {
                    val formattedTime = SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault()).format(Date(item.reminderTime))
                    val isPast = item.reminderTime <= System.currentTimeMillis()

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        if (item.isCompleted) {
                            Text(
                                text = "⏰ REMINDER DISMISSED",
                                color = GlassMutedText.copy(alpha = 0.5f),
                                fontFamily = FontFamily.SansSerif,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        } else if (isPast) {
                            Text(
                                text = "⏰ TRIGGERED: $formattedTime",
                                color = GlassMutedText,
                                fontFamily = FontFamily.SansSerif,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            PulsingStatusText(
                                text = "📡 REMINDER PENDING: $formattedTime",
                                color = GlassYellow,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                if (isLink) {
                    Text(
                        text = "TAP TO OPEN LINK ↗",
                        color = accentColor,
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onEditClicked, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit element",
                        tint = GlassPrimaryText.copy(alpha = 0.65f),
                        modifier = Modifier.size(16.dp)
                    )
                }

                IconButton(onClick = onDeleteClicked, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete element",
                        tint = GlassPink,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
