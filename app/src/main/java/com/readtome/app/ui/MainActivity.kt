package com.readtome.app.ui

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.LinearEasing

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.widget.Toast
import androidx.activity.ComponentActivity
import java.util.Locale
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PostAdd
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.readtome.app.R
import com.readtome.app.ReadToMeApp
import com.readtome.app.audio.PlaybackState
import com.readtome.app.data.VoiceEngineType
import com.readtome.app.data.ai.GeminiTextProcessor
import com.readtome.app.data.doc.DocumentReaderHelper
import com.readtome.app.data.web.WebArticleExtractor
import com.readtome.app.service.ReadToMeAccessibilityService
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

// Fonte Moderna Plus Jakarta Sans
val AppFont = FontFamily(Font(R.font.plus_jakarta_sans))

// =========================================================================
// DESIGN 02 APROVADO: TOKENS DE GRADIENTES, CORES E MATERIAIS METÁLICOS
// =========================================================================
private val BgDark = Color(0xFF07080B)
private val SurfaceCard = Color(0xFF10121A)
private val SurfaceCardElevated = Color(0xFF151722)
private val SurfaceInput = Color(0xFF0A0C12)
private val BorderSubtle = Color(0xFF222635)
private val BorderActive = Color(0xFFEA580C)
private val BorderMetallic = Color(0xFF262A38)
private val BorderMetallicLight = Color(0xFF383E54)

private val OrangePrimary = Color(0xFFF97316)
private val OrangeDeep = Color(0xFFEA580C)
private val SilverBright = Color(0xFFF8FAFC)
private val SilverMuted = Color(0xFF94A3B8)
private val SilverDark = Color(0xFF64748B)

// Gradiente da Tab Ativa (Laranja Luminoso do Mockup)
private val TabActiveGradient = Brush.verticalGradient(
    listOf(
        Color(0xFFFF9E58), // Highlight claro no topo
        Color(0xFFF97316), // Laranja vívido
        Color(0xFFD84E00)  // Base queimada
    )
)

// Gradiente Metálico Prateado 3D (Botão Escolher Arquivo)
private val MetallicButtonGradient = Brush.verticalGradient(
    listOf(
        Color(0xFFFFFFFF), // Brilho superior
        Color(0xFFE5E8F0), // Prata claro
        Color(0xFFC7CBD6), // Prata metálico
        Color(0xFF8B8F9D), // Sombra escovada
        Color(0xFF9EA3B2)  // Reflexo na base
    )
)

// Gradiente do Grande Botão Circular de Play (Com Efeito Radial 3D)
private val PlayButtonGradient = Brush.radialGradient(
    colors = listOf(
        Color(0xFFFFA94D), // Núcleo brilhante
        Color(0xFFFA7718), // Laranja intermediário
        Color(0xFFE24F00), // Laranja queimado
        Color(0xFF8C2E00)  // Borda profunda
    )
)

// Gradiente para Cards Translúcidos Metálicos (Fiel ao crop do usuário)
private val CardGlassGradient = Brush.verticalGradient(
    listOf(
        Color(0xFF2A3042), // Topo com reflexo prateado translúcido e luminoso
        Color(0xFF1D212D), // Carvão superior metálico
        Color(0xFF13151D), // Centro do card
        Color(0xFF0A0C11)  // Base escura profunda
    )
)
private val CardGradient = CardGlassGradient

// Borda Metálica com Destaque Hairline no Topo
private val CardBorderBrush = Brush.verticalGradient(
    listOf(
        Color(0xFFA8B3CC), // Brilho prateado nítido e luminoso na borda superior
        Color(0xFF485068), // Meio metálico
        Color(0xFF1D202A)  // Base escura
    )
)

// Gradiente dos Cards de Botão Toggle (Destacar Texto / Modo Foco)
private val ToggleCardGradient = Brush.verticalGradient(
    listOf(
        Color(0xFF2D3242), // Topo com brilho
        Color(0xFF1B1E28), // Meio
        Color(0xFF101218)  // Base
    )
)

private val ToggleBorderBrush = Brush.verticalGradient(
    listOf(
        Color(0xFF6B7594), // Topo prateado luminoso
        Color(0xFF262A38)  // Base
    )
)

// Gradiente para Botões Secundários Metálicos (Loop, Timer, Ajustes)
private val SecondaryButtonGradient = Brush.verticalGradient(
    listOf(
        Color(0xFF242735),
        Color(0xFF141620)
    )
)

// Gradiente para os Badges de Formato (TXT, PDF, DOCX, MD)
private val BadgeGradient = Brush.verticalGradient(
    listOf(
        Color(0xFF1B1E2B),
        Color(0xFF12141D)
    )
)

private val OrangeGradient = TabActiveGradient

// Extensao para desenhar borda tracejada estilo mockup
fun Modifier.dashedBorder(
    strokeWidth: androidx.compose.ui.unit.Dp,
    color: Color,
    cornerRadius: androidx.compose.ui.unit.Dp,
    dashLength: androidx.compose.ui.unit.Dp = 8.dp,
    gapLength: androidx.compose.ui.unit.Dp = 6.dp
) = drawBehind {
    val stroke = Stroke(
        width = strokeWidth.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(dashLength.toPx(), gapLength.toPx()), 0f)
    )
    drawRoundRect(
        color = color,
        topLeft = androidx.compose.ui.geometry.Offset(strokeWidth.toPx() / 2, strokeWidth.toPx() / 2),
        size = androidx.compose.ui.geometry.Size(
            size.width - strokeWidth.toPx(),
            size.height - strokeWidth.toPx()
        ),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerRadius.toPx(), cornerRadius.toPx()),
        style = stroke
    )
}

enum class StudioTab(val label: String, val icon: ImageVector) {
    LEITURA("Reading", Icons.Default.MenuBook),
    BIBLIOTECA("Library", Icons.AutoMirrored.Filled.LibraryBooks),
    VOZ_AUDIO("Voice & Audio", Icons.Default.Tune),
    AJUSTES("Settings", Icons.Default.Settings)
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleSpeakIntent(intent)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = BgDark
                ) {
                    ReadToMeStudioScreen()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val app = application as? ReadToMeApp
        if (app != null && isAccessibilityServiceEnabled(this)) {
            app.preferences.isFloatingBubbleEnabled = true
            ReadToMeAccessibilityService.instance?.updateBubbleVisibility()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleSpeakIntent(intent)
    }

    private fun handleSpeakIntent(intent: Intent?) {
        val speakText = intent?.getStringExtra("speak_text")
        if (!speakText.isNullOrBlank()) {
            val app = application as? ReadToMeApp ?: return
            app.ttsEngine.speak(speakText, app.preferences.playbackSpeed)
        }
    }
}

/**
 * Verifica com precisao se o servico de acessibilidade do ReadToMe esta ativo no Android.
 */
fun isAccessibilityServiceEnabled(context: Context): Boolean {
    val expected = android.content.ComponentName(context, ReadToMeAccessibilityService::class.java)
    val enabledServices = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
    ) ?: return false
    val splitter = TextUtils.SimpleStringSplitter(':')
    splitter.setString(enabledServices)
    while (splitter.hasNext()) {
        val component = android.content.ComponentName.unflattenFromString(splitter.next())
        if (component != null && component == expected) {
            return true
        }
    }
    return false
}

