package com.reelsup.api.content.dto

data class AiAnalysisResponse(
    val suggestedCaptions: List<String>,
    val suggestedHashtags: List<String>,
)
