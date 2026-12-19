package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.engine.ExtractedFrameSample
import com.example.engine.KeyframeEngine
import com.example.model.AiDirectorState
import com.example.model.AiMontageOptions
import com.example.model.CinemaPresets
import com.example.ui.components.StudioBadge
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaCoral
import com.example.ui.theme.CinemaCyan
import com.example.ui.theme.CinemaViolet
import com.example.ui.theme.MonoBadgeStyle
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioTextMuted
import com.example.ui.theme.StudioTextOnAccent
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary

private val quickPromptIdeas = listOf(
    "اعمله ريلز 9:16 حماسي سريع مع انتقالات مكعب 3D وموسيقى إلكترونية وترجمة عريضة",
    "اعزل خلفية المتحدث واجعلها استوديو داكن، وحط ترجمة عربية واضحة فقط بدون موسيقى",
    "قصه على إيقاع الصوت وحوله لفيلم سينمائي عريض 2.39:1 بألوان درامية وحركة بطيئة",
    "اعمل إعلان فاخر مع عناوين ذهبية بخط الأميري وملصقات احترافية ومؤثرات صوتية"
)

/**
 * Pure Free-Text AI Director Studio:
 * No forced mood/pacing/switch pickers — just attach your media and WRITE freely what you want!
 * Gemini decides everything automatically and edits the project LIVE right in front of you.
 */