@Composable
fun ReadToMeStudioScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    val app = context.applicationContext as ReadToMeApp
    val prefs = remember { app.preferences }

    val playbackState by app.ttsEngine.playbackState.collectAsState()

    // Aba de Navegação Ativa
    var currentTab by remember { mutableStateOf(StudioTab.LEITURA) }

    // Estado da Leitura
    var directInputText by remember { mutableStateOf("") }
    var activeDocumentTitle by remember { mutableStateOf("Direct Text") }
    var isProcessing by remember { mutableStateOf(false) }
    var processingStatus by remember { mutableStateOf<String?>(null) }
    var highlightInReading by remember { mutableStateOf(true) }

    // Preferências de Motor de Voz
    var selectedVoiceEngine by remember { mutableStateOf(prefs.voiceEngine) }
    var elevenLabsApiKey by remember { mutableStateOf(prefs.elevenLabsApiKey) }
    var elevenLabsVoiceId by remember { mutableStateOf(prefs.elevenLabsVoiceId) }
    var showElevenApiKey by remember { mutableStateOf(false) }

    // Preferências ReadToMe Neural (Grátis - On-Device)
    var kokoroSpeakerId by remember { mutableStateOf(prefs.kokoroSpeakerId) }

    // Preferências de Idioma e Voz Nativa Masculina
    var speechLanguage by remember { mutableStateOf(prefs.speechLanguage) }
    var nativeVoiceMale by remember { mutableStateOf(prefs.nativeVoiceMale) }


    // Preferências do Gemini AI
    var geminiApiKey by remember { mutableStateOf(prefs.geminiApiKey) }
    var showGeminiApiKey by remember { mutableStateOf(false) }
    var isAiCleaningEnabled by remember { mutableStateOf(prefs.isAiCleaningEnabled) }

    // Preferências de Interface
    var isFloatingBubbleEnabled by remember { mutableStateOf(prefs.isFloatingBubbleEnabled) }

    // Velocidade
    var currentSpeed by remember { mutableFloatStateOf(prefs.playbackSpeed) }
    val isPlaying = playbackState is PlaybackState.Playing

    // File Picker para Documentos (PDF / TXT)
    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                isProcessing = true
                processingStatus = "Extracting text from document..."
                try {
                    val result = DocumentReaderHelper.extractText(context, uri) { current, total ->
                        processingStatus = "Reading PDF with OCR: Page $current of $total..."
                    }
                    result.onSuccess { doc ->
                        directInputText = doc.text
                        activeDocumentTitle = doc.fileName
                        processingStatus = "Document '${doc.fileName}' loaded! (${doc.pageCount} p.)"
                        Toast.makeText(context, "Document loaded successfully!", Toast.LENGTH_SHORT).show()
                        app.ttsEngine.speak(doc.text, currentSpeed)
                    }.onFailure { err ->
                        processingStatus = null
                        Toast.makeText(context, "Error loading document: ${err.message}", Toast.LENGTH_LONG).show()
                    }
                } finally {
                    isProcessing = false
                }
            }
        }
    }

    // Função para analisar e ler link de notícia/site
    fun processAndReadWebLink(targetText: String) {
        val detectedUrl = WebArticleExtractor.findUrlInText(targetText)
        if (detectedUrl == null) {
            Toast.makeText(context, "No HTTP/HTTPS link found in text.", Toast.LENGTH_SHORT).show()
            return
        }

        scope.launch {
            isProcessing = true
            processingStatus = "Downloading and cleaning webpage content..."
            try {
                val extractResult = WebArticleExtractor.extractArticle(detectedUrl)
                extractResult.onSuccess { article ->
                    var finalSpeechText = article.cleanContent

                    if (geminiApiKey.isNotBlank() && isAiCleaningEnabled) {
                        processingStatus = "Gemini AI generating editorial script..."
                        val geminiResult = GeminiTextProcessor.summarizeForSpokenAudio(
                            articleText = "${article.title}\n\n${article.cleanContent}",
                            apiKey = geminiApiKey
                        )
                        geminiResult.onSuccess { spokenScript ->
                            finalSpeechText = spokenScript
                        }
                    }

                    directInputText = "${article.title}\n\n$finalSpeechText"
                    activeDocumentTitle = article.title.take(30).ifBlank { "Web Article" }
                    processingStatus = "Article ready! Starting narration..."
                    app.ttsEngine.speak(directInputText, currentSpeed)
                }.onFailure { err ->
                    Toast.makeText(context, "Failed to extract webpage: ${err.message}", Toast.LENGTH_LONG).show()
                }
            } finally {
                isProcessing = false
            }
        }
    }

    val isA11yEnabled = isAccessibilityServiceEnabled(context, ReadToMeAccessibilityService::class.java)

        // Layout Principal com Fundo Profundo e Brilhos Atmosféricos Laranja (Design 02)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        // Ondas / Arcos de iluminação sutil laranja no fundo (como no mockup)
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Brilho quente suave no topo direito atrás do hero 3D
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x35F97316), Color(0x12EA580C), Color.Transparent),
                    center = androidx.compose.ui.geometry.Offset(size.width * 0.82f, size.height * 0.08f),
                    radius = size.width * 0.65f
                )
            )
            // Brilho suave na base inferior
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x20F97316), Color.Transparent),
                    center = androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.98f),
                    radius = size.width * 0.7f
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
                // =========================================================================
        // 1. CABEÇALHO EXECUTIVO: NOVA LOGOMARCA + MICROFONE 3D COM ANEL NEON + AJUSTES
        // =========================================================================
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Lado Esquerdo: Nova Logomarca ReadToMe Estúdio Inteligente de Voz
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_readtome_logo),
                        contentDescription = "ReadToMe Logo",
                        modifier = Modifier
                            .height(58.dp)
                            .fillMaxWidth(0.95f),
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.CenterStart
                    )
                }

                // Lado Direito: Microfone 3D Vivo com Efeito Neon Circulando + Botão de Ajustes
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                prefs.isFloatingBubbleEnabled = true
                                isFloatingBubbleEnabled = true
                                if (isAccessibilityServiceEnabled(context)) {
                                    ReadToMeAccessibilityService.instance?.updateBubbleVisibility()
                                    Toast.makeText(context, "Floating screen assistant activated!", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Enable ReadToMe in Accessibility Settings", Toast.LENGTH_LONG).show()
                                    try { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) } catch (e: Exception) {}
                                }
                            }
                    ) {
                        Animated3dMicHero(isPlaying = isPlaying)
                    }

                    // Botão Metálico Circular de Ajustes
                    IconButton(
                        onClick = { currentTab = StudioTab.AJUSTES },
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF141620))
                            .border(1.dp, Color(0xFF282D3D), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = if (currentTab == StudioTab.AJUSTES) OrangePrimary else SilverBright,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }

        // 2. BARRA DE NAVEGAÇÃO HORIZONTAL EM CONTAINER UNIFICADO (DESIGN 02)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF10121A))
                .border(1.dp, Color(0xFF222635), RoundedCornerShape(16.dp))
                .padding(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StudioTab.values().forEach { tab ->
                    val isSelected = currentTab == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .then(
                                if (isSelected) {
                                    Modifier
                                        .shadow(10.dp, RoundedCornerShape(12.dp), spotColor = Color(0xFFDF5F00))
                                        .background(TabActiveGradient)
                                        .border(1.dp, Color(0xFFFFB37E), RoundedCornerShape(12.dp))
                                } else {
                                    Modifier.background(Color.Transparent)
                                }
                            )
                            .clickable { currentTab = tab },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = null,
                                tint = if (isSelected) Color.White else Color(0xFF8E93A6),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = tab.label,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else Color(0xFF8E93A6),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // =========================================================================
        // 3. CORPO DINÂMICO CONFORME A ABA SELECIONADA
        // =========================================================================
        Box(modifier = Modifier.weight(1f)) {
            Crossfade(targetState = currentTab, label = "tab_fade") { tab ->
                when (tab) {
                    StudioTab.LEITURA -> LeituraTabContent(

                        directInputText = directInputText,
                        onTextChanged = { directInputText = it },
                        activeDocumentTitle = activeDocumentTitle,
                        isProcessing = isProcessing,
                        processingStatus = processingStatus,
                        isPlaying = isPlaying,
                        currentSpeed = currentSpeed,
                        onSpeedChanged = {
                            currentSpeed = it
                            prefs.playbackSpeed = it
                            app.ttsEngine.setPlaybackSpeed(it)
                        },
                        highlightInReading = highlightInReading,
                        onHighlightChanged = { highlightInReading = it },
                        isAiCleaningEnabled = isAiCleaningEnabled,
                        onAiCleaningChanged = {
                            isAiCleaningEnabled = it
                            prefs.isAiCleaningEnabled = it
                        },
                        selectedVoiceEngine = selectedVoiceEngine,
                        kokoroSpeakerId = kokoroSpeakerId,
                        elevenLabsVoiceId = elevenLabsVoiceId,
                        nativeVoiceMale = nativeVoiceMale,
                        onChooseFileClick = {
                            documentPickerLauncher.launch(arrayOf("application/pdf", "text/plain", "*/*"))
                        },
                        onPasteClick = {
                            val clip = clipboardManager.getText()
                            if (clip != null) {
                                directInputText = clip.text
                            }
                        },
                        onClearClick = {
                            directInputText = ""
                            processingStatus = null
                            activeDocumentTitle = "Direct Text"
                        },
                        onReadWebLinkClick = {
                            processAndReadWebLink(directInputText)
                        },
                        onPlayPauseClick = {
                            if (isPlaying) {
                                app.ttsEngine.stop()
                            } else {
                                val detectedUrl = WebArticleExtractor.findUrlInText(directInputText)
                                if (detectedUrl != null && directInputText.trim() == detectedUrl) {
                                    processAndReadWebLink(directInputText)
                                } else {
                                    val text = directInputText.ifBlank {
                                        "ReadToMe is ready to narrate any text or screen content with high natural audio."
                                    }
                                    app.ttsEngine.speak(text, currentSpeed)
                                }
                            }
                        },
                        onNavigateToVozTab = { currentTab = StudioTab.VOZ_AUDIO }
                    )

                    StudioTab.BIBLIOTECA -> BibliotecaTabContent(

                        activeDocumentTitle = activeDocumentTitle,
                        directInputText = directInputText,
                        isPlaying = isPlaying,
                        onReadDocument = {
                            if (directInputText.isNotBlank()) {
                                app.ttsEngine.speak(directInputText, currentSpeed)
                                currentTab = StudioTab.LEITURA
                            }
                        }
                    )

                    StudioTab.VOZ_AUDIO -> VozAudioTabContent(

                        selectedVoiceEngine = selectedVoiceEngine,
                        onSelectVoiceEngine = {
                            selectedVoiceEngine = it
                            prefs.voiceEngine = it
                        },
                        kokoroSpeakerId = kokoroSpeakerId,
                        onSelectKokoroSpeaker = {
                            kokoroSpeakerId = it
                            prefs.kokoroSpeakerId = it
                        },
                        elevenLabsApiKey = elevenLabsApiKey,
                        onElevenApiKeyChanged = { elevenLabsApiKey = it },
                        showElevenApiKey = showElevenApiKey,
                        onToggleShowElevenApiKey = { showElevenApiKey = !showElevenApiKey },
                        elevenLabsVoiceId = elevenLabsVoiceId,
                        onSelectElevenVoice = {
                            elevenLabsVoiceId = it
                            prefs.elevenLabsVoiceId = it
                        },
                        nativeVoiceMale = nativeVoiceMale,
                        onSelectNativeMale = { isMale ->
                            nativeVoiceMale = isMale
                            prefs.nativeVoiceMale = isMale
                            (app.ttsEngine as? com.readtome.app.audio.SpeechManager)?.nativeEngine?.applyLanguageAndVoice(speechLanguage, isMale)
                        },
                        speechLanguage = speechLanguage,
                        onSelectSpeechLanguage = { lang ->
                            speechLanguage = lang
                            prefs.speechLanguage = lang
                            (app.ttsEngine as? com.readtome.app.audio.SpeechManager)?.nativeEngine?.applyLanguageAndVoice(lang, nativeVoiceMale)
                        },
                        currentSpeed = currentSpeed,
                        onSpeedChanged = {
                            currentSpeed = it
                            prefs.playbackSpeed = it
                            app.ttsEngine.setPlaybackSpeed(it)
                        },
                        directInputText = directInputText,
                        app = app,
                        onSaveAll = {
                            prefs.elevenLabsApiKey = elevenLabsApiKey
                            prefs.elevenLabsVoiceId = elevenLabsVoiceId
                            prefs.kokoroSpeakerId = kokoroSpeakerId
                            prefs.speechLanguage = speechLanguage
                            prefs.nativeVoiceMale = nativeVoiceMale
                            Toast.makeText(context, "Settings saved successfully!", Toast.LENGTH_SHORT).show()
                        }
                    )

                    StudioTab.AJUSTES -> AjustesTabContent(

                        geminiApiKey = geminiApiKey,
                        onGeminiApiKeyChanged = { geminiApiKey = it },
                        showGeminiApiKey = showGeminiApiKey,
                        onToggleShowGeminiApiKey = { showGeminiApiKey = !showGeminiApiKey },
                        isAiCleaningEnabled = isAiCleaningEnabled,
                        onAiCleaningEnabledChanged = {
                            isAiCleaningEnabled = it
                            prefs.isAiCleaningEnabled = it
                        },
                        onSaveGeminiKey = {
                            prefs.geminiApiKey = geminiApiKey
                            Toast.makeText(context, "Gemini key saved!", Toast.LENGTH_SHORT).show()
                        },
                        isFloatingBubbleEnabled = isFloatingBubbleEnabled,
                        onFloatingBubbleChanged = { enabled ->
                            isFloatingBubbleEnabled = enabled
                            prefs.isFloatingBubbleEnabled = enabled
                            if (enabled) {
                                if (isAccessibilityServiceEnabled(context)) {
                                    ReadToMeAccessibilityService.instance?.updateBubbleVisibility()
                                    Toast.makeText(context, "Floating button active!", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Enable ReadToMe under Installed Apps in Accessibility Settings.", Toast.LENGTH_LONG).show()
                                    try {
                                        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                    } catch (e: Exception) {
                                        // ignore
                                    }
                                }
                            } else {
                                ReadToMeAccessibilityService.instance?.updateBubbleVisibility()
                                Toast.makeText(context, "Floating button disabled.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                }
            }
        }
    }
}
}

// =========================================================================
// ABA 1: LEITURA (PLAYER, EDITOR E IMPORTAÇÃO)
// =========================================================================
// =========================================================================
// =========================================================================
// 1. HERO 3D ANIMADO: MICROFONE FLUTUANTE COM ANEL DE NEON CIRCULANDO
// =========================================================================
@Composable
fun Animated3dMicHero(
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "mic_fx")

    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.98f,
        targetValue = if (isPlaying) 1.08f else 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isPlaying) 600 else 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val floatY by infiniteTransition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_y"
    )

    val tiltAngle by infiniteTransition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tilt_angle"
    )

    val auraAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = if (isPlaying) 0.90f else 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isPlaying) 500 else 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_alpha"
    )

    val orbitRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isPlaying) 2400 else 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_rot"
    )

    Box(
        modifier = modifier.size(68.dp),
        contentAlignment = Alignment.Center
    ) {
        // Halo de brilho volumétrico neon laranja/âmbar
        Canvas(modifier = Modifier.size(76.dp)) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0x88F97316),
                        Color(0x33EA580C),
                        Color.Transparent
                    )
                ),
                radius = size.width / 2f,
                alpha = auraAlpha
            )
        }

        // Anel orbital de neon circulando o microfone
        Canvas(
            modifier = Modifier
                .size(64.dp)
                .rotate(orbitRotation)
        ) {
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0x22FFA94D),
                        Color(0x88FF9E58),
                        Color(0xFFFF7700),
                        Color.Transparent
                    )
                ),
                startAngle = 0f,
                sweepAngle = 260f,
                useCenter = false,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Container do Microfone 3D com física de flutuação e tilt
        Box(
            modifier = Modifier
                .size(54.dp)
                .graphicsLayer(
                    scaleX = pulseScale,
                    scaleY = pulseScale,
                    translationY = floatY * 4f,
                    rotationZ = tiltAngle,
                    shadowElevation = 12f
                )
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0F1117))
                .border(
                    width = 1.2.dp,
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF6B7594), Color(0xFF242735))
                    ),
                    shape = RoundedCornerShape(14.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_readtome_3d_mic),
                contentDescription = "ReadToMe 3D Studio Mic",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

