package com.example.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AccountRole
import com.example.data.local.NetworkObservationEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.ResearchDatabase
import com.example.data.local.StatusEventEntity
import com.example.data.local.StatusPostEntity
import com.example.data.local.TestAccountEntity
import com.example.data.repository.ResearchRepository
import com.example.domain.DashboardMetrics
import com.example.domain.ImportResult
import com.example.domain.LiveTransportSnapshot
import com.example.domain.LogCodec
import com.example.domain.NetworkInspector
import com.example.domain.ResearchEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ResearchUiState(
    val languageCode: String = "ar",
    val correlationWindowSec: Int = 180,
    val accounts: List<TestAccountEntity> = emptyList(),
    val statusPosts: List<StatusPostEntity> = emptyList(),
    val events: List<StatusEventEntity> = emptyList(),
    val networkObservations: List<NetworkObservationEntity> = emptyList(),
    val metrics: DashboardMetrics = DashboardMetrics(),
    val liveTransport: LiveTransportSnapshot = LiveTransportSnapshot("NONE", false, false, false, 0, 0),
    val isLoading: Boolean = true
)

class ResearchViewModel(application: Application) : AndroidViewModel(application) {
    private val db = ResearchDatabase.getInstance(application)
    private val prefs = PreferencesManager(application)
    private val repo = ResearchRepository(db.researchDao(), prefs)

