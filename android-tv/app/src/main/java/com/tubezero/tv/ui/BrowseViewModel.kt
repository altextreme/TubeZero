package com.tubezero.tv.ui

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tubezero.tv.data.Video
import com.tubezero.tv.data.YouTubeRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class BrowseViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("search", Context.MODE_PRIVATE)

    var query by mutableStateOf("")
    var activeQuery by mutableStateOf("")
        private set
    var results by mutableStateOf<List<Video>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var recent by mutableStateOf(loadRecent())
        private set

    private var job: Job? = null

    init {
        search(recent.firstOrNull() ?: STARTER_CHIPS.first(), remember = false)
    }

    val chips: List<String>
        get() = (recent + STARTER_CHIPS).distinctBy { it.lowercase() }.take(10)

    fun search(text: String = query, remember: Boolean = true) {
        val q = text.trim()
        if (q.isEmpty()) return
        activeQuery = q
        if (remember) saveRecent(q)
        job?.cancel()
        job = viewModelScope.launch {
            loading = true
            error = null
            try {
                results = YouTubeRepository.search(q)
                if (results.isEmpty()) error = "No results for \"$q\""
            } catch (e: Exception) {
                results = emptyList()
                error = "Search failed: ${e.message ?: e.javaClass.simpleName}"
            } finally {
                loading = false
            }
        }
    }

    private fun loadRecent(): List<String> =
        prefs.getString(KEY_RECENT, "")!!.split('\n').filter { it.isNotBlank() }

    private fun saveRecent(q: String) {
        recent = (listOf(q) + recent.filterNot { it.equals(q, ignoreCase = true) }).take(MAX_RECENT)
        prefs.edit().putString(KEY_RECENT, recent.joinToString("\n")).apply()
    }

    companion object {
        private const val KEY_RECENT = "recent"
        private const val MAX_RECENT = 6
        val STARTER_CHIPS = listOf("Trending", "Music", "Gaming", "News", "Live", "Podcasts")
    }
}