// =========================================================================
// 2. EQUALIZADOR DINÂMICO DE FORMA DE ONDA SONORA EM TEMPO REAL
// =========================================================================
@Composable
fun AnimatedAudioWaveform(
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "wave_bars")

    val barHeights = List(28) { index ->
        infiniteTransition.animateFloat(
            initialValue = 0.2f,
            targetValue = if (isPlaying) (0.35f + ((index * 7) % 9) * 0.08f) else 0.2f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (isPlaying) (260 + (index % 5) * 70) else 1500,
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "wave_bar_$index"
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        barHeights.forEachIndexed { index, animHeight ->
            val isActiveProgress = index < 11
            val barColor = if (isPlaying && isActiveProgress) {
                OrangePrimary
            } else if (isPlaying) {
                Color(0xFF555E75)
            } else if (isActiveProgress) {
                Color(0xFFEA580C)
            } else {
                Color(0xFF222634)
            }

            val heightFactor = if (isPlaying) animHeight.value else (0.22f + (index % 4) * 0.08f)

            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height((32 * heightFactor).coerceAtLeast(4f).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(barColor)
            )
        }
    }
}

// SWITCH METÁLICO 3D COM ACABAMENTO SKEUOMÓRFICO IDÊNTICO AO PROTÓTIPO
// =========================================================================
@Composable
fun GlossySwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val thumbOffset by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (checked) 18f else 2f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "switch_thumb"
    )

    Box(
        modifier = modifier
            .width(42.dp)
            .height(24.dp)
            .shadow(4.dp, RoundedCornerShape(12.dp), spotColor = if (checked) Color(0x66EA580C) else Color(0x33000000))
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (checked) {
                    Brush.horizontalGradient(
                        listOf(Color(0xFFFA7718), Color(0xFFD84E00))
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(Color(0xFF20232E), Color(0xFF111319))
                    )
                }
            )
            .border(
                1.dp,
                if (checked) Color(0xFFFF9E58) else Color(0xFF33384B),
                RoundedCornerShape(12.dp)
            )
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .padding(start = thumbOffset.dp)
                .size(20.dp)
                .shadow(3.dp, CircleShape, spotColor = Color(0x66000000))
                .clip(CircleShape)
                .background(
                    if (checked) {
                        Brush.radialGradient(
                            listOf(Color(0xFFFFFFFF), Color(0xFFE2E4E8))
                        )
                    } else {
                        Brush.radialGradient(
                            listOf(Color(0xFFB0B7C6), Color(0xFF707686))
                        )
                    }
                )
                .border(
                    0.5.dp,
                    if (checked) Color(0xCCFFFFFF) else Color(0x44FFFFFF),
                    CircleShape
                )
        )
    }
}

