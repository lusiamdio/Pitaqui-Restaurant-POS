package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.tr
import com.example.ui.components.ExecutiveCard
import com.example.ui.components.windowClassForWidth
import com.example.ui.theme.Crimson100
import com.example.ui.theme.Crimson700
import com.example.ui.theme.Gold500
import com.example.ui.theme.Navy900
import com.example.ui.viewmodel.AiInsightState

@Composable
fun AiAssistantScreen(
    aiState: AiInsightState,
    history: List<Pair<String, String>>,
    lang: AppLanguage,
    onAsk: (String) -> Unit,
) {
    var question by remember { mutableStateOf("") }
    val quickPrompts = if (lang == AppLanguage.PT_AO) listOf(
        "Quais produtos têm maior margem bruta?",
        "Que ingredientes podem esgotar em breve?",
        "Resumo financeiro e recomendações",
        "Que pratos devo promover esta semana?",
    ) else listOf(
        "Which products have the highest gross margins?",
        "Which ingredients are likely to run out?",
        "Financial summary and recommendations",
        "Which dishes should I promote this week?",
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val windowClass = windowClassForWidth(maxWidth)
        val isExpanded = windowClass.isExpanded

        Row(modifier = Modifier.fillMaxSize()) {
            // Left Prompt Suggestions Sidebar on Expanded Tablets
            if (isExpanded) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .width(296.dp)
                        .fillMaxHeight(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Gold500)
                            Text(tr(lang, "Assistente IA", "AI Assistant"), style = MaterialTheme.typography.headlineSmall)
                        }
                        Text(
                            tr(lang, "Análises em tempo real baseadas nos dados confirmados do restaurante.", "Real-time insights grounded in your live restaurant data."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            tr(lang, "Perguntas Rápidas", "Quick Insights"),
                            style = MaterialTheme.typography.titleSmall,
                            color = Navy900,
                        )
                        quickPrompts.forEach { prompt ->
                            ExecutiveCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onAsk(prompt) },
                            ) {
                                Text(
                                    prompt,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                        }
                    }
                }
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            // Main Chat Column
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                if (!isExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Gold500)
                            Column {
                                Text(tr(lang, "Assistente IA Executivo", "AI Business Assistant"), style = MaterialTheme.typography.headlineMedium)
                                Text(
                                    tr(lang, "Análises em tempo real baseadas nos dados confirmados do restaurante", "Real-time insights grounded in your live restaurant data"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(quickPrompts) { prompt ->
                                AssistChip(
                                    onClick = { onAsk(prompt) },
                                    label = { Text(prompt) },
                                )
                            }
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 820.dp),
                        contentPadding = PaddingValues(if (isExpanded) 24.dp else 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        if (history.isEmpty() && aiState is AiInsightState.Idle) {
                            item {
                                ExecutiveCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Gold500, modifier = Modifier.size(38.dp))
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            tr(lang, "Pergunte sobre o seu restaurante", "Ask about your restaurant"),
                                            style = MaterialTheme.typography.titleLarge,
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            tr(
                                                lang,
                                                "Toque numa sugestão ou escreva uma pergunta sobre receitas, margens, stock ou vendas.",
                                                "Tap a suggestion or ask about revenues, margins, stock alerts, or promotions.",
                                            ),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        items(history) { (q, a) ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    color = Navy900,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.align(Alignment.End).widthIn(max = 600.dp),
                                ) {
                                    Text(q, color = Color.White, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(14.dp))
                                }
                                ExecutiveCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(a, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
                                }
                            }
                        }

                        when (aiState) {
                            is AiInsightState.Loading -> item {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(8.dp)) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Text(tr(lang, "A analisar dados em tempo real...", "Analyzing live metrics..."))
                                }
                            }
                            is AiInsightState.Streaming -> item {
                                ExecutiveCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(tr(lang, "A gerar resposta...", "Streaming insight..."), style = MaterialTheme.typography.labelMedium, color = Gold500, fontWeight = FontWeight.Bold)
                                        Text(aiState.text, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                            is AiInsightState.Error -> item {
                                Surface(color = Crimson100, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                    Text(aiState.message, color = Crimson700, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(14.dp))
                                }
                            }
                            else -> {}
                        }
                    }
                }

                // Input Composer
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = if (isExpanded) 24.dp else 12.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 820.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = question,
                            onValueChange = { question = it },
                            placeholder = { Text(tr(lang, "Pergunte ao PITAQUI AI...", "Ask PITAQUI AI...")) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).testTag("ai_question_input"),
                        )
                        Button(
                            onClick = {
                                val q = question.trim()
                                if (q.isNotBlank()) {
                                    question = ""
                                    onAsk(q)
                                }
                            },
                            enabled = question.isNotBlank() && aiState !is AiInsightState.Loading && aiState !is AiInsightState.Streaming,
                            colors = ButtonDefaults.buttonColors(containerColor = Navy900),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(52.dp).testTag("ai_send_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = tr(lang, "Enviar", "Send"))
                        }
                    }
                }
            }
        }
    }
}