@Composable
fun AiDirectorScreen(
    aiState: AiDirectorState,
    extractedFrames: List<ExtractedFrameSample>,
    onGenerateMontage: (uris: List<Uri>, sceneKeys: List<String>, audioUri: Uri?, options: AiMontageOptions) -> Unit,
    onOpenGeneratedProject: (String) -> Unit,
    onResetState: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedUris = remember { mutableStateListOf<Uri>() }
    val selectedScenes = remember { mutableStateListOf("neon", "desert", "studio") }
    var selectedAudioUri by remember { mutableStateOf<Uri?>(null) }
    var prompt by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 6)
    ) { uris ->
        if (uris.isNotEmpty()) {
            selectedUris.clear()
            selectedUris.addAll(uris)
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) selectedAudioUri = uri
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Studio Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.dp, CinemaCyan.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_studio_hero),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(132.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xF008090C), Color(0xB00A0B0E), Color(0x881A1030))
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StudioBadge(text = "PROMPT TO EDIT", accent = CinemaCyan)
                                StudioBadge(text = "LIVE STUDIO", accent = CinemaViolet)
                            }
                            Column {
                                Text("اكتب اللي عايزه وبس", style = MaterialTheme.typography.headlineSmall, color = StudioTextPrimary)
                                Text("يفحص كل إطار وصوت ويفهم طلبك وينفذ المونتاج كاملاً أمامك مباشرة", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                            }
                        }
                    }
                }
            }

            // Live Inspection / Result / Error Card
            if (aiState !is AiDirectorState.Idle) {
                item {
                    when (aiState) {
                        is AiDirectorState.Generating -> Surface(
                            color = StudioSurface,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().border(1.dp, CinemaCyan, RoundedCornerShape(16.dp))
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = CinemaCyan, strokeWidth = 2.5.dp)
                                    Text(aiState.statusText, style = MaterialTheme.typography.titleSmall, color = CinemaCyan)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (aiState.extractedFramesCount > 0) StudioBadge(text = "${aiState.extractedFramesCount} إطار", accent = CinemaCyan)
                                    if (aiState.attachedRawVideo) StudioBadge(text = "فيديو كامل + صوت", accent = CinemaViolet)
                                    if (aiState.attachedAudio) StudioBadge(text = "تحليل صوتي", accent = CinemaAmber)
                                }
                                if (extractedFrames.isNotEmpty()) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(extractedFrames) { sample ->
                                            val bmp = remember(sample.bitmap) { sample.bitmap.asImageBitmap() }
                                            Box(
                                                modifier = Modifier
                                                    .size(width = 78.dp, height = 52.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .border(1.dp, CinemaCyan.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                            ) {
                                                Image(bitmap = bmp, contentDescription = "إطار ${sample.clipIndex + 1}", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                                Text(
                                                    text = KeyframeEngine.formatShortDuration(sample.timeMs),
                                                    style = MonoBadgeStyle,
                                                    color = Color.White,
                                                    modifier = Modifier.align(Alignment.BottomCenter).background(Color(0xAA000000)).padding(horizontal = 4.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                if (aiState.streamedPreview.isNotBlank()) {
                                    Text(aiState.streamedPreview, style = MonoBadgeStyle, color = StudioTextMuted, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }

                        is AiDirectorState.Success -> Surface(
                            color = StudioSurface,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().border(1.dp, CinemaCyan, RoundedCornerShape(16.dp))
                        ) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = CinemaCyan)
                                        Text(aiState.projectName, style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
                                    }
                                    IconButton(onClick = onResetState) {
                                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق", tint = StudioTextMuted)
                                    }
                                }
                                Text(aiState.summary, style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StudioBadge(text = "${aiState.clipsCount} مشاهد", accent = CinemaCyan)
                                    StudioBadge(text = "${aiState.stickersCount} ملصق", accent = CinemaViolet)
                                    StudioBadge(text = "${aiState.textsCount} نص", accent = CinemaAmber)
                                    StudioBadge(text = "${aiState.audioCount} صوت", accent = CinemaCyan)
                                }
                                if (aiState.insights.isNotEmpty()) {
                                    Text("ما شاهده وسمعه المخرج في ملفاتك:", style = MaterialTheme.typography.labelLarge, color = CinemaCyan)
                                    aiState.insights.forEach { insight ->
                                        Surface(
                                            color = StudioSurfaceElevated,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth().border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = "${insight.clipTitle} • ${insight.dominantMood}" + if (insight.hasSpeech) " • يحتوي كلام" else "",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = CinemaAmber
                                                )
                                                Text(insight.observedContent, style = MaterialTheme.typography.bodySmall, color = StudioTextPrimary)
                                            }
                                        }
                                    }
                                }
                                aiState.appliedNotes.forEach { note ->
                                    Text("- $note", style = MaterialTheme.typography.bodySmall, color = StudioTextPrimary)
                                }
                                Button(
                                    onClick = { onOpenGeneratedProject(aiState.projectId) },
                                    colors = ButtonDefaults.buttonColors(containerColor = CinemaCyan, contentColor = StudioTextOnAccent),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("فتح المشروع في المحرر")
                                }
                            }
                        }

                        is AiDirectorState.Error -> Surface(
                            color = StudioSurface,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().border(1.dp, CinemaCoral, RoundedCornerShape(16.dp))
                        ) {
                            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = CinemaCoral)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("تعذر إتمام المونتاج الذكي", style = MaterialTheme.typography.titleSmall, color = CinemaCoral)
                                    Text(aiState.message, style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                                }
                            }
                        }

                        AiDirectorState.Idle -> Unit
                    }
                }
            }

            // 1. Attach Videos / Images / Audio (simple, clean)
            item {
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("أرسل الفيديوهات أو الصور والصوت", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                            Surface(
                                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
                                shape = RoundedCornerShape(10.dp),
                                color = CinemaCyan.copy(alpha = 0.16f),
                                modifier = Modifier.border(1.dp, CinemaCyan, RoundedCornerShape(10.dp))
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = CinemaCyan, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("اختيار ملفات", style = MaterialTheme.typography.labelSmall, color = CinemaCyan)
                                }
                            }
                        }

                        if (selectedUris.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(selectedUris) { uri ->
                                    AsyncImage(
                                        model = uri,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(width = 88.dp, height = 60.dp).clip(RoundedCornerShape(10.dp)).border(1.dp, CinemaCyan, RoundedCornerShape(10.dp))
                                    )
                                }
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("neon" to "نيون", "desert" to "صحراء", "studio" to "استوديو").forEach { (key, label) ->
                                    val active = key in selectedScenes
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(60.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(if (active) 2.dp else 1.dp, if (active) CinemaCyan else StudioBorder, RoundedCornerShape(10.dp))
                                            .clickable {
                                                if (active && selectedScenes.size > 1) selectedScenes.remove(key)
                                                else if (!active) selectedScenes.add(key)
                                            }
                                    ) {
                                        Image(painter = painterResource(id = CinemaPresets.sceneDrawableRes(key)), contentDescription = label, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        Box(modifier = Modifier.fillMaxSize().background(Color(0x66000000)))
                                        Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White, modifier = Modifier.align(Alignment.BottomCenter).padding(4.dp))
                                    }
                                }
                            }
                        }

                        Surface(
                            onClick = { audioPicker.launch("audio/*") },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selectedAudioUri != null) CinemaAmber.copy(alpha = 0.14f) else StudioSurfaceElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, if (selectedAudioUri != null) CinemaAmber else StudioBorder, RoundedCornerShape(12.dp))
                                .testTag("ai_pick_audio_button")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = if (selectedAudioUri != null) CinemaAmber else StudioTextSecondary, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = if (selectedAudioUri != null) "تم إرفاق ملف صوتي لتحليله ومزامنته" else "إرفاق صوت أو تعليق أو أغنية (اختياري)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selectedAudioUri != null) CinemaAmber else StudioTextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (selectedAudioUri != null) {
                                    IconButton(onClick = { selectedAudioUri = null }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "إزالة الصوت", tint = CinemaCoral, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. PURE FREE-TEXT COMMAND BOX (The Heart of the Studio!)
            item {
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().border(1.5.dp, CinemaCyan.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("اكتب وصف المونتاج بحرية كاملة", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
                        OutlinedTextField(
                            value = prompt,
                            onValueChange = { prompt = it },
                            placeholder = {
                                Text(
                                    "اكتب كل اللي في بالك... الأبعاد (ريلز/يوتيوب/سينما)، الإيقاع، الألوان، هل تريد موسيقى أم لا، ترجمة، عزل خلفية، انتقالات 3D، ملصقات، عكس لقطة، أو أي تفصيل حرفياً...",
                                    color = StudioTextMuted
                                )
                            },
                            minLines = 5,
                            maxLines = 9,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CinemaCyan,
                                unfocusedBorderColor = StudioBorder,
                                focusedContainerColor = StudioSurfaceElevated,
                                unfocusedContainerColor = StudioSurfaceElevated,
                                focusedTextColor = StudioTextPrimary,
                                unfocusedTextColor = StudioTextPrimary
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("ai_prompt_input")
                        )

                        Text("أفكار سريعة (اضغط لملء الكتابة وتعديلها):", style = MaterialTheme.typography.labelSmall, color = StudioTextMuted)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(quickPromptIdeas) { idea ->
                                Surface(
                                    onClick = { prompt = idea },
                                    shape = RoundedCornerShape(10.dp),
                                    color = StudioSurfaceElevated,
                                    modifier = Modifier.border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                                ) {
                                    Text(
                                        text = idea,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StudioTextSecondary,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Single Clean Launch Button — AI figures out EVERYTHING from your words and edits LIVE!
            item {
                Button(
                    onClick = {
                        onGenerateMontage(
                            selectedUris.toList(),
                            selectedScenes.toList(),
                            selectedAudioUri,
                            AiMontageOptions(
                                prompt = prompt,
                                watchLiveAssembly = true
                            )
                        )
                    },
                    enabled = aiState !is AiDirectorState.Generating,
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaCyan, contentColor = StudioTextOnAccent),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(56.dp).testTag("ai_generate_button")
                ) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (aiState is AiDirectorState.Generating) "جاري الفحص والتخطيط..." else "نفّذ المونتاج وشاهده أمامك",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
