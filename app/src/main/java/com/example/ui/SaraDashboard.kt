package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.UserEntity
import kotlinx.coroutines.delay

@Composable
fun SaraDashboard(viewModel: SaraViewModel) {
    val context = LocalContext.current
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()

    var showAuthDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var hasRecordPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val requestPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasRecordPermission = isGranted
        if (isGranted) {
            viewModel.startListening()
        }
    }

    // Phase state for waveform animation
    var phaseState by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(viewModel.voiceStatus) {
        while (true) {
            if (viewModel.voiceStatus != VoiceStatus.Disconnected) {
                phaseState += 0.15f
            }
            delay(16) // ~60fps
        }
    }

    // Global transitions for breathing animations
    val infiniteTransition = rememberInfiniteTransition(label = "breathing")
    val breathScale by infiniteTransition.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathScale"
    )

    // Sophisticated Dark Canvas Background
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF050507))
    ) {
        // Ambient background glowing circular halos (Tailwind translation: blur-[80px]/blur-[60px])
        Box(
            modifier = Modifier
                .size(256.dp)
                .offset(x = (-40).dp, y = (-40).dp)
                .blur(80.dp)
                .background(Color(0x1AEC4899), CircleShape) // Pink glow
        )
        Box(
            modifier = Modifier
                .size(192.dp)
                .align(Alignment.TopEnd)
                .offset(x = 30.dp, y = 30.dp)
                .blur(60.dp)
                .background(Color(0x1A3B82F6), CircleShape) // Blue glow
        )

        // Main Scaffold
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .statusBarsPadding()
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // --- HEADER ROW ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Brand Logo & Title
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0x0DFFFFFF))
                            .border(1.dp, Color(0x1AFFFFFF), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_app_icon),
                            contentDescription = "Logo",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "SARA AI",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Intelligent Companion",
                            fontSize = 11.sp,
                            color = Color(0xFFA78BFA),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Right profile & Language Buttons
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Language Selection Button
                    TextButton(
                        onClick = { showLanguageDialog = true },
                        modifier = Modifier
                            .testTag("language_button")
                            .height(38.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0x0DFFFFFF))
                            .border(1.dp, Color(0x1AFFFFFF), RoundedCornerShape(20.dp)),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Text(
                            text = viewModel.selectedLanguage.name.substringAfterLast(" "),
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = viewModel.selectedLanguage.englishName,
                            fontSize = 12.sp,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // Profile / Sync Trigger Button
                    IconButton(
                        onClick = { showAuthDialog = true },
                        modifier = Modifier
                            .testTag("profile_button")
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0x0DFFFFFF))
                            .border(1.dp, Color(0x1AFFFFFF), CircleShape)
                    ) {
                        Icon(
                            imageVector = if (activeUser != null) Icons.Default.Sync else Icons.Default.Person,
                            contentDescription = "Sync Profile",
                            tint = if (activeUser != null) Color(0xFFF472B6) else Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // --- CENTRAL AVATAR VIEWPORT ---
            Box(
                modifier = Modifier
                    .height(280.dp)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                // Interactive Status Glowing Colors
                val glowColor = when (viewModel.voiceStatus) {
                    VoiceStatus.Listening -> Color(0xFFEC4899)
                    VoiceStatus.Thinking -> Color(0xFF3B82F6)
                    VoiceStatus.Speaking -> Color(0xFFEC4899)
                    VoiceStatus.Connecting -> Color(0xFF64748B)
                    VoiceStatus.Disconnected -> Color(0x1AEC4899)
                }

                val glowScale by animateFloatAsState(
                    targetValue = when (viewModel.voiceStatus) {
                        VoiceStatus.Listening -> 1.15f
                        VoiceStatus.Speaking -> 1.12f
                        else -> 1.05f
                    },
                    animationSpec = spring(dampingRatio = 0.6f, stiffness = 120f),
                    label = "glowScale"
                )

                // Background Pulsing Ring Behind Avatar
                Box(
                    modifier = Modifier
                        .size(240.dp)
                        .blur(30.dp)
                        .background(glowColor.copy(alpha = 0.15f), CircleShape)
                        .align(Alignment.Center)
                )

                // The Avatar Core Card (Glassmorphic Outer Ring)
                Box(
                    modifier = Modifier
                        .size(224.dp)
                        .graphicsLayer(
                            scaleX = breathScale * glowScale,
                            scaleY = breathScale * glowScale
                        )
                        .clip(CircleShape)
                        .background(Color(0x0DFFFFFF))
                        .border(2.dp, Color.White.copy(alpha = 0.1f), CircleShape)
                        .align(Alignment.Center),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_sara_avatar),
                        contentDescription = "Sara's Avatar",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )

                    // --- DYNAMIC EMOTION CHEEKS/BLUSH OVERLAY ---
                    val blushOpacity = when (viewModel.currentEmotion) {
                        SaraEmotion.APOLOGETIC -> 0.45f
                        SaraEmotion.PLAYFUL -> 0.35f
                        SaraEmotion.EXCITED -> 0.25f
                        else -> 0f
                    }
                    if (blushOpacity > 0f) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            // Left Cheek blush
                            drawCircle(
                                color = Color(0xFFFF69B4).copy(alpha = blushOpacity),
                                radius = 22f,
                                center = Offset(size.width * 0.34f, size.height * 0.52f)
                            )
                            // Right Cheek blush
                            drawCircle(
                                color = Color(0xFFFF69B4).copy(alpha = blushOpacity),
                                radius = 22f,
                                center = Offset(size.width * 0.62f, size.height * 0.52f)
                            )
                        }
                    }

                    // --- DYNAMIC EMOTION EYES & MOUTH CANVAS ---
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val leftEyeX = size.width * 0.38f
                        val leftEyeY = size.height * 0.40f
                        val rightEyeX = size.width * 0.53f
                        val rightEyeY = size.height * 0.40f

                        val mouthX = size.width * 0.475f
                        val mouthY = size.height * 0.54f

                        val eyeColor = Color(0xFF1E1B4B) // Premium dark obsidian indigo for her eyes

                        // 1. EYE DRAWING
                        if (viewModel.isBlinking) {
                            // Blinking: draw flat sleeping rounded lines
                            drawRoundRect(
                                color = eyeColor,
                                topLeft = Offset(leftEyeX, leftEyeY + 4f),
                                size = androidx.compose.ui.geometry.Size(32f, 8f),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f)
                            )
                            drawRoundRect(
                                color = eyeColor,
                                topLeft = Offset(rightEyeX, rightEyeY + 4f),
                                size = androidx.compose.ui.geometry.Size(32f, 8f),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f)
                            )
                        } else {
                            when (viewModel.currentEmotion) {
                                SaraEmotion.HAPPY, SaraEmotion.EXCITED -> {
                                    // 😊 Happy / Excited: Arch curves (^ ^)
                                    val strokeWidth = 8f
                                    val leftPath = Path().apply {
                                        moveTo(leftEyeX - 4f, leftEyeY + 12f)
                                        quadraticTo(leftEyeX + 12f, leftEyeY - 2f, leftEyeX + 28f, leftEyeY + 12f)
                                    }
                                    drawPath(
                                        path = leftPath,
                                        color = eyeColor,
                                        style = Stroke(
                                            width = strokeWidth,
                                            cap = StrokeCap.Round
                                        )
                                    )
                                    val rightPath = Path().apply {
                                        moveTo(rightEyeX, rightEyeY + 12f)
                                        quadraticTo(rightEyeX + 16f, rightEyeY - 2f, rightEyeX + 32f, rightEyeY + 12f)
                                    }
                                    drawPath(
                                        path = rightPath,
                                        color = eyeColor,
                                        style = Stroke(
                                            width = strokeWidth,
                                            cap = StrokeCap.Round
                                        )
                                    )
                                }
                                SaraEmotion.CARING, SaraEmotion.EMPATHETIC -> {
                                    // Teardrop / soft curved eyes (curving downward gently)
                                    val strokeWidth = 7f
                                    val leftPath = Path().apply {
                                        moveTo(leftEyeX, leftEyeY)
                                        quadraticTo(leftEyeX + 14f, leftEyeY + 10f, leftEyeX + 28f, leftEyeY + 2f)
                                    }
                                    drawPath(
                                        path = leftPath,
                                        color = eyeColor,
                                        style = Stroke(
                                            width = strokeWidth,
                                            cap = StrokeCap.Round
                                        )
                                    )
                                    val rightPath = Path().apply {
                                        moveTo(rightEyeX, rightEyeY + 2f)
                                        quadraticTo(rightEyeX + 14f, rightEyeY + 10f, rightEyeX + 28f, rightEyeY)
                                    }
                                    drawPath(
                                        path = rightPath,
                                        color = eyeColor,
                                        style = Stroke(
                                            width = strokeWidth,
                                            cap = StrokeCap.Round
                                        )
                                    )
                                }
                                SaraEmotion.SURPRISED -> {
                                    // Wide circular surprised anime eyes!
                                    drawCircle(
                                        color = eyeColor,
                                        radius = 16f,
                                        center = Offset(leftEyeX + 14f, leftEyeY + 6f)
                                    )
                                    drawCircle(
                                        color = Color.White,
                                        radius = 11f,
                                        center = Offset(leftEyeX + 14f, leftEyeY + 6f)
                                    )
                                    drawCircle(
                                        color = eyeColor,
                                        radius = 6f,
                                        center = Offset(leftEyeX + 14f, leftEyeY + 6f)
                                    )

                                    drawCircle(
                                        color = eyeColor,
                                        radius = 16f,
                                        center = Offset(rightEyeX + 14f, rightEyeY + 6f)
                                    )
                                    drawCircle(
                                        color = Color.White,
                                        radius = 11f,
                                        center = Offset(rightEyeX + 14f, rightEyeY + 6f)
                                    )
                                    drawCircle(
                                        color = eyeColor,
                                        radius = 6f,
                                        center = Offset(rightEyeX + 14f, rightEyeY + 6f)
                                    )
                                }
                                SaraEmotion.THINKING, SaraEmotion.CURIOUS -> {
                                    // Eyes looking slightly upward or sideways
                                    drawCircle(
                                        color = eyeColor,
                                        radius = 13f,
                                        center = Offset(leftEyeX + 14f, leftEyeY + 4f)
                                    )
                                    drawCircle(
                                        color = Color.White,
                                        radius = 5f,
                                        center = Offset(leftEyeX + 17f, leftEyeY - 1f)
                                    )

                                    drawCircle(
                                        color = eyeColor,
                                        radius = 13f,
                                        center = Offset(rightEyeX + 14f, rightEyeY + 4f)
                                    )
                                    drawCircle(
                                        color = Color.White,
                                        radius = 5f,
                                        center = Offset(rightEyeX + 17f, rightEyeY - 1f)
                                    )
                                }
                                SaraEmotion.PROUD, SaraEmotion.CONFIDENT -> {
                                    // 😎 Cool Sunglasses drawn over both eyes!
                                    val sunglassesColor = Color(0xE60D0B1F)
                                    val leftGlassPath = Path().apply {
                                        moveTo(leftEyeX - 10f, leftEyeY - 4f)
                                        lineTo(leftEyeX + 32f, leftEyeY - 4f)
                                        lineTo(leftEyeX + 26f, leftEyeY + 16f)
                                        quadraticTo(leftEyeX + 11f, leftEyeY + 24f, leftEyeX - 4f, leftEyeY + 16f)
                                        close()
                                    }
                                    drawPath(path = leftGlassPath, color = sunglassesColor)
                                    
                                    val rightGlassPath = Path().apply {
                                        moveTo(rightEyeX - 4f, rightEyeY - 4f)
                                        lineTo(rightEyeX + 38f, rightEyeY - 4f)
                                        lineTo(rightEyeX + 32f, rightEyeY + 16f)
                                        quadraticTo(rightEyeX + 17f, rightEyeY + 24f, rightEyeX + 2f, rightEyeY + 16f)
                                        close()
                                    }
                                    drawPath(path = rightGlassPath, color = sunglassesColor)

                                    // Bridge line
                                    drawLine(
                                        color = Color(0xFFF472B6),
                                        start = Offset(leftEyeX + 24f, leftEyeY + 2f),
                                        end = Offset(rightEyeX + 2f, rightEyeY + 2f),
                                        strokeWidth = 4f
                                    )
                                }
                                SaraEmotion.PLAYFUL -> {
                                    // 😜 Playful: Wink! Left eye arch-happy, right eye blinking rounded line
                                    val strokeWidth = 8f
                                    val leftPath = Path().apply {
                                        moveTo(leftEyeX - 4f, leftEyeY + 12f)
                                        quadraticTo(leftEyeX + 12f, leftEyeY - 2f, leftEyeX + 28f, leftEyeY + 12f)
                                    }
                                    drawPath(
                                        path = leftPath,
                                        color = eyeColor,
                                        style = Stroke(
                                            width = strokeWidth,
                                            cap = StrokeCap.Round
                                        )
                                    )
                                    // Right winking line
                                    drawRoundRect(
                                        color = eyeColor,
                                        topLeft = Offset(rightEyeX, rightEyeY + 6f),
                                        size = androidx.compose.ui.geometry.Size(32f, 7f),
                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.5f, 3.5f)
                                    )
                                }
                                else -> {
                                    // CALM / APOLOGETIC: Gentle normal eyes
                                    drawRoundRect(
                                        color = eyeColor,
                                        topLeft = Offset(leftEyeX + 4f, leftEyeY + 2f),
                                        size = androidx.compose.ui.geometry.Size(20f, 11f),
                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
                                    )
                                    drawRoundRect(
                                        color = eyeColor,
                                        topLeft = Offset(rightEyeX + 4f, rightEyeY + 2f),
                                        size = androidx.compose.ui.geometry.Size(20f, 11f),
                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
                                    )
                                }
                            }
                        }

                        // 2. MOUTH DRAWING (Only if mouth is not moving, otherwise mouth lip sync handles it)
                        if (!viewModel.isMouthMoving) {
                            when (viewModel.currentEmotion) {
                                SaraEmotion.HAPPY, SaraEmotion.EXCITED, SaraEmotion.PROUD, SaraEmotion.CONFIDENT -> {
                                    // Wide cute smile path
                                    val smilePath = Path().apply {
                                        moveTo(mouthX - 8f, mouthY)
                                        quadraticTo(mouthX + 9f, mouthY + 18f, mouthX + 26f, mouthY)
                                    }
                                    drawPath(
                                        path = smilePath,
                                        color = Color(0xFFEC4899),
                                        style = Stroke(
                                            width = 6f,
                                            cap = StrokeCap.Round
                                        )
                                    )
                                }
                                SaraEmotion.CARING, SaraEmotion.EMPATHETIC, SaraEmotion.CALM, SaraEmotion.APOLOGETIC -> {
                                    // Small gentle smile path
                                    val smilePath = Path().apply {
                                        moveTo(mouthX, mouthY + 2f)
                                        quadraticTo(mouthX + 9f, mouthY + 10f, mouthX + 18f, mouthY + 2f)
                                    }
                                    drawPath(
                                        path = smilePath,
                                        color = Color(0xFFEC4899),
                                        style = Stroke(
                                            width = 5f,
                                            cap = StrokeCap.Round
                                        )
                                    )
                                }
                                SaraEmotion.SURPRISED -> {
                                    // Small circular open 'O' mouth
                                    drawCircle(
                                        color = Color(0xFFEC4899),
                                        radius = 11f,
                                        center = Offset(mouthX + 9f, mouthY + 5f)
                                    )
                                }
                                SaraEmotion.THINKING, SaraEmotion.CURIOUS -> {
                                    // Neutral straight horizontal or slightly wavy line
                                    drawRoundRect(
                                        color = Color(0xFFEC4899),
                                        topLeft = Offset(mouthX, mouthY + 4f),
                                        size = androidx.compose.ui.geometry.Size(18f, 5f),
                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.5f, 2.5f)
                                    )
                                }
                                SaraEmotion.PLAYFUL -> {
                                    // Playful cute tongue sticking out / teasing curve
                                    val smilePath = Path().apply {
                                        moveTo(mouthX - 4f, mouthY)
                                        quadraticTo(mouthX + 9f, mouthY + 14f, mouthX + 22f, mouthY)
                                    }
                                    drawPath(
                                        path = smilePath,
                                        color = Color(0xFFEC4899),
                                        style = Stroke(
                                            width = 6f,
                                            cap = StrokeCap.Round
                                        )
                                    )
                                    // Tiny pink tongue!
                                    drawRoundRect(
                                        color = Color(0xFFF472B6),
                                        topLeft = Offset(mouthX + 4f, mouthY + 4f),
                                        size = androidx.compose.ui.geometry.Size(10f, 10f),
                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(5f, 5f)
                                    )
                                }
                            }
                        }
                    }

                    // Mouth Lip Sync Movement Overlay
                    if (viewModel.isMouthMoving) {
                        val mouthHeight by infiniteTransition.animateFloat(
                            initialValue = 10f,
                            targetValue = 28f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(120, easing = LinearEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "mouthHeight"
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val mouthX = size.width * 0.475f
                            val mouthY = size.height * 0.54f
                            drawOval(
                                color = Color(0xFFEC4899),
                                topLeft = Offset(mouthX, mouthY),
                                size = androidx.compose.ui.geometry.Size(18f, mouthHeight)
                            )
                        }
                    }
                }

                // Breathing Effect Indicator Pill + Emotion Badge Row
                Row(
                    modifier = Modifier
                        .offset(y = 110.dp)
                        .align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFEC4899))
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "LIVE",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x33EC4899))
                            .border(1.dp, Color(0x66EC4899), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "${viewModel.currentEmotion.emoji} ${viewModel.currentEmotion.title}",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Subtitle overlays for text transcript readability
                val lastSaraMessage = messages.lastOrNull { it.sender == "sara" }
                val lastUserMessage = messages.lastOrNull { it.sender == "user" }

                // Fully qualified AnimatedVisibility avoids implicit ColumnScope compiler errors inside BoxScope
                androidx.compose.animation.AnimatedVisibility(
                    visible = viewModel.voiceStatus == VoiceStatus.Speaking && lastSaraMessage != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = (-20).dp)
                        .padding(horizontal = 16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xE60D0A1A))
                            .border(1.dp, Color(0x33EC4899), RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        Text(
                            text = lastSaraMessage?.text ?: "",
                            color = Color(0xFFE2E8F0),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = viewModel.voiceStatus == VoiceStatus.Thinking && lastUserMessage != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = 20.dp)
                        .padding(horizontal = 24.dp)
                ) {
                    Text(
                        text = "\"${lastUserMessage?.text ?: ""}\"",
                        color = Color(0xFFF472B6),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .blur(if (viewModel.voiceStatus == VoiceStatus.Thinking) 0.dp else 2.dp)
                    )
                }
            }

            // --- STATUS TEXT SECTION ---
            val statusMainText = if (viewModel.isWakeWordDetectionEnabled && viewModel.isWaitingForWakeWord) {
                "Waiting for "
            } else {
                "Sara is "
            }
            val statusSubText = if (viewModel.isWakeWordDetectionEnabled && viewModel.isWaitingForWakeWord) {
                "\"Hey Sara\""
            } else {
                when (viewModel.voiceStatus) {
                    VoiceStatus.Listening -> "listening"
                    VoiceStatus.Speaking -> "speaking"
                    VoiceStatus.Thinking -> "thinking"
                    VoiceStatus.Connecting -> "connecting"
                    VoiceStatus.Disconnected -> "offline"
                }
            }
            val statusColor = if (viewModel.isWakeWordDetectionEnabled && viewModel.isWaitingForWakeWord) {
                Color(0xFF00E5FF)
            } else {
                when (viewModel.voiceStatus) {
                    VoiceStatus.Listening -> Color(0xFFEC4899)
                    VoiceStatus.Speaking -> Color(0xFFEC4899)
                    VoiceStatus.Thinking -> Color(0xFF3B82F6)
                    VoiceStatus.Connecting -> Color(0xFF94A3B8)
                    VoiceStatus.Disconnected -> Color(0xFF64748B)
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = 12.dp)
            ) {
                Text(
                    text = buildAnnotatedString {
                        append(statusMainText)
                        withStyle(style = SpanStyle(color = statusColor, fontWeight = FontWeight.Bold)) {
                            append(statusSubText)
                        }
                    },
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Light,
                    color = Color.White.copy(alpha = 0.9f),
                    letterSpacing = (-0.5).sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (viewModel.isWakeWordDetectionEnabled && viewModel.isWaitingForWakeWord) {
                        "Say \"Hey Sara\" to begin speaking"
                    } else {
                        "\"Tell me a joke, Sara\""
                    },
                    color = Color(0xFF94A3B8),
                    fontSize = 14.sp
                )
            }

            // --- SARA PHONE COMPANION DOCK (Material 3 glass-morphic panel) ---
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0x0FFFFFFF))
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(24.dp))
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Header Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.PhoneAndroid,
                                contentDescription = "Phone Assistant",
                                tint = Color(0xFFA78BFA),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "PHONE ASSISTANT HUB",
                                color = Color(0xFFCBD5E1),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                        
                        // Wake Word Detection Toggle Pill
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (viewModel.isWakeWordDetectionEnabled) Color(0x3300E5FF) else Color(0x1AFFFFFF))
                                .clickable {
                                    viewModel.isWakeWordDetectionEnabled = !viewModel.isWakeWordDetectionEnabled
                                    if (viewModel.isWakeWordDetectionEnabled) {
                                        viewModel.isWaitingForWakeWord = true
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (viewModel.isWakeWordDetectionEnabled) Color(0xFF00E5FF) else Color(0x66FFFFFF))
                                )
                                Text(
                                    text = if (viewModel.isWakeWordDetectionEnabled) "Wake Word: On" else "Wake Word: Off",
                                    color = if (viewModel.isWakeWordDetectionEnabled) Color(0xFF00E5FF) else Color(0xFFA78BFA),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Standby / Wake status banner
                    if (viewModel.isWakeWordDetectionEnabled && viewModel.isWaitingForWakeWord) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0x1A00E5FF))
                                .border(1.dp, Color(0x3300E5FF), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Hearing,
                                        contentDescription = "Listening for Wake Word",
                                        tint = Color(0xFF00E5FF),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Passive Listening Active",
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Say \"Hey Sara\", \"Okay Sara\", or \"Sara\"",
                                            color = Color(0xFF94A3B8),
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .graphicsLayer {
                                            val scale = 1f + (phaseState % 1f) * 1.5f
                                            scaleX = scale
                                            scaleY = scale
                                            alpha = 1f - (phaseState % 1f)
                                        }
                                        .clip(CircleShape)
                                        .background(Color(0xFF00E5FF))
                                )
                            }
                        }
                    }

                    // ACTIVE MESSAGE COMPOSING BANNER
                    viewModel.activeMessageComposing?.let { msg ->
                        val platform = msg.first
                        val recipient = msg.second
                        val body = msg.third
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0x26EC4899))
                                .border(1.dp, Color(0x66EC4899), RoundedCornerShape(16.dp))
                                .padding(14.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Send,
                                            contentDescription = "Messaging",
                                            tint = Color(0xFFF472B6),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "DRAFT TO $recipient ($platform)",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    
                                    // Cross to dismiss
                                    IconButton(
                                        onClick = { viewModel.cancelDraftedMessage() },
                                        modifier = Modifier.size(20.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Cancel", tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(14.dp))
                                    }
                                }
                                Text(
                                    text = body,
                                    color = Color(0xFFE2E8F0),
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { viewModel.sendDraftedMessage(context) },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEC4899)),
                                        modifier = Modifier.weight(1f).height(32.dp),
                                        contentPadding = PaddingValues(0.dp)
                                    ) {
                                        Text("Send Message", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.cancelDraftedMessage() },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                                        modifier = Modifier.weight(1f).height(32.dp),
                                        contentPadding = PaddingValues(0.dp)
                                    ) {
                                        Text("Discard", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }

                    // ACTIVE MUSIC PLAYER COMPONENT
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0x0DFFFFFF))
                            .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0x1AE11D48)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MusicNote,
                                    contentDescription = "Music Playing",
                                    tint = Color(0xFFE11D48),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = viewModel.currentMusicTrack,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = viewModel.currentMusicArtist,
                                    color = Color(0xFF94A3B8),
                                    fontSize = 11.sp
                                )
                            }
                        }

                        // Media Playback controls
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = { viewModel.previousMusicTrack() },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = {
                                    if (viewModel.isMusicPlaying) {
                                        viewModel.pauseMusic()
                                    } else {
                                        viewModel.playMusic(context)
                                    }
                                },
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE11D48))
                            ) {
                                Icon(
                                    imageVector = if (viewModel.isMusicPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "Play/Pause",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = { viewModel.nextMusicTrack() },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    // QUICK STATE CONTROLS GRID (Flashlight, Bluetooth, Wifi)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Flashlight Toggle widget
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (viewModel.isFlashlightOn) Color(0x33FFD700) else Color(0x0DFFFFFF))
                                .border(1.dp, if (viewModel.isFlashlightOn) Color(0xFFFFD700).copy(alpha = 0.5f) else Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                                .clickable { viewModel.toggleFlashlight(context, !viewModel.isFlashlightOn) }
                                .padding(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    imageVector = Icons.Default.FlashlightOn,
                                    contentDescription = "Flashlight",
                                    tint = if (viewModel.isFlashlightOn) Color(0xFFFFD700) else Color(0xFF64748B),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (viewModel.isFlashlightOn) "Torch ON" else "Torch OFF",
                                    color = if (viewModel.isFlashlightOn) Color(0xFFFFD700) else Color(0xFFCBD5E1),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Silent / Call status indicator
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (viewModel.activeCallContact != null) Color(0x3322C55E) else Color(0x0DFFFFFF))
                                .border(1.dp, if (viewModel.activeCallContact != null) Color(0xFF22C55E).copy(alpha = 0.5f) else Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                                .clickable { if (viewModel.activeCallContact != null) viewModel.endCall() }
                                .padding(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    imageVector = Icons.Default.Call,
                                    contentDescription = "Call Status",
                                    tint = if (viewModel.activeCallContact != null) Color(0xFF22C55E) else Color(0xFF64748B),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (viewModel.activeCallContact != null) "On Call" else "No Calls",
                                    color = if (viewModel.activeCallContact != null) Color(0xFF22C55E) else Color(0xFFCBD5E1),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // --- REAL-TIME TOOL EXECUTION STATUS BAR ---
            AnimatedVisibility(
                visible = viewModel.activeToolCall != null,
                enter = slideInVertically() + fadeIn(),
                exit = slideOutVertically() + fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xE6050507))
                        .border(1.dp, Color(0x9900E5FF), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Running Tool",
                            tint = Color(0xFF00E5FF),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "EXECUTING: ${viewModel.activeToolCall}",
                            color = Color(0xFF00E5FF),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // --- LIVE WAVEFORM CANVAS ---
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier.fillMaxSize()
                ) {
                    val width = size.width
                    val height = size.height
                    val midY = height / 2f
                    val waveCount = 3

                    for (w in 0 until waveCount) {
                        val path = Path()
                        val phase = phaseState + w * (Math.PI / 3f).toFloat()
                        val amplitude = (height * 0.4f) * viewModel.micWaveformLevel * (1f - w * 0.25f)

                        path.moveTo(0f, midY)
                        for (x in 0..width.toInt() step 6) {
                            val radian = (x.toFloat() / width) * 2f * Math.PI * 1.6f + phase
                            val y = midY + Math.sin(radian).toFloat() * amplitude
                            path.lineTo(x.toFloat(), y)
                        }
                        drawPath(
                            path = path,
                            color = when (w) {
                                0 -> Color(0xFFEC4899).copy(alpha = 0.85f)
                                1 -> Color(0xFF3B82F6).copy(alpha = 0.60f)
                                else -> Color(0xFFE2E8F0).copy(alpha = 0.35f)
                            },
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // --- EMOTION INTELLIGENCE SANDBOX ---
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Face,
                        contentDescription = "Emotions",
                        tint = Color(0xFFFF69B4),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "EMOTIONAL INTELLIGENCE SYSTEM (SANDBOX)",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) {
                    items(SaraEmotion.values()) { emotion ->
                        val isSelected = viewModel.currentEmotion == emotion
                        val bgAlpha = if (isSelected) 0.25f else 0.08f
                        val borderAlpha = if (isSelected) 0.7f else 0.15f
                        val textColor = if (isSelected) Color.White else Color(0xFFCBD5E1)
                        val borderColor = if (isSelected) Color(0xFFEC4899) else Color.White.copy(alpha = 0.2f)

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFFEC4899).copy(alpha = bgAlpha))
                                .border(1.dp, borderColor.copy(alpha = borderAlpha), RoundedCornerShape(16.dp))
                                .clickable {
                                    viewModel.triggerEmotionManual(emotion)
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("emotion_btn_${emotion.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(text = emotion.emoji, fontSize = 16.sp)
                                Text(
                                    text = emotion.title,
                                    color = textColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // --- USER CONTROL HUB (Glassmorphism rounded-[40px]) ---
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(40.dp))
                    .background(Color(0x0DFFFFFF))
                    .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(40.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left Tool Shortcuts
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Search Shortcut
                        IconButton(
                            onClick = { viewModel.processUserInput("Search Google for latest Tech AI trends") },
                            modifier = Modifier
                                .testTag("search_shortcut_button")
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(0x0DFFFFFF))
                                .border(1.dp, Color.White.copy(alpha = 0.1f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search Shortcut",
                                tint = Color(0xFFCBD5E1),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        // Weather Shortcut
                        IconButton(
                            onClick = { viewModel.processUserInput("What is the weather like right now?") },
                            modifier = Modifier
                                .testTag("weather_shortcut_button")
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(0x0DFFFFFF))
                                .border(1.dp, Color.White.copy(alpha = 0.1f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Cloud,
                                contentDescription = "Weather Shortcut",
                                tint = Color(0xFFCBD5E1),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Center Primary Microphone Button
                    Box(
                        modifier = Modifier.size(76.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        // Ambient Pink Glow Behind Mic
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .blur(16.dp)
                                .background(Color(0x40EC4899), CircleShape)
                        )
                        FloatingActionButton(
                            onClick = {
                                if (!hasRecordPermission) {
                                    requestPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                } else {
                                    viewModel.toggleListening()
                                }
                            },
                            shape = CircleShape,
                            containerColor = Color.White,
                            contentColor = Color(0xFF0F172A),
                            modifier = Modifier
                                .testTag("mic_button")
                                .size(64.dp)
                        ) {
                            Icon(
                                imageVector = when (viewModel.voiceStatus) {
                                    VoiceStatus.Listening -> Icons.Default.Mic
                                    VoiceStatus.Disconnected -> Icons.Default.MicOff
                                    else -> Icons.Default.Mic
                                },
                                contentDescription = "Microphone Toggle",
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    // Right App Tools
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // App Sync Hub Shortcut
                        IconButton(
                            onClick = { showAuthDialog = true },
                            modifier = Modifier
                                .testTag("apps_shortcut_button")
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(0x0DFFFFFF))
                                .border(1.dp, Color.White.copy(alpha = 0.1f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Apps,
                                contentDescription = "App Sync Tools",
                                tint = Color(0xFFCBD5E1),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        // Clear Session History Shortcut
                        IconButton(
                            onClick = { viewModel.clearSessionHistory() },
                            modifier = Modifier
                                .testTag("clear_button")
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(0x0DFFFFFF))
                                .border(1.dp, Color.White.copy(alpha = 0.1f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = "Clear Session History",
                                tint = Color(0xFFCBD5E1),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Home Indicator Area
            Box(
                modifier = Modifier
                    .width(128.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.2f))
            )
        }

        // Custom Auth Dialog for seamless multi-device mock synchronization
        if (showAuthDialog) {
            AuthSyncDialog(
                viewModel = viewModel,
                activeUser = activeUser,
                syncStatus = viewModel.syncStatus,
                onDismiss = { showAuthDialog = false }
            )
        }

        // Custom Language Selection Dialog with support for all countries/languages
        if (showLanguageDialog) {
            LanguageSelectionDialog(
                currentLanguage = viewModel.selectedLanguage,
                languages = supportedLanguages,
                onLanguageSelected = { viewModel.selectLanguage(it) },
                onDismiss = { showLanguageDialog = false }
            )
        }
    }
}

@Composable
fun AuthSyncDialog(
    viewModel: SaraViewModel,
    activeUser: UserEntity?,
    syncStatus: String,
    onDismiss: () -> Unit
) {
    var nameText by remember { mutableStateOf(TextFieldValue("")) }
    var emailText by remember { mutableStateOf(TextFieldValue("")) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .border(1.dp, Color(0x33EC4899), RoundedCornerShape(24.dp)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFA0E0B1F)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ACCOUNT SYNC",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (activeUser != null) {
                    // Profile Dashboard
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(Color(0x0DFFFFFF))
                            .border(2.dp, Color(0xFFEC4899), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "User Avatar",
                            tint = Color(0xFFEC4899),
                            modifier = Modifier.size(40.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = activeUser.name,
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = activeUser.email,
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(24.dp))

                    Text(
                        text = "All preferences, active memories, and conversational history are being securely synced across nodes.",
                        color = Color(0xFFE2E8F0),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = { viewModel.logout() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEC4899)),
                        modifier = Modifier
                            .testTag("logout_button")
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("DISCONNECT ACCOUNT", fontWeight = FontWeight.Bold)
                    }
                } else {
                    // Login / Setup Form
                    Text(
                        text = "Authenticate securely to persist Sara's memories and access your profile across multiple endpoints.",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    OutlinedTextField(
                        value = nameText,
                        onValueChange = { nameText = it },
                        label = { Text("Your Name", color = Color.White.copy(alpha = 0.5f)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFFEC4899),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier
                            .testTag("name_field")
                            .fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = emailText,
                        onValueChange = { emailText = it },
                        label = { Text("Email Address", color = Color.White.copy(alpha = 0.5f)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFFEC4899),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier
                            .testTag("email_field")
                            .fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = {
                            if (nameText.text.isNotBlank() && emailText.text.isNotBlank()) {
                                viewModel.login(emailText.text, nameText.text)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEC4899)),
                        modifier = Modifier
                            .testTag("login_button")
                            .fillMaxWidth()
                            .height(48.dp),
                        enabled = nameText.text.isNotBlank() && emailText.text.isNotBlank()
                    ) {
                        Text("AUTHENTICATE & SYNC", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }

                if (syncStatus.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = syncStatus,
                        color = Color(0xFF3B82F6),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun LanguageSelectionDialog(
    currentLanguage: LanguageItem,
    languages: List<LanguageItem>,
    onLanguageSelected: (LanguageItem) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.7f)
                .padding(16.dp)
                .border(1.dp, Color(0x33EC4899), RoundedCornerShape(24.dp)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFA0E0B1F)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SELECT LANGUAGE",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Choose the country and language Sara should use for speech recognition, response generation, and voice output.",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Scrollable language list
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(languages) { language ->
                        val isSelected = language.code == currentLanguage.code
                        Row(
                            modifier = Modifier
                                .testTag("lang_item_${language.code}")
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isSelected) Color(0x26EC4899) else Color(0x0DFFFFFF))
                                .border(
                                    1.dp,
                                    if (isSelected) Color(0xFFEC4899) else Color.White.copy(alpha = 0.05f),
                                    RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    onLanguageSelected(language)
                                    onDismiss()
                                }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = language.name.substringAfterLast(" "),
                                fontSize = 24.sp
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = language.name.substringBeforeLast(" "),
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                                Text(
                                    text = language.code,
                                    color = Color.White.copy(alpha = 0.4f),
                                    fontSize = 11.sp
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = Color(0xFFEC4899)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
