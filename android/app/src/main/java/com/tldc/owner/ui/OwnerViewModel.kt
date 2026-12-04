package com.tldc.owner.ui

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tldc.owner.BuildConfig
import com.tldc.owner.TldcApp
import com.tldc.owner.data.ApiException
import com.tldc.owner.data.LocalState
import com.tldc.owner.data.NewOrderDraft
import com.tldc.owner.data.NotAuthenticatedException
import com.tldc.owner.data.OrderUpdateDraft
import com.tldc.owner.data.PendingOperationEntity
import com.tldc.owner.data.ServerConfig
import com.tldc.owner.data.SessionState
import com.tldc.owner.data.SyncMeta
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException

data class UIData(
    val local: LocalState = LocalState(),
    val meta: SyncMeta = SyncMeta(),
    val pending: PendingOperationEntity? = null
)

class OwnerViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as TldcApp).repository
    private val appContext: Context = app.applicationContext

    val session = repo.session

    val data: StateFlow<UIData> = combine(repo.local, repo.meta, repo.pending) { local, meta, pending ->
        UIData(local, meta, pending)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UIData())

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _online = MutableStateFlow(isNetworkAvailable())
    val online: StateFlow<Boolean> = _online.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    private val connectivity = appContext.getSystemService(ConnectivityManager::class.java)
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _online.value = true
        }

        override fun onLost(network: Network) {
            _online.value = isNetworkAvailable()
        }
    }

    init {
        viewModelScope.launch { repo.start() }
        runCatching { connectivity?.registerDefaultNetworkCallback(networkCallback) }
    }

    private fun isNetworkAvailable(): Boolean {
        val manager = appContext.getSystemService(ConnectivityManager::class.java) ?: return true
        val network = manager.activeNetwork ?: return false
        val caps = manager.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun notify(message: String) {
        viewModelScope.launch { _messages.send(message) }
    }

    fun refresh(silent: Boolean = false) {
        if (session.value !is SessionState.SignedIn) return
        viewModelScope.launch {
            if (!silent) _busy.value = true
            repo.refresh()
                .onSuccess { _online.value = true }
                .onFailure { error ->
                    if (error is IOException) _online.value = false
                    if (!silent) notify(friendly(error))
                }
            _busy.value = false
        }
    }

    fun login(username: String, password: String, done: (String?) -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            repo.login(username, password)
                .onSuccess {
                    _online.value = true
                    done(null)
                }
                .onFailure { done(friendly(it)) }
            _busy.value = false
        }
    }

    fun logout() {
        viewModelScope.launch {
            _busy.value = true
            repo.logout()
            _busy.value = false
        }
    }

    fun createOrder(draft: NewOrderDraft, done: (Result<String>) -> Unit) {
        if (!_online.value) {
            done(Result.failure(IOException("You are offline. A connection is needed to book an order.")))
            return
        }
        viewModelScope.launch {
            _busy.value = true
            val result = repo.createOrder(draft)
            _busy.value = false
            result.onFailure { notify(friendly(it)) }
            done(result)
        }
    }

    fun updateOrder(orderId: String, version: Int, draft: OrderUpdateDraft, done: (Boolean) -> Unit) {
        mutate(done) { repo.updateOrder(orderId, version, draft) }
    }

    fun advanceStatus(orderId: String, version: Int, status: String, done: (Boolean) -> Unit) {
        mutate(done) { repo.advanceStatus(orderId, version, status) }
    }

    fun addPayment(orderId: String, version: Int, paise: Long, method: String, reference: String, done: (Boolean) -> Unit) {
        mutate(done) { repo.addPayment(orderId, version, paise, method, reference) }
    }

    fun reversePayment(orderId: String, version: Int, originalId: String, reason: String, done: (Boolean) -> Unit) {
        mutate(done) { repo.reversePayment(orderId, version, originalId, reason) }
    }

    private fun mutate(done: (Boolean) -> Unit, block: suspend () -> Result<Unit>) {
        if (!_online.value) {
            notify("You are offline. Changes need the server to confirm.")
            done(false)
            return
        }
        viewModelScope.launch {
            _busy.value = true
            val result = block()
            _busy.value = false
            result.onFailure { notify(friendly(it)) }
            done(result.isSuccess)
        }
    }

    fun loadOrder(id: String) {
        viewModelScope.launch {
            repo.loadOrder(id).onFailure { error ->
                if (error is IOException) notify("Showing the saved copy of this order.")
                else notify(friendly(error))
            }
        }
    }

    fun loadCustomer(id: String) {
        viewModelScope.launch {
            repo.loadCustomer(id).onFailure { error ->
                if (error is IOException) notify("Showing saved customer records.")
                else notify(friendly(error))
            }
        }
    }

    fun searchCustomers(query: String, done: (List<com.tldc.owner.data.CustomerEntity>) -> Unit) {
        viewModelScope.launch {
            runCatching { repo.searchCustomers(query) }
                .onSuccess { done(it) }
                .onFailure {
                    if (it !is IOException) notify(friendly(it))
                    done(emptyList())
                }
        }
    }

    fun exportJson(done: (Result<String>) -> Unit) {
        viewModelScope.launch {
            runCatching { repo.exportJson() }
                .onSuccess { done(Result.success(it)) }
                .onFailure { done(Result.failure(it)) }
        }
    }

    fun retryPending() {
        if (!_online.value) {
            notify("You are offline. The pending change will retry when the connection returns.")
            return
        }
        refresh()
    }

    fun discardPending() {
        viewModelScope.launch {
            repo.discardPending()
            notify("Pending change discarded on this phone.")
        }
    }

    fun debugServer(): String = if (BuildConfig.DEBUG) ServerConfig.baseUrl(appContext) else BuildConfig.DEFAULT_BASE_URL

    fun setDebugServer(value: String?) {
        ServerConfig.setDebugOverride(appContext, value)
        notify(if (value.isNullOrBlank()) "Using the production register." else "Test server saved. Sign in again to use it.")
    }

    fun friendly(error: Throwable): String = when (error) {
        is NotAuthenticatedException -> "Your sign-in expired. Please sign in again."
        is ApiException -> when (error.status) {
            401 -> error.message?.takeIf { it.isNotBlank() } ?: "Your sign-in expired. Please sign in again."
            403 -> "Your sign-in expired. Please sign in again."
            409 -> "Another device changed this record. Refresh, review, then retry."
            429 -> error.message ?: "Too many attempts. Try again shortly."
            else -> error.message?.takeIf { it.isNotBlank() && it != "Server unavailable" }
                ?: "The server could not complete this. Check the connection and retry."
        }
        is IOException -> "No connection. The server has not confirmed this change."
        is IllegalArgumentException -> error.message ?: "Check the details entered."
        else -> error.message?.takeIf { it.isNotBlank() } ?: "Something went wrong. Please retry."
    }

    override fun onCleared() {
        runCatching { connectivity?.unregisterNetworkCallback(networkCallback) }
        super.onCleared()
    }
}