@Composable
private fun LeituraTabContent(

    directInputText: String,
    onTextChanged: (String) -> Unit,
    activeDocumentTitle: String,
    isProcessing: Boolean,
    processingStatus: String?,
    isPlaying: Boolean,
    currentSpeed: Float,
    onSpeedChanged: (Float) -> Unit,
    highlightInReading: Boolean,
    onHighlightChanged: (Boolean) -> Unit,
    isAiCleaningEnabled: Boolean,
    onAiCleaningChanged: (Boolean) -> Unit,
    selectedVoiceEngine: VoiceEngineType,
    kokoroSpeakerId: Int,
    elevenLabsVoiceId: String,
    nativeVoiceMale: Boolean,
    onChooseFileClick: () -> Unit,
    onPasteClick: () -> Unit,
    onClearClick: () -> Unit,
    onReadWebLinkClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onNavigateToVozTab: () -> Unit
) {
    var focusMode by remember { mutableStateOf(false) }

    // Rótulo da voz ativa
    val voiceDisplayName = when (selectedVoiceEngine) {
        VoiceEngineType.KOKORO -> "Kokoro · Speaker $kokoroSpeakerId"
        VoiceEngineType.AUTO_CASCADE -> "Automatic provider selection"
        VoiceEngineType.ELEVEN_LABS -> {
            elevenLabsVoiceId.ifBlank { "Rachel" } + " · ElevenLabs"
        }
        VoiceEngineType.OPENAI_COMPATIBLE -> "OpenAI-compatible speech"
        VoiceEngineType.NATIVE -> {
            if (nativeVoiceMale) "Android Native (Male)" else "Android Native (Female)"
        }
        else -> "Camila · ReadToMe"
    }

    val wordCount = if (directInputText.isNotBlank()) directInputText.trim().split(" ").size else 0
    val estimatedMinutes = if (wordCount > 0) ((wordCount / (150f * currentSpeed)).coerceAtLeast(1f)).toInt() else 5
    val estimatedSeconds = if (wordCount > 0) (wordCount % 60) else 32

    val scrollState = rememberScrollState()
    LaunchedEffect(Unit) {
        scrollState.scrollTo(0)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // =========================================================================
        // SEÇÃO 1 (INVERTIDA PARA O TOPO): "TEXTO OU LINK"
        // Destaque prioritário para colar e ler texto imediatamente
        // =========================================================================
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(204.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            border = BorderStroke(1.dp, CardBorderBrush)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CardGlassGradient)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Linha de Cabeçalho: Título + Ações de Colar e Limpar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Link,
                                contentDescription = null,
                                tint = OrangePrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Text or link",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        // Botões de Ação com Acabamento Metálico
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IconButton(
                                onClick = onPasteClick,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF1B1E2B))
                                    .border(1.dp, Color(0xFF2E3345), RoundedCornerShape(8.dp))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentPaste,
                                    contentDescription = "Paste",
                                    tint = OrangePrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            if (directInputText.isNotEmpty()) {
                                IconButton(
                                    onClick = onClearClick,
                                    modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF1B1E2B))
                                    .border(1.dp, Color(0xFF2E3345), RoundedCornerShape(8.dp))
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "Clear",
                                        tint = Color(0xFF8E93A6),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Área de Entrada Confortável e Escura (Recessed Input Box)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF07090E))
                            .border(1.dp, Color(0xFF1C202C), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                                BasicTextField(
                                    value = directInputText,
                                    onValueChange = onTextChanged,
                                    modifier = Modifier.fillMaxSize(),
                                    textStyle = TextStyle(
                                        color = Color.White,
                                        fontSize = 12.5.sp,
                                        lineHeight = 17.sp
                                    ),
                                    decorationBox = { innerTextField ->
                                        if (directInputText.isEmpty()) {
                                            Text(
                                                text = "Paste text or article link here to narrate...",
                                                color = Color(0xFF5A5F72),
                                                fontSize = 12.sp
                                            )
                                        }
                                        innerTextField()
                                    }
                                )
                            }
                            
                            // Linha de métricas: contador de palavras e tempo estimado
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (wordCount > 0) "$wordCount words • ~$estimatedMinutes min" else "0 words • ~0 min",
                                    fontSize = 10.sp,
                                    color = Color(0xFF6B7280)
                                )
                                Text(
                                    text = activeDocumentTitle.ifBlank { "Direct Text" },
                                    fontSize = 10.sp,
                                    color = Color(0xFF8E93A6)
                                )
                            }
                        }
                    }

                    // Feedback de Processamento ou Link Web Detectado
                    if (directInputText.contains("http://") || directInputText.contains("https://")) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0x22F97316))
                                .border(1.dp, Color(0x55F97316), RoundedCornerShape(8.dp))
                                .clickable { onReadWebLinkClick() }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Link, contentDescription = null, tint = OrangePrimary, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Web link detected • Tap to extract article",
                                fontSize = 10.5.sp,
                                color = OrangePrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else if (isProcessing || processingStatus != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF161924))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            if (isProcessing) {
                                CircularProgressIndicator(color = OrangePrimary, strokeWidth = 2.dp, modifier = Modifier.size(11.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                            } else {
                                Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(text = processingStatus ?: "", fontSize = 10.5.sp, color = Color(0xFF8E93A6))
                        }
                    }
                }
            }
        }

        // =========================================================================
        // SEÇÃO 2: "ADICIONAR TEXTO" (MOLDURA TRACEJADA COM GRADIENTE METÁLICO)
        // Altura ampliada (228dp) para garantir visibilidade perfeita do botão Escolher arquivo
        // =========================================================================
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(228.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            border = BorderStroke(1.dp, CardBorderBrush)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CardGlassGradient)
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .dashedBorder(1.2.dp, Color(0xFF434B62), 16.dp, 8.dp, 5.dp)
                        .padding(vertical = 10.dp, horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Ícone Central de Documento com Badge Laranja "+"
                        Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(SecondaryButtonGradient)
                                    .border(1.dp, BorderMetallic, RoundedCornerShape(9.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Description,
                                    contentDescription = null,
                                    tint = Color(0xFFD4D7E2),
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(13.dp)
                                    .align(Alignment.BottomEnd)
                                    .clip(CircleShape)
                                    .background(OrangePrimary)
                                    .border(1.dp, Color(0xFF11131B), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("+", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "Add text",
                            fontSize = 16.sp,
                            fontFamily = AppFont,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )

                        Spacer(modifier = Modifier.height(3.dp))

                        Text(
                            text = "Paste text, drag a file here or choose a file.",
                            fontSize = 11.sp,
                            fontFamily = AppFont,
                            color = Color(0xFF8E93A6),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Linha com 4 Badges de Formatos: TXT, PDF, DOCX, MD
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(
                                Triple("TXT", Color(0xFF00C2FF), Icons.Default.Description),
                                Triple("PDF", Color(0xFFFF4D4D), Icons.Default.Description),
                                Triple("DOCX", Color(0xFF2B7FFF), Icons.Default.Description),
                                Triple("MD", Color(0xFFA855F7), Icons.Default.Description)
                            ).forEach { (label, tintColor, icon) ->
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(BadgeGradient)
                                        .border(1.dp, BorderMetallic, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(icon, contentDescription = null, tint = tintColor, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(label, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFC5C8D4))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Botão Metálico 3D Chanfrado: [ 📁 Escolher arquivo  ⌄ ]
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.82f)
                                .height(40.dp)
                                .shadow(8.dp, RoundedCornerShape(12.dp), spotColor = Color(0x66000000))
                                .clip(RoundedCornerShape(12.dp))
                                .background(MetallicButtonGradient)
                                .border(1.dp, Color(0xAAFFFFFF), RoundedCornerShape(12.dp))
                                .clickable { onChooseFileClick() }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FolderOpen,
                                    contentDescription = null,
                                    tint = Color(0xFF111319),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Choose file",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF111319)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = Color(0xFF111319),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // =========================================================================
        // SEÇÃO 3: "CONFIGURAÇÕES DE LEITURA"
        // Fundo com degradê metálico translúcido e botões toggle com acabamento 3D GlossySwitch
        // =========================================================================
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            border = BorderStroke(1.dp, CardBorderBrush)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CardGlassGradient)
                    .padding(14.dp)
            ) {
                Column {
                    // Título da Seção
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            tint = Color(0xFFC5C8D4),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Reading settings",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Linha 1: Voz
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToVozTab() }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = Color(0xFF8E93A6),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Voice",
                                fontSize = 12.sp,
                                color = Color(0xFFD4D7E2)
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = voiceDisplayName,
                                fontSize = 12.sp,
                                color = Color(0xFF9AA0B2)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = Color(0xFF9AA0B2),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    // Linha Divisória Sutil
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFF282D3D), Color.Transparent)))
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Linha 2: Velocidade
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Speed,
                            contentDescription = null,
                            tint = Color(0xFF8E93A6),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Speed",
                            fontSize = 12.sp,
                            color = Color(0xFFD4D7E2)
                        )
                        Spacer(modifier = Modifier.width(10.dp))

                        Slider(
                            value = currentSpeed,
                            onValueChange = onSpeedChanged,
                            valueRange = 0.5f..2.5f,
                            steps = 19,
                            modifier = Modifier
                                .weight(1f)
                                .height(22.dp),
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = OrangePrimary,
                                inactiveTrackColor = Color(0xFF222634)
                            )
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { onNavigateToVozTab() }
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1f×", currentSpeed),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF9AA0B2)
                            )
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = Color(0xFF9AA0B2),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Linha 3: Dois Cards Lado a Lado com Acabamento 3D em Relevo (ToggleCardGradient) e GlossySwitch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Card A: Destacar texto em leitura
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(58.dp)
                                .shadow(8.dp, RoundedCornerShape(12.dp), spotColor = Color(0x55000000))
                                .clip(RoundedCornerShape(12.dp))
                                .background(ToggleCardGradient)
                                .border(1.dp, ToggleBorderBrush, RoundedCornerShape(12.dp))
                                .clickable { onHighlightChanged(!highlightInReading) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(Color(0xFF1B1E29))
                                            .border(1.dp, Color(0xFF33384B), RoundedCornerShape(7.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "A",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "Highlight text",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "in reading",
                                            fontSize = 9.sp,
                                            color = Color(0xFF9AA0B2)
                                        )
                                    }
                                }
                                GlossySwitch(
                                    checked = highlightInReading,
                                    onCheckedChange = onHighlightChanged
                                )
                            }
                        }

                        // Card B: Modo foco (leitura imersiva)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(58.dp)
                                .shadow(8.dp, RoundedCornerShape(12.dp), spotColor = Color(0x55000000))
                                .clip(RoundedCornerShape(12.dp))
                                .background(ToggleCardGradient)
                                .border(1.dp, ToggleBorderBrush, RoundedCornerShape(12.dp))
                                .clickable { focusMode = !focusMode }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(Color(0xFF1B1E29))
                                            .border(1.dp, Color(0xFF33384B), RoundedCornerShape(7.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CropFree,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "Focus mode",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "(immersive reading)",
                                            fontSize = 9.sp,
                                            color = Color(0xFF9AA0B2)
                                        )
                                    }
                                }
                                GlossySwitch(
                                    checked = focusMode,
                                    onCheckedChange = { focusMode = it }
                                )
                            }
                        }
                    }
                }
            }
        }

        // =========================================================================
        // SEÇÃO 4 / PLAYER PROEMINENTE (BOTÃO CIRCULAR LARANJA DOMINANTE + ONDAS)
        // =========================================================================
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Ondas Sonoras Dinâmicas e Vivas (Visualizador de Áudio Animado)
            AnimatedAudioWaveform(
                isPlaying = isPlaying,
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .padding(bottom = 6.dp)
            )

            // Linha de Controles: Loop, Anterior, PLAY LARANJA GIGANTE, Próximo, Timer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Loop
                IconButton(
                    onClick = { /* loop */ },
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(SecondaryButtonGradient)
                        .border(1.dp, BorderMetallic, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Replay,
                        contentDescription = "Repeat",
                        tint = Color(0xFF9AA0B2),
                        modifier = Modifier.size(17.dp)
                    )
                }

                // Anterior
                IconButton(
                    onClick = { /* anterior */ },
                    modifier = Modifier.size(42.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "Previous",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // GRANDE BOTÃO CIRCULAR DE PLAY LARANJA QUEIMADO 3D (DESIGN 02)
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .shadow(22.dp, CircleShape, spotColor = Color(0xFFFA7718))
                        .clip(CircleShape)
                        .background(PlayButtonGradient)
                        .border(1.5.dp, Color(0xFFFFB074).copy(alpha = 0.7f), CircleShape)
                        .clickable { onPlayPauseClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }

                // Próximo
                IconButton(
                    onClick = { /* próximo */ },
                    modifier = Modifier.size(42.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Next",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Timer
                IconButton(
                    onClick = { /* temporizador */ },
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(SecondaryButtonGradient)
                        .border(1.dp, BorderMetallic, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = "Sleep Timer",
                        tint = Color(0xFF9AA0B2),
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Barra de Progresso Fina: 00:00 ━━━━━━●───────── 05:32
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "00:00",
                    fontSize = 11.sp,
                    color = Color(0xFF8E93A6),
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFF222634))
                ) {
                    // Trilha ativa
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (isPlaying) 0.35f else 0.08f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(OrangePrimary)
                    )
                }

                // Knob luminoso laranja
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFF852D))
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = if (estimatedMinutes > 0) String.format(Locale.US, "%02d:%02d", estimatedMinutes, (estimatedSeconds % 60)) else "05:32",
                    fontSize = 11.sp,
                    color = Color(0xFF8E93A6),
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Card Inferior do Documento Atual: [ 📄 ] Plano Concilia – Proposta v2 ...
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                border = BorderStroke(1.dp, CardBorderBrush)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CardGlassGradient)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF1D212E))
                                    .border(1.dp, Color(0xFF2E3448), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Description,
                                    contentDescription = null,
                                    tint = Color(0xFFC5C8D4),
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Column {
                                Text(
                                    text = activeDocumentTitle.ifBlank { "Plano Concilia – Proposta v2" },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (directInputText.isBlank()) "5 min 32 s • TXT" else "$wordCount words • ${estimatedMinutes} min • TXT",
                                    fontSize = 10.sp,
                                    color = Color(0xFF8E93A6)
                                )
                            }
                        }

                        IconButton(
                            onClick = { /* mais opções */ },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreHoriz,
                                contentDescription = "Options",
                                tint = Color(0xFF8E93A6),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}



