package com.tldc.owner.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tldc.owner.data.NewOrderDraft
import com.tldc.owner.data.SessionState

sealed interface Route {
    data object Tabs : Route
    data class OrderDetail(val id: String) : Route
    data class CustomerDetail(val id: String) : Route
    data class NewOrder(val customerId: String? = null) : Route
}

private enum class Tab(val label: String, val icon: ImageVector) {
    Home("Home", Icons.Default.Home),
    Orders("Orders", Icons.Default.ShoppingCart),
    Customers("Customers", Icons.Default.Person),
    More("More", Icons.Default.MoreVert)
}

@Composable
fun OwnerApp(vm: OwnerViewModel) {
    val session by vm.session.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val online by vm.online.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(vm) {
        vm.messages.collect { message -> snackbar.showSnackbar(message) }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brand.Canvas)
    ) {
        when (val state = session) {
            SessionState.Loading -> LoadingScreen()
            SessionState.SignedOut -> LoginScreen(vm, busy, online)
            is SessionState.SignedIn -> RegisterShell(vm, state.username, online)
        }
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(12.dp)
        )
    }
}

@Composable
private fun LoadingScreen() {
    Column(
        Modifier
            .fillMaxSize()
            .background(Brand.OceanDeep),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(180.dp))
        Box(
            Modifier
                .size(84.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(com.tldc.owner.R.drawable.tldc_mark),
                contentDescription = null,
                modifier = Modifier.size(70.dp)
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            "The Loyal Dryclean",
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White
        )
        Spacer(Modifier.height(20.dp))
        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp)
    }
}

@Composable
private fun RegisterShell(vm: OwnerViewModel, username: String, online: Boolean) {
    val data by vm.data.collectAsStateWithLifecycle()
    var tabName by rememberSaveable { mutableStateOf(Tab.Home.name) }
    var route by remember { mutableStateOf<Route>(Route.Tabs) }
    val tab = runCatching { Tab.valueOf(tabName) }.getOrDefault(Tab.Home)

    BackHandler(enabled = route !is Route.Tabs) { route = Route.Tabs }

    LaunchedEffect(Unit) { vm.refresh(silent = true) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (route is Route.Tabs) vm.refresh(silent = true)
    }

    Scaffold(
        containerColor = Brand.Canvas,
        bottomBar = {
            if (route is Route.Tabs) {
                NavigationBar(containerColor = Color.White, tonalElevation = 0.dp) {
                    Tab.entries.forEach { entry ->
                        NavigationBarItem(
                            selected = tab == entry,
                            onClick = { tabName = entry.name },
                            icon = { Icon(entry.icon, contentDescription = entry.label) },
                            label = { Text(entry.label, style = MaterialTheme.typography.labelMedium) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Brand.Ocean,
                                selectedTextColor = Brand.Ocean,
                                indicatorColor = Brand.Mist,
                                unselectedIconColor = Brand.Muted,
                                unselectedTextColor = Brand.Muted
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (val current = route) {
                Route.Tabs -> when (tab) {
                    Tab.Home -> DashboardScreen(
                        vm = vm,
                        data = data,
                        online = online,
                        onNewOrder = { route = Route.NewOrder() },
                        onOrder = { route = Route.OrderDetail(it) },
                        onCustomers = { tabName = Tab.Customers.name }
                    )
                    Tab.Orders -> OrdersScreen(
                        data = data,
                        online = online,
                        onOrder = { route = Route.OrderDetail(it) },
                        onNewOrder = { route = Route.NewOrder() },
                        onRefresh = { vm.refresh() }
                    )
                    Tab.Customers -> CustomersScreen(
                        vm = vm,
                        data = data,
                        online = online,
                        onCustomer = { route = Route.CustomerDetail(it) },
                        onNewOrder = { route = Route.NewOrder() },
                        onRefresh = { vm.refresh() }
                    )
                    Tab.More -> MoreScreen(
                        vm = vm,
                        data = data,
                        online = online,
                        username = username,
                        onLogout = { vm.logout() }
                    )
                }
                is Route.OrderDetail -> OrderDetailScreen(
                    vm = vm,
                    data = data,
                    orderId = current.id,
                    online = online,
                    onBack = { route = Route.Tabs },
                    onCustomer = { route = Route.CustomerDetail(it) }
                )
                is Route.CustomerDetail -> CustomerDetailScreen(
                    vm = vm,
                    data = data,
                    customerId = current.id,
                    online = online,
                    onBack = { route = Route.Tabs },
                    onOrder = { route = Route.OrderDetail(it) },
                    onNewOrder = { route = Route.NewOrder(current.id) }
                )
                is Route.NewOrder -> NewOrderScreen(
                    vm = vm,
                    data = data,
                    online = online,
                    existingCustomerId = current.customerId,
                    onBack = { route = Route.Tabs },
                    onCreated = { id -> route = Route.OrderDetail(id) }
                )
            }
        }
    }
}