    private val liveTransportFlow = MutableStateFlow(NetworkInspector.readCurrentTransport(application))
    private val initializedFlow = MutableStateFlow(false)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val uiState: StateFlow<ResearchUiState> = combine(
        repo.languageCodeFlow,
        repo.correlationWindowSecFlow,
        repo.accountsFlow,
        repo.statusPostsFlow,
        repo.eventsFlow
    ) { lang, window, accounts, posts, events ->
        CoreBundle(lang, window, accounts, posts, events)
    }.combine(
        combine(repo.networkObservationsFlow, liveTransportFlow, initializedFlow) { obs, transport, init ->
            ExtraBundle(obs, transport, init)
        }
    ) { core, extra ->
        ResearchUiState(
            languageCode = core.languageCode,
            correlationWindowSec = core.windowSec,
            accounts = core.accounts,
            statusPosts = core.posts,
            events = core.events,
            networkObservations = extra.observations,
            metrics = ResearchEngine.computeMetrics(core.events),
            liveTransport = extra.liveTransport,
            isLoading = !extra.initialized
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ResearchUiState()
    )

    init {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repo.ensureDemoSeededIfNeeded()
            }
            initializedFlow.value = true
        }
    }

    fun toggleLanguage() {
        val next = if (uiState.value.languageCode == "ar") "en" else "ar"
        viewModelScope.launch { repo.setLanguageCode(next) }
    }

    fun setLanguage(code: String) {
        viewModelScope.launch { repo.setLanguageCode(code) }
    }

    fun updateCorrelationWindow(seconds: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.setCorrelationWindowAndReanalyze(seconds)
        }
    }

    fun rerunEngine() {
        viewModelScope.launch(Dispatchers.IO) {
            repo.reanalyzeAllEvents()
        }
    }

    fun addAccount(
        alias: String,
        role: AccountRole,
        readReceiptsEnabled: Boolean,
        consentGranted: Boolean,
        notes: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.addAccount(alias, role, readReceiptsEnabled, consentGranted, notes)
            _messages.emit(if (uiState.value.languageCode == "ar") "تم حفظ الحساب الاختباري في SQLite" else "Test account saved to SQLite")
        }
    }

    fun toggleAccountReceipts(account: TestAccountEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.updateAccount(account.copy(readReceiptsEnabled = !account.readReceiptsEnabled))
        }
    }

    fun toggleAccountConsent(account: TestAccountEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.updateAccount(account.copy(consentGranted = !account.consentGranted))
        }
    }

    fun deleteAccount(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteAccount(id)
        }
    }

    fun createStatusPost(publisher: TestAccountEntity, title: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.createStatusPost(publisher, title)
            _messages.emit(if (uiState.value.languageCode == "ar") "تم إنشاء حالة اختبارية جديدة" else "New test status post created")
        }
    }

    fun recordControlledEvent(
        post: StatusPostEntity,
        viewer: TestAccountEntity,
        includeGroundTruth: Boolean,
        note: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.recordControlledEvent(post, viewer, includeGroundTruth, note)
            _messages.emit(if (uiState.value.languageCode == "ar") "تم تحليل الحدث وحفظه في SQLite" else "Event analyzed and saved to SQLite")
        }
    }

    fun runPairedAbComparison(
        post: StatusPostEntity,
        viewer: TestAccountEntity,
        includeGroundTruthForOffCase: Boolean
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.runPairedAbComparison(post, viewer, includeGroundTruthForOffCase)
            _messages.emit(if (uiState.value.languageCode == "ar") "تم حفظ المقارنة المزدوجة (A/B) وتحليل النتائج" else "Paired A/B comparison recorded and analyzed")
        }
    }

    fun importLogContent(raw: String, onDone: (ImportResult) -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = repo.importAuthorizedLog(raw)
            withContext(Dispatchers.Main) {
                onDone(result)
            }
        }
    }

    fun deleteEvent(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteEvent(id)
        }
    }

    fun refreshLiveTransport() {
        liveTransportFlow.value = NetworkInspector.readCurrentTransport(getApplication())
    }

    fun saveLiveTransportSnapshot(note: String = "") {
        val snap = NetworkInspector.readCurrentTransport(getApplication())
        liveTransportFlow.value = snap
        viewModelScope.launch(Dispatchers.IO) {
            repo.addNetworkObservation(snap.toEntity(note = note.ifBlank { "Live device ConnectivityManager snapshot" }))
            _messages.emit(if (uiState.value.languageCode == "ar") "تم حفظ لقطة حالة الشبكة في SQLite" else "Network metadata snapshot saved to SQLite")
        }
    }

    fun addLabNetworkObservation(
        protocolClass: String,
        approxBytes: Int,
        rttMs: Int,
        phase: String,
        note: String
    ) {
        val snap = NetworkInspector.readCurrentTransport(getApplication())
        liveTransportFlow.value = snap
        viewModelScope.launch(Dispatchers.IO) {
            repo.addNetworkObservation(
                NetworkObservationEntity(
                    timestamp = System.currentTimeMillis(),
                    transportType = snap.transportType,
                    isVpnActive = snap.isVpnActive,
                    isMetered = snap.isMetered,
                    isValidated = snap.isValidated,
                    downstreamKbps = snap.downstreamKbps,
                    upstreamKbps = snap.upstreamKbps,
                    protocolClass = protocolClass.ifBlank { "TLS 1.3" },
                    approxBytes = approxBytes.coerceAtLeast(0),
                    rttMs = rttMs.coerceAtLeast(0),
                    phase = phase.ifBlank { "LAB_TEST" },
                    note = note.trim(),
                    isDemoData = false
                )
            )
            _messages.emit(if (uiState.value.languageCode == "ar") "تمت إضافة ملاحظة الشبكة الوصفية" else "Metadata network observation saved")
        }
    }

    fun deleteNetworkObservation(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteNetworkObservation(id)
        }
    }

    fun buildExportJson(): String {
        val state = uiState.value
        return LogCodec.exportPseudonymizedJson(state.accounts, state.events, state.networkObservations)
    }

    fun buildAcademicReportMarkdown(): String {
        val state = uiState.value
        return LogCodec.buildAcademicReport(
            languageCode = state.languageCode,
            metrics = state.metrics,
            accountCount = state.accounts.size,
            observationCount = state.networkObservations.size,
            correlationWindowSec = state.correlationWindowSec
        )
    }

    fun reloadDemoData() {
        viewModelScope.launch(Dispatchers.IO) {
            repo.resetAndReloadDemo()
            _messages.emit(if (uiState.value.languageCode == "ar") "تمت إعادة تحميل العرض التجريبي الموافَق عليه" else "Consenting demo dataset reloaded")
        }
    }

    fun wipeAllData() {
        viewModelScope.launch(Dispatchers.IO) {
            repo.wipeAllData()
            _messages.emit(if (uiState.value.languageCode == "ar") "تم مسح جميع السجلات المحلية نهائياً" else "All local SQLite records wiped")
        }
    }

    private data class CoreBundle(
        val languageCode: String,
        val windowSec: Int,
        val accounts: List<TestAccountEntity>,
        val posts: List<StatusPostEntity>,
        val events: List<StatusEventEntity>
    )

    private data class ExtraBundle(
        val observations: List<NetworkObservationEntity>,
        val liveTransport: LiveTransportSnapshot,
        val initialized: Boolean
    )
}