// =========================================================================
// ABA 2: BIBLIOTECA (FASE 2 CONDICIONAL - ESTADO LIMPO SEM DADOS FALSOS)
// =========================================================================
@Composable
private fun BibliotecaTabContent(

    activeDocumentTitle: String,
    directInputText: String,
    isPlaying: Boolean,
    onReadDocument: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Library & History",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = SilverBright
        )

        // Documento Ativo da Sessão
        if (directInputText.isNotBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(1.dp, OrangeDeep)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Description, contentDescription = null, tint = OrangePrimary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = activeDocumentTitle,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = SilverBright
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0x22F97316))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(if (isPlaying) "Reading" else "In Memory", fontSize = 10.sp, color = OrangePrimary, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = directInputText.take(160) + if (directInputText.length > 160) "..." else "",
                        fontSize = 11.sp,
                        color = SilverMuted,
                        lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = onReadDocument,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = OrangeDeep)
                    ) {
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Resume Reading", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Card Transparente e Confiável da Fase 2
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.LibraryBooks,
                    contentDescription = null,
                    tint = SilverMuted,
                    modifier = Modifier.size(36.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Persistent Storage & Cloud Sync (Phase 2)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = SilverBright,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Local Room database persistence, bookmarks and document tagging are planned for Phase 2. All files loaded in your current session remain ready in the reading hub.",
                    fontSize = 11.sp,
                    color = SilverDark,
                    textAlign = TextAlign.Center,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

// =========================================================================
// ABA 3: VOZ E ÁUDIO (MOTORES, CATÁLOGO, TESTES E IDIOMA)
// =========================================================================
@Composable
private fun VozAudioTabContent(

    selectedVoiceEngine: VoiceEngineType,
    onSelectVoiceEngine: (VoiceEngineType) -> Unit,
    kokoroSpeakerId: Int,
    onSelectKokoroSpeaker: (Int) -> Unit,
    elevenLabsApiKey: String,
    onElevenApiKeyChanged: (String) -> Unit,
    showElevenApiKey: Boolean,
    onToggleShowElevenApiKey: () -> Unit,
    elevenLabsVoiceId: String,
    onSelectElevenVoice: (String) -> Unit,
    nativeVoiceMale: Boolean,
    onSelectNativeMale: (Boolean) -> Unit,
    speechLanguage: String,
    onSelectSpeechLanguage: (String) -> Unit,
    currentSpeed: Float,
    onSpeedChanged: (Float) -> Unit,
    directInputText: String,
    app: ReadToMeApp,
    onSaveAll: () -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Voice & Speech Engines",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = SilverBright
            )

            Button(
                onClick = onSaveAll,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = OrangeDeep)
            ) {
                Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Save All", fontSize = 11.sp)
            }
        }

        // SELETOR DE MODO / MOTOR (CASCATA OU ESPECÍFICO)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Cascata Inteligente
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selectedVoiceEngine == VoiceEngineType.AUTO_CASCADE) Color(0x33F97316) else SurfaceCardElevated)
                        .border(1.dp, if (selectedVoiceEngine == VoiceEngineType.AUTO_CASCADE) OrangePrimary else BorderSubtle, RoundedCornerShape(12.dp))
                        .clickable { onSelectVoiceEngine(VoiceEngineType.AUTO_CASCADE) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Automatic provider selection",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selectedVoiceEngine == VoiceEngineType.AUTO_CASCADE) OrangePrimary else SilverBright
                    )
                }

                // Linha de Motores Específicos
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EnginePill(
                        label = "Kokoro",
                        isSelected = selectedVoiceEngine == VoiceEngineType.KOKORO,
                        modifier = Modifier.weight(1.2f),
                        onClick = { onSelectVoiceEngine(VoiceEngineType.KOKORO) }
                    )
                    EnginePill(
                        label = "ElevenLabs",
                        isSelected = selectedVoiceEngine == VoiceEngineType.ELEVEN_LABS,
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectVoiceEngine(VoiceEngineType.ELEVEN_LABS) }
                    )
                    EnginePill(
                        label = "Android TTS",
                        isSelected = selectedVoiceEngine == VoiceEngineType.NATIVE,
                        modifier = Modifier.weight(0.9f),
                        onClick = { onSelectVoiceEngine(VoiceEngineType.NATIVE) }
                    )
                }
            }
        }

        // SUB-PAINEL 1: READTOME INTEGRADO (ON-DEVICE)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Kokoro · On-device",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = OrangePrimary
                        )
                        Text(
                            text = "Uses the installed Kokoro model package",
                            fontSize = 10.sp,
                            color = SilverMuted
                        )
                    }

                    Button(
                        onClick = {
                            onSelectVoiceEngine(VoiceEngineType.KOKORO)
                            val testText = directInputText.trim().ifBlank {
                                "Hello. This is the local Kokoro voice."
                            }
                            app.ttsEngine.speak(testText, currentSpeed)
                        },
                        modifier = Modifier.height(34.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = OrangeDeep)
                    ) {
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Listen Sample", fontSize = 11.sp)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text("Neural Voices:", fontSize = 11.sp, color = SilverBright, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(6.dp))

                // Nova Sequência das 5 Vozes Neurais
                val voicesRow1 = listOf(
                    ("Voice 1 (Default)") to 6,
                    ("Voice 2 (Classic)") to 0,
                    ("Voice 3 (Narrative)") to 4
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    voicesRow1.forEach { (label, id) ->
                        val isSelected = kokoroSpeakerId == id
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) Color(0x33F97316) else SurfaceCardElevated)
                                .border(1.dp, if (isSelected) OrangePrimary else BorderSubtle, RoundedCornerShape(8.dp))
                            .clickable { onSelectKokoroSpeaker(id) }
                            .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, fontSize = 10.sp, color = if (isSelected) OrangePrimary else SilverBright, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                val voicesRow2 = listOf(
                    ("Voice 4 (Dynamic)") to 5,
                    ("Voice 5 (Clear)") to 7
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    voicesRow2.forEach { (label, id) ->
                        val isSelected = kokoroSpeakerId == id
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) Color(0x33F97316) else SurfaceCardElevated)
                                .border(1.dp, if (isSelected) OrangePrimary else BorderSubtle, RoundedCornerShape(8.dp))
                            .clickable { onSelectKokoroSpeaker(id) }
                            .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, fontSize = 10.sp, color = if (isSelected) OrangePrimary else SilverBright, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
        }

        // SUB-PAINEL 2: ELEVENLABS (NUVEM)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "2. ElevenLabs (Studio Cloud)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = SilverBright
                )
                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = elevenLabsApiKey,
                    onValueChange = onElevenApiKeyChanged,
                    label = { Text("ElevenLabs API Key") },
                    placeholder = { Text("xi-api-key...") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = if (showElevenApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = onToggleShowElevenApiKey) {
                            Icon(
                                imageVector = if (showElevenApiKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = null,
                                tint = SilverDark
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceInput,
                        unfocusedContainerColor = SurfaceInput,
                        focusedBorderColor = OrangePrimary,
                        unfocusedBorderColor = BorderSubtle,
                        focusedTextColor = SilverBright,
                        unfocusedTextColor = SilverMuted
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                val elevenVoices = listOf(
                    ("George (Narrator / Free)") to "JBFqnCBsd6RMkjVDRZzb",
                    ("Sarah (Female / Free)") to "EXAVITQu4vr4xnSDxMaL",
                    ("Roger (Expressive / Free)") to "CwhRBWXzGAHq8TQ4Fs17",
                    ("Rachel (Paid Plan)") to "21m00Tcm4TlvDq8ikWAM"
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    elevenVoices.take(2).forEach { (label, id) ->
                        val isSelected = elevenLabsVoiceId == id
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) Color(0x33F97316) else SurfaceCardElevated)
                                .border(1.dp, if (isSelected) OrangePrimary else BorderSubtle, RoundedCornerShape(8.dp))
                                .clickable { onSelectElevenVoice(id) }
                                .padding(6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, fontSize = 10.sp, color = if (isSelected) OrangePrimary else SilverBright, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("ElevenLabs voice settings")
                ElevenLabsAudioSettings(app.preferences, onSelectElevenVoice)
            }
        }

        HttpSpeechSettings(app.preferences, selectedVoiceEngine, onSelectVoiceEngine)

        // SUB-PAINEL 3: VOZ NATIVA ANDROID (ESTRITAMENTE BRASIL - SEM SOTAQUE LUSO)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "3. Android Native Voice (Offline)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = SilverBright
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "System offline synthesizer with pure regional dialect filter.",
                    fontSize = 11.sp,
                    color = SilverMuted
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (nativeVoiceMale) Color(0x33F97316) else SurfaceCardElevated)
                            .border(1.dp, if (nativeVoiceMale) OrangePrimary else BorderSubtle, RoundedCornerShape(8.dp))
                            .clickable { onSelectNativeMale(true) }
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("👨 Male Voice", fontSize = 11.sp, color = if (nativeVoiceMale) OrangePrimary else SilverBright, fontWeight = if (nativeVoiceMale) FontWeight.Bold else FontWeight.Normal)
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (!nativeVoiceMale) Color(0x33F97316) else SurfaceCardElevated)
                            .border(1.dp, if (!nativeVoiceMale) OrangePrimary else BorderSubtle, RoundedCornerShape(8.dp))
                            .clickable { onSelectNativeMale(false) }
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("👩 Female Voice", fontSize = 11.sp, color = if (!nativeVoiceMale) OrangePrimary else SilverBright, fontWeight = if (!nativeVoiceMale) FontWeight.Bold else FontWeight.Normal)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = {
                        onSelectVoiceEngine(VoiceEngineType.NATIVE)
                        val speechMgr = app.ttsEngine as? com.readtome.app.audio.SpeechManager
                        speechMgr?.nativeEngine?.applyLanguageAndVoice(speechLanguage, nativeVoiceMale)
                        val testText = directInputText.trim().ifBlank {
                            "Hello! This is the Android native voice configured on your phone."
                        }
                        speechMgr?.nativeEngine?.speak(testText, currentSpeed)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceCardElevated),
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(14.dp), tint = OrangePrimary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Test Native Voice", fontSize = 11.sp, color = SilverBright)
                }
            }
        }

        // SELETOR DE IDIOMA (PT-BR / EN-US)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Android Voice Language",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = SilverBright
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Choose the language for the Android voice.",
                    fontSize = 11.sp,
                    color = SilverMuted
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val isPt = speechLanguage == "pt-BR"
                    val isEnglish = speechLanguage == "en-US"
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isPt) Color(0x33F97316) else SurfaceCardElevated)
                            .border(1.dp, if (isPt) OrangePrimary else BorderSubtle, RoundedCornerShape(10.dp))
                            .clickable { onSelectSpeechLanguage("pt-BR") }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Brazilian Portuguese", fontSize = 11.sp, color = if (isPt) OrangePrimary else SilverBright, fontWeight = if (isPt) FontWeight.Bold else FontWeight.Normal)
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isEnglish) Color(0x33F97316) else SurfaceCardElevated)
                            .border(1.dp, if (isEnglish) OrangePrimary else BorderSubtle, RoundedCornerShape(10.dp))
                            .clickable { onSelectSpeechLanguage("en-US") }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("English (US)", fontSize = 11.sp, color = if (isEnglish) OrangePrimary else SilverBright, fontWeight = if (isEnglish) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

// =========================================================================
// ABA 4: AJUSTES (GEMINI, ACESSIBILIDADE, RECURSOS E SOBRE)
// =========================================================================
@Composable
private fun AjustesTabContent(

    geminiApiKey: String,
    onGeminiApiKeyChanged: (String) -> Unit,
    showGeminiApiKey: Boolean,
    onToggleShowGeminiApiKey: () -> Unit,
    isAiCleaningEnabled: Boolean,
    onAiCleaningEnabledChanged: (Boolean) -> Unit,
    onSaveGeminiKey: () -> Unit,
    isFloatingBubbleEnabled: Boolean,
    onFloatingBubbleChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "System Settings & AI",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = SilverBright
        )

        // CARD GEMINI IA
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, tint = OrangePrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Editorial Intelligence (Gemini)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = SilverBright
                        )
                    }
                    Switch(
                        checked = isAiCleaningEnabled,
                        onCheckedChange = onAiCleaningEnabledChanged,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = OrangePrimary,
                            uncheckedThumbColor = SilverDark,
                            uncheckedTrackColor = SurfaceInput
                        )
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Converts web articles into spoken scripts, removes OCR noise and generates clear summaries.",
                    fontSize = 11.sp,
                    color = SilverMuted,
                    lineHeight = 16.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = geminiApiKey,
                    onValueChange = onGeminiApiKeyChanged,
                    label = { Text("Gemini API Key") },
                    placeholder = { Text("AIzaSy...") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = if (showGeminiApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = onToggleShowGeminiApiKey) {
                            Icon(
                                imageVector = if (showGeminiApiKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = null,
                                tint = SilverDark
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceInput,
                        unfocusedContainerColor = SurfaceInput,
                        focusedBorderColor = OrangePrimary,
                        unfocusedBorderColor = BorderSubtle,
                        focusedTextColor = SilverBright,
                        unfocusedTextColor = SilverMuted
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/app/apikey"))
                            context.startActivity(intent)
                        },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = OrangePrimary),
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Get Free Google Key", fontSize = 11.sp)
                    }

                    Button(
                        onClick = onSaveGeminiKey,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = OrangeDeep)
                    ) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save Key", fontSize = 11.sp)
                    }
                }
            }
        }

        // PREFERÊNCIAS DE INTERFACE (BOTÃO FLUTUANTE)
        val isServiceActive = remember(isFloatingBubbleEnabled) { isAccessibilityServiceEnabled(context) }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onFloatingBubbleChanged(!isFloatingBubbleEnabled) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Checkbox(
                            checked = isFloatingBubbleEnabled,
                            onCheckedChange = onFloatingBubbleChanged,
                            colors = CheckboxDefaults.colors(
                                checkedColor = OrangePrimary,
                                uncheckedColor = SilverDark,
                                checkmarkColor = Color.White
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Display floating screen button",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SilverBright
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isServiceActive && isFloatingBubbleEnabled) Color(0xFF16A34A).copy(alpha = 0.25f) else Color(0xFFEA580C).copy(alpha = 0.25f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (isServiceActive && isFloatingBubbleEnabled) ("ACTIVE") else ("NOT ENABLED"),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isServiceActive && isFloatingBubbleEnabled) Color(0xFF4ADE80) else Color(0xFFFB923C)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Bubble overlay to select and read screen contents in any app.",
                                fontSize = 11.sp,
                                color = SilverMuted
                            )
                        }
                    }
                }

                if (!isServiceActive) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            try {
                                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                            } catch (e: Exception) {
                                Toast.makeText(context, "Open Settings > Accessibility > Installed apps > ReadToMe", Toast.LENGTH_LONG).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(38.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Enable in Accessibility Settings",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // RECURSOS INTEGRADOS (MODOS DE USO)
        Text(
            text = "Integrated Usage Modes",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = SilverBright
        )

        AjustesFeatureCard(
            icon = Icons.Default.Description,
            title = "PDF & TXT Extraction",
            description = "Read books, invoices and contracts using built-in OCR."
        )

        AjustesFeatureCard(
            icon = Icons.Default.Link,
            title = "Smart Web News Extraction",
            description = "Paste web articles to discard menus and ads automatically."
        )

        AjustesFeatureCard(
            icon = Icons.Default.CropFree,
            title = "Visual Screen Selection",
            description = "Drag selection rectangle over WhatsApp, Telegram or apps."
        )

        AjustesFeatureCard(
            icon = Icons.Default.Security,
            title = "Samsung Accessibility Shortcut",
            description = "Connected to navigation bar accessibility button."
        )

        // RODAPÉ / SOBRE
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "ReadToMe v${com.readtome.app.BuildConfig.VERSION_NAME} (Build ${com.readtome.app.BuildConfig.VERSION_CODE})",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = SilverDark
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Updated at ${com.readtome.app.BuildConfig.BUILD_TIME}",
                fontSize = 10.sp,
                color = SilverDark
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

// =========================================================================
// COMPONENTES AUXILIARES
// =========================================================================
@Composable
private fun FormatChip(label: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(SurfaceCardElevated)
            .border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(text = label, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun EnginePill(
    label: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) Color(0x33F97316) else SurfaceCardElevated)
            .border(1.dp, if (isSelected) OrangePrimary else BorderSubtle, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) OrangePrimary else SilverMuted
        )
    }
}

@Composable
private fun AjustesFeatureCard(
    icon: ImageVector,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceCard)
            .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(SurfaceCardElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = OrangePrimary,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column {
            Text(text = title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SilverBright)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = description, fontSize = 11.sp, color = SilverMuted, lineHeight = 15.sp)
        }
    }
}

private fun isAccessibilityServiceEnabled(
    context: Context,
    serviceClass: Class<*>
): Boolean {
    val expectedId = "${context.packageName}/${serviceClass.name}"
    val enabledServices = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
    ) ?: return false

    val colonSplitter = TextUtils.SimpleStringSplitter(':')
    colonSplitter.setString(enabledServices)

    while (colonSplitter.hasNext()) {
        val componentName = colonSplitter.next()
        if (componentName.equals(expectedId, ignoreCase = true)) {
            return true
        }
    }
    return false
}
