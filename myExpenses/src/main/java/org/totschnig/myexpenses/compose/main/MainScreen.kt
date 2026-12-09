package org.totschnig.myexpenses.compose.main

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.annotation.IdRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContent
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.outlined.CropLandscape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Card
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.ThreePaneScaffoldDestinationItem
import androidx.compose.material3.adaptive.layout.ThreePaneScaffoldRole
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation.ThreePaneScaffoldNavigator
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.colorResource
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.totschnig.myexpenses.provider.TransactionProvider
import org.totschnig.myexpenses.provider.appendBooleanQueryParameter
import org.totschnig.myexpenses.provider.getStringIfExists
import org.totschnig.myexpenses.provider.getIntIfExists
import org.totschnig.myexpenses.provider.getLong
import org.totschnig.myexpenses.provider.KEY_PARENTID
import org.totschnig.myexpenses.provider.KEY_PLAN_EXECUTION
import org.totschnig.myexpenses.provider.KEY_TITLE
import org.totschnig.myexpenses.provider.KEY_ACCOUNT_LABEL
import org.totschnig.myexpenses.provider.KEY_AMOUNT
import org.totschnig.myexpenses.provider.KEY_CURRENCY
import org.totschnig.myexpenses.provider.KEY_TRANSFER_ACCOUNT
import org.totschnig.myexpenses.provider.isNull
import myiconpack.PaneSplit
import org.totschnig.myexpenses.R
import org.totschnig.myexpenses.activity.HELP_VARIANT_ACCOUNTS
import org.totschnig.myexpenses.activity.HELP_VARIANT_BALANCE_SHEET
import org.totschnig.myexpenses.activity.HELP_VARIANT_PORTFOLIO
import org.totschnig.myexpenses.activity.HELP_VARIANT_TRANSACTIONS
import org.totschnig.myexpenses.activity.StartScreen
import org.totschnig.myexpenses.compose.ArthvexaBrandMark
import org.totschnig.myexpenses.compose.TEST_TAG_NAV_ACCOUNTS
import org.totschnig.myexpenses.compose.LocalCurrencyFormatter
import org.totschnig.myexpenses.util.convAmount
import org.totschnig.myexpenses.compose.TEST_TAG_NAV_OVERFLOW
import org.totschnig.myexpenses.compose.TEST_TAG_NAV_TRANSACTIONS
import org.totschnig.myexpenses.compose.accounts.AccountEventHandler
import org.totschnig.myexpenses.compose.accounts.AccountsScreen
import org.totschnig.myexpenses.compose.conditional
import org.totschnig.myexpenses.compose.isPhone
import org.totschnig.myexpenses.compose.isTablet
import org.totschnig.myexpenses.compose.transactions.Action
import org.totschnig.myexpenses.compose.transactions.TransactionScreen
import org.totschnig.myexpenses.dialog.MenuItem
import org.totschnig.myexpenses.model.AccountFlag
import org.totschnig.myexpenses.model.AccountGrouping
import org.totschnig.myexpenses.model.AccountGroupingKey
import org.totschnig.myexpenses.model.CommodityType
import org.totschnig.myexpenses.model.ContribFeature
import org.totschnig.myexpenses.model.CurrencyUnit
import org.totschnig.myexpenses.model.Grouping
import org.totschnig.myexpenses.model.sort.TransactionSort
import org.totschnig.myexpenses.preference.PreferenceState
import org.totschnig.myexpenses.viewmodel.AccountsScreenTab
import org.totschnig.myexpenses.viewmodel.MyExpensesV2ViewModel
import org.totschnig.myexpenses.viewmodel.MyExpensesV2ViewModel.AccountPanelState
import org.totschnig.myexpenses.viewmodel.data.FullAccount
import org.totschnig.myexpenses.viewmodel.data.PageAccount
import org.totschnig.myexpenses.viewmodel.data.TradeIntent

sealed class Screen(
    val icon: ImageVector,
    @param:StringRes val resourceId: Int,
    val paneRole: ThreePaneScaffoldRole,
    val testTag: String,
) {
    object Accounts : Screen(
        icon = Icons.Default.AccountBalance,
        resourceId = R.string.accounts,
        paneRole = ListDetailPaneScaffoldRole.List,
        testTag = TEST_TAG_NAV_ACCOUNTS
    )

    object Transactions : Screen(
        icon = Icons.AutoMirrored.Default.ReceiptLong,
        resourceId = R.string.import_select_transactions,
        paneRole = ListDetailPaneScaffoldRole.Detail,
        testTag = TEST_TAG_NAV_TRANSACTIONS
    )
}

sealed class AppEvent {
    object CreateAccount : AppEvent()
    object CreatePortfolio : AppEvent()
    data class CreateTransaction(
        val action: Action,
        val transferEnabled: Boolean = true,
    ) : AppEvent()

    data class SetAccountGrouping(val newGrouping: AccountGrouping<*>) : AppEvent()
    data class SetTransactionGrouping(val grouping: Grouping) : AppEvent()
    data class SetTransactionSort(val transactionSort: TransactionSort) : AppEvent()
    object PrintBalanceSheet : AppEvent()
    data class ContextMenuItemClicked(@param:IdRes val itemId: Int) : AppEvent()
    data class MenuItemClicked(@param:IdRes val itemId: Int, val tag: Any? = null) : AppEvent()
    object Sort : AppEvent()
    data class CopyToClipBoard(val text: String) : AppEvent()
    object ToggleNavigation : AppEvent()
    data class SaveTrade(val intent: TradeIntent) : AppEvent()
    data class ShowUpgrade(val feature: ContribFeature) : AppEvent()
}

interface AppEventHandler {
    operator fun invoke(event: AppEvent)
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
suspend fun ThreePaneScaffoldNavigator<*>.navigateToRoot(pane: ThreePaneScaffoldRole) {
    if (currentDestination?.pane == pane) return
    if (canNavigateBack()) {
        navigateBack()
    } else {
        navigateTo(pane)
    }
}


@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun MainScreenAdaptive(
    viewModel: MyExpensesV2ViewModel,
    accounts: List<FullAccount>,
    allCurrencies: List<CurrencyUnit>,
    availableFilters: List<AccountGroupingKey>,
    selectedAccountId: Long,
    onAppEvent: AppEventHandler,
    onAccountEvent: AccountEventHandler,
    onPrepareContextMenuItem: (itemId: Int) -> Boolean,
    onPrepareMenuItem: (itemId: Int) -> Boolean,
    flags: List<AccountFlag> = emptyList(),
    bankIcon: (@Composable (Modifier, Long) -> Unit)? = null,
    adView: @Composable (MutableState<Boolean>) -> Unit,
    isNavigationVisible: Boolean,
    isCurrencyUsed: suspend (String) -> Boolean = { false },
    onCreateAsset: suspend (code: String, symbol: String, fractionDigits: Int, label: String?, commodityType: CommodityType) -> CurrencyUnit? = { _, _, _, _, _ -> null },
    pageContent: @Composable (pageAccount: PageAccount, isCurrent: Boolean) -> Unit,
) {

    LaunchedEffect(Unit) {
        viewModel.setStartFilter()
    }

    val scope = rememberCoroutineScope()

    val forcedAccountPanelLoadingState = viewModel.accountPanelState.statefulFlow
        .collectAsState(PreferenceState.Loading).value

    val preferredNavModeLoadingState = viewModel.navigationMode.statefulFlow
        .collectAsState(PreferenceState.Loading).value

    val accountGroupingLoadingState = viewModel.accountGrouping.statefulFlow
        .collectAsState(PreferenceState.Loading).value

    val mainMenuLoadingState = viewModel.mainMenuAccessor.statefulFlow
        .collectAsState(PreferenceState.Loading).value

    if (forcedAccountPanelLoadingState !is PreferenceState.Loaded ||
        preferredNavModeLoadingState !is PreferenceState.Loaded ||
        accountGroupingLoadingState !is PreferenceState.Loaded ||
        mainMenuLoadingState !is PreferenceState.Loaded
    ) return

    val forcedAccountPanelState = forcedAccountPanelLoadingState.value
    val preferredNavMode = preferredNavModeLoadingState.value.validate(isTablet)
    val accountGrouping = accountGroupingLoadingState.value

    val adaptiveInfo = currentWindowAdaptiveInfoV2()

    val defaultDirective = calculatePaneScaffoldDirective(adaptiveInfo)
    val defaultIs2Pane = defaultDirective.maxHorizontalPartitions > 1

    val navigator = rememberListDetailPaneScaffoldNavigator<FullAccount>(
        scaffoldDirective = defaultDirective.run {
            copy(
                horizontalPartitionSpacerSize = 12.dp,
                maxHorizontalPartitions = when (forcedAccountPanelState) {
                    AccountPanelState.EXPANDED -> 2
                    AccountPanelState.COLLAPSED -> 1
                    AccountPanelState.DEFAULT -> maxHorizontalPartitions
                },
            )
        },
        initialDestinationHistory = listOf(
            ThreePaneScaffoldDestinationItem(
                pane = when (viewModel.startScreen) {
                    StartScreen.Accounts, StartScreen.BalanceSheet -> ListDetailPaneScaffoldRole.List
                    else -> ListDetailPaneScaffoldRole.Detail
                }
            )
        ),
        isDestinationHistoryAware = false
    )

    val intentEvents by viewModel.intentEvents.collectAsStateWithLifecycle(null)

    LaunchedEffect(intentEvents) {
        if (intentEvents != null) {
            navigator.navigateToRoot(ListDetailPaneScaffoldRole.Detail)
        }
    }

    val menuConfig = mainMenuLoadingState.value

    val is2Pane = navigator.scaffoldDirective.maxHorizontalPartitions > 1
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    var showHome by rememberSaveable { mutableStateOf(!is2Pane && viewModel.startScreen == StartScreen.Home) }
    var showInsights by rememberSaveable { mutableStateOf(false) }
    var accountOverviewExpanded by rememberSaveable {
        mutableStateOf(false)
    }
    var monthlyActivityExpanded by rememberSaveable {
        mutableStateOf(false)
    }
    var showBottomSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState()

    val calculatedLayoutType = NavigationSuiteScaffoldDefaults.navigationSuiteType(adaptiveInfo)
    val layoutType = when (preferredNavMode) {
        MenuItem.NavigationMode.DEFAULT -> calculatedLayoutType // should not happen
        MenuItem.NavigationMode.FIXED_BOTTOM -> calculatedLayoutType // which is either ShortNavigationBarCompact or ShortNavigationBarMedium for phone
        MenuItem.NavigationMode.TOGGLEABLE_RAIL -> if (isNavigationVisible) NavigationSuiteType.NavigationRail else NavigationSuiteType.None
        MenuItem.NavigationMode.ALWAYS_RAIL -> NavigationSuiteType.WideNavigationRailCollapsed
        MenuItem.NavigationMode.ADAPTIVE -> if (isLandscape) {
            NavigationSuiteType.WideNavigationRailCollapsed
        } else {
            NavigationSuiteType.ShortNavigationBarMedium
        }
    }

    val isRail = layoutType.isRail()
    val context = LocalContext.current
    val isAdLoaded = remember { mutableStateOf(false) }
    val fontScale = LocalDensity.current.fontScale

    val splitMenu = isPhone && (
            layoutType.isBar() ||
                    isLandscape ||
                    (isRail && fontScale >= 1.3f && isAdLoaded.value)
            )

    val maxQuickItems = if (
        (layoutType == NavigationSuiteType.ShortNavigationBarMedium) || isRail) 2 else 1

    val quickItems = menuConfig.take(maxQuickItems)
    val overflowItems = menuConfig.drop(maxQuickItems)

    val isWebUiActive by viewModel.isWebUiActive.collectAsState(false)

    fun MenuItem.onMenuItemClicked() {
        val tag = when (this) {
            MenuItem.WebUI -> !isWebUiActive
            MenuItem.Help -> when (navigator.currentDestination?.pane) {
                ListDetailPaneScaffoldRole.List -> if (viewModel.currentAccountsTab.value == AccountsScreenTab.BALANCE_SHEET) HELP_VARIANT_BALANCE_SHEET else HELP_VARIANT_ACCOUNTS
                ListDetailPaneScaffoldRole.Detail -> if ((viewModel.accountList.value.find { it.id == selectedAccountId } as? FullAccount)?.isPortfolio == true) HELP_VARIANT_PORTFOLIO else HELP_VARIANT_TRANSACTIONS
                else -> null
            }

            else -> null
        }
        onAppEvent(
            AppEvent.MenuItemClicked(id, tag)
        )
    }

    @Composable
    fun NavigationItem(label: String, selected: Boolean = false) {
        val railOnPhonePortrait = isPhone && !isLandscape && isRail
        Text(
            label,
            modifier = Modifier.conditional(railOnPhonePortrait) {
                widthIn(max = 72.dp)
            },
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = if (railOnPhonePortrait) 2 else 1
        )
    }

    val toggleableRail = preferredNavMode == MenuItem.NavigationMode.TOGGLEABLE_RAIL

    val canTogglePane = adaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(
        WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        adView(isAdLoaded)
        NavigationSuiteScaffold(
            layoutType = layoutType,
            navigationSuiteItems = {
                if (canTogglePane) {
                    item(
                        icon = {
                            Icon(
                                imageVector = if (is2Pane) Icons.Outlined.CropLandscape else PaneSplit,
                                contentDescription = stringResource(
                                        if (is2Pane) R.string.single_pane_view else R.string.split_pane_view
                                    )
                            )
                        },
                        selected = false,
                        onClick = {
                            scope.launch {
                                viewModel.accountPanelState.set(
                                    when {
                                        is2Pane && defaultIs2Pane -> AccountPanelState.COLLAPSED
                                        !is2Pane && !defaultIs2Pane -> AccountPanelState.EXPANDED
                                        else -> AccountPanelState.DEFAULT
                                    }
                                )
                            }
                        },
                        label = {},
                        alwaysShowLabel = false
                    )
                }
                if (toggleableRail && isNavigationVisible) {
                    item(
                        icon = {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = stringResource(R.string.drawer_close)
                            )
                        },
                        selected = false,
                        onClick = { onAppEvent(AppEvent.ToggleNavigation) }, // The IconButton handles the click
                        label = null, // Optional, can be null
                        alwaysShowLabel = false,
                    )
                }
                if (!is2Pane) {
                    item(
                        selected = showHome,
                        onClick = { showHome = true; showInsights = false },
                        icon = { Icon(Icons.Default.Home, contentDescription = null) },
                        label = { NavigationItem("Home", showHome) },
                    )
                    listOfNotNull(
                        Screen.Accounts,
                        Screen.Transactions.takeIf { accounts.isNotEmpty() }
                    ).forEach { screen ->
                        item(
                            selected = !showHome && !showInsights && navigator.currentDestination?.pane == screen.paneRole,
                            onClick = {
                                showHome = false
                                showInsights = false
                                scope.launch {
                                    navigator.navigateToRoot(screen.paneRole)
                                }
                            },
                            icon = { Icon(screen.icon, contentDescription = null) },
                            label = {
                                NavigationItem(stringResource(screen.resourceId), !showHome && !showInsights && navigator.currentDestination?.pane == screen.paneRole)
                            },
                            modifier = Modifier.testTag(screen.testTag)
                        )
                    }
                }

                if (!is2Pane) {
                    item(
                        selected = showInsights,
                        onClick = { showInsights = true; showHome = false },
                        icon = { Icon(Icons.Default.Insights, contentDescription = null) },
                        label = { NavigationItem("Insights", showInsights) },
                    )
                }

                // Keep all configured actions, including Templates, in More on phones.
                // Wider layouts retain their existing configurable menu entries.
                (if (splitMenu) emptyList<MenuItem>() else menuConfig).forEach {
                    item(
                        selected = if (it == MenuItem.WebUI) isWebUiActive else false,
                        onClick = {
                            it.onMenuItemClicked()
                        },
                        icon = { Icon(it.painter, null) },
                        label = {
                            NavigationItem(it.getLabel(context), it == MenuItem.WebUI && isWebUiActive)
                        },
                        modifier = Modifier.testTag(it.testTag)
                    )
                }
                if (splitMenu) {

                    if (menuConfig.isNotEmpty()) {
                        item(
                            selected = showBottomSheet,
                            onClick = { showBottomSheet = true },
                            icon = { Icon(Icons.Default.MoreHoriz, null) },
                            label = {
                                NavigationItem(stringResource(com.android.setupwizardlib.R.string.suw_more_button_label), showBottomSheet)
                            },
                            modifier = Modifier.testTag(TEST_TAG_NAV_OVERFLOW)
                        )
                    }
                }
            }
        ) {

            BackHandler(enabled = !is2Pane && navigator.canNavigateBack()) {
                scope.launch {
                    navigator.navigateBack()
                }
            }

            val customInsets = with(ScaffoldDefaults.contentWindowInsets) {
                if (layoutType.isBar()) only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top) else this
            }


            val navigationIcon =
                if (toggleableRail && !isNavigationVisible) {
                    @Composable
                    {
                        IconButton(onClick = { onAppEvent(AppEvent.ToggleNavigation) }) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = stringResource(R.string.drawer_open)
                            )
                        }
                    }
                } else {
                    {}
                }

            if (showInsights && !is2Pane) {
                ArthvexaInsightsScreen(accounts = accounts)
            } else if (showHome && !is2Pane) {
                KKHomeDashboard(
                    accounts = accounts,
                    accountOverviewExpanded = accountOverviewExpanded,
                    monthlyActivityExpanded = monthlyActivityExpanded,
                    onMonthlyActivityExpandedChange = {
                        monthlyActivityExpanded = it
                    },
                    onAccountOverviewExpandedChange = {
                        accountOverviewExpanded = it
                    },
                    onAccounts = {
                        showHome = false
                        showInsights = false
                        scope.launch { navigator.navigateToRoot(ListDetailPaneScaffoldRole.List) }
                    },
                    onTransactions = {
                        showHome = false
                        showInsights = false
                        scope.launch { navigator.navigateToRoot(ListDetailPaneScaffoldRole.Detail) }
                    },
                    onInsights = {
                        showHome = false
                        showInsights = true
                    },
                    onTemplates = {
                        context.startActivity(android.content.Intent(context, org.totschnig.myexpenses.activity.ManageTemplates::class.java).apply {
                            putExtra(org.totschnig.myexpenses.activity.ManageTemplates.EXTRA_REVIEW_BEFORE_SAVE, true)
                        })
                    },
                    onQuickTransaction = { action ->
                        onAppEvent(AppEvent.CreateTransaction(action))
                    },
                )
            } else ListDetailPaneScaffold(
                directive = navigator.scaffoldDirective,
                value = navigator.scaffoldValue,
                listPane = {
                    PaneSurface(
                        isRail = isRail,
                        extraPadding = !is2Pane
                    ) {
                        AnimatedPane {
                            AccountsScreen(
                                containerColor = Color.Transparent,
                                navigationIcon = navigationIcon,
                                accounts = accounts,
                                accountGrouping = accountGrouping,
                                selectedAccountId = selectedAccountId,
                                viewModel = viewModel,
                                onEvent = onAppEvent,
                                onAccountEvent = onAccountEvent,
                                flags = flags,
                                bankIcon = bankIcon,
                                windowInsets = with(customInsets) {
                                    if (is2Pane) only(WindowInsetsSides.Vertical + WindowInsetsSides.Start) else this
                                }
                            ) {
                                scope.launch {
                                    navigator.navigateTo(ListDetailPaneScaffoldRole.Detail)
                                }
                            }
                        }
                    }
                },
                detailPane = {

                    PaneSurface(
                        isRail = isRail,
                        extraPadding = true
                    ) {
                        AnimatedPane {

                            TransactionScreen(
                                containerColor = Color.Transparent,
                                availableFilters = availableFilters,
                                selectedAccountId = selectedAccountId,
                                accounts = accounts,
                                viewModel = viewModel,
                                onEvent = onAppEvent,
                                onAccountEvent = onAccountEvent,
                                onPrepareContextMenuItem = onPrepareContextMenuItem,
                                onPrepareMenuItem = onPrepareMenuItem,
                                pageContent = pageContent,
                                bankIcon = bankIcon,
                                allCurrencies = allCurrencies,
                                isCurrencyUsed = isCurrencyUsed,
                                onCreateAsset = onCreateAsset,
                                visibleActionItems = when {
                                    adaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(
                                        WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND
                                    ) -> if (is2Pane) 4 else 6

                                    adaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(
                                        WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND
                                    ) && !is2Pane -> 4

                                    else -> when {
                                        fontScale > 1.5f -> 0
                                        fontScale > 1.1f -> if (toggleableRail) 0 else 1
                                        else -> if (toggleableRail) 1 else 2
                                    }
                                },
                                windowInsets = with(customInsets) {
                                    if (is2Pane) only(WindowInsetsSides.Vertical + WindowInsetsSides.End) else this
                                },
                                isFramed = isRail,
                                navigationIcon = navigationIcon,
                            )
                        }
                    }
                }
            )
        }
    }

    if (showBottomSheet) {
        ModalBottomSheet(
            onDismissRequest = { showBottomSheet = false },
            sheetState = sheetState,
            contentWindowInsets = { WindowInsets.navigationBars },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(com.android.setupwizardlib.R.string.suw_more_button_label), style = MaterialTheme.typography.titleLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                menuConfig
                    .forEach {
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                            ListItem(
                                colors = androidx.compose.material3.ListItemDefaults.colors(containerColor = Color.Transparent, leadingIconColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .testTag(it.testTag)
                                    .clickable {
                                        showBottomSheet = false
                                        it.onMenuItemClicked()
                                    },
                                headlineContent = { Text(it.getLabel(LocalContext.current), style = MaterialTheme.typography.titleMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)) },
                                leadingContent = {
                                    Icon(
                                        if (it == MenuItem.WebUI) {
                                            rememberVectorPainter(
                                                if (isWebUiActive) Icons.Filled.CheckBox
                                                else Icons.Filled.CheckBoxOutlineBlank
                                            )
                                        } else it.painter,
                                        contentDescription = null
                                    )
                                },
                            )
                        }
                    }
            }
        }
    }
}

private fun NavigationSuiteType.isBar(): Boolean {
    return this == NavigationSuiteType.NavigationBar ||
            this == NavigationSuiteType.ShortNavigationBarMedium ||
            this == NavigationSuiteType.ShortNavigationBarCompact
}

private fun NavigationSuiteType.isRail(): Boolean {
    return this == NavigationSuiteType.NavigationRail ||
            this == NavigationSuiteType.WideNavigationRailCollapsed ||
            this == NavigationSuiteType.WideNavigationRailExpanded
}


@Composable
private fun PaneSurface(
    isRail: Boolean,
    extraPadding: Boolean = false,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier
            .conditional(isRail) {
                conditional(extraPadding) { padding(end = 8.dp) }
                    .windowInsetsPadding(WindowInsets.safeContent.only(WindowInsetsSides.Vertical))
            },
        shape = if (isRail) RoundedCornerShape(24.dp) else RectangleShape,
        border = if (isRail) {
            BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )
        } else null,
        content = content
    )
}
/** KK Expenses home: read-only, using the existing account state and currency formatter. */
@Composable
private fun KKHomeDashboard(
    accounts: List<FullAccount>,
    accountOverviewExpanded: Boolean,
    monthlyActivityExpanded: Boolean,
    onMonthlyActivityExpandedChange: (Boolean) -> Unit,
    onAccountOverviewExpandedChange: (Boolean) -> Unit,
    onAccounts: () -> Unit,
    onTransactions: () -> Unit,
    onInsights: () -> Unit,
    onTemplates: () -> Unit,
    onQuickTransaction: (Action) -> Unit,
) {
    val formatter = LocalCurrencyFormatter.current

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ArthvexaBrandMark()
        Text("Your Finances. In Focus.", color = MaterialTheme.colorScheme.onSurfaceVariant)

        Text("Quick entry", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { onQuickTransaction(Action.Expense) },
                modifier = Modifier.weight(1f),
                enabled = accounts.isNotEmpty(),
            ) { Text("Expense") }
            OutlinedButton(
                onClick = { onQuickTransaction(Action.Income) },
                modifier = Modifier.weight(1f),
                enabled = accounts.isNotEmpty(),
            ) { Text("Income") }
            OutlinedButton(
                onClick = { onQuickTransaction(Action.Transfer) },
                modifier = Modifier.weight(1f),
                enabled = accounts.size > 1,
            ) { Text("Transfer") }
        }
        OutlinedButton(onClick = onTemplates, modifier = Modifier.fillMaxWidth()) { Text("Templates & scheduled payments") }
        UpcomingPlanSummary(accounts, onTemplates)
        if (accounts.size == 1) {
            Text(
                "Add a second account to enable transfers.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text("Quick access", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onTransactions, modifier = Modifier.weight(1f)) {
                Text("Transactions")
            }
            OutlinedButton(onClick = onAccounts, modifier = Modifier.weight(1f)) {
                Text("Accounts")
            }
        }


        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    Text(
                        "Account overview",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = {
                            onAccountOverviewExpandedChange(
                                !accountOverviewExpanded
                            )
                        }
                    ) {
                        Icon(
                            imageVector = if (accountOverviewExpanded) {
                                Icons.Filled.ExpandLess
                            } else {
                                Icons.Filled.ExpandMore
                            },
                            contentDescription = if (accountOverviewExpanded) {
                                "Collapse account overview"
                            } else {
                                "Expand account overview"
                            },
                        )
                    }
                }
                Text(
                    if (accounts.size == 1) "1 account" else "${accounts.size} accounts",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (accounts.isEmpty()) {
                    Text("No accounts yet. Create your first account to begin tracking.")
                } else if (accountOverviewExpanded) {
accounts.forEach { account ->
                    val accessibleSummary = buildString {
                        append(account.label)
                        append(". Balance ")
                        append(
                            formatter.convAmount(
                                account.currentBalance,
                                account.currencyUnit
                            )
                        )
                        append(". Income ")
                        append(
                            formatter.convAmount(
                                account.sumIncome,
                                account.currencyUnit
                            )
                        )
                        append(". Expenses ")
                        append(
                            formatter.convAmount(
                                account.sumExpense,
                                account.currencyUnit
                            )
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clearAndSetSemantics {
                                contentDescription = accessibleSummary
                            },
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(
                                horizontal = 14.dp,
                                vertical = 10.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    account.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1.2f),
                                    maxLines = 2,
                                    softWrap = true,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    formatter.convAmount(
                                        account.currentBalance,
                                        account.currencyUnit
                                    ),
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.titleMedium,
                                    textAlign = TextAlign.End,
                                    softWrap = true,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        "Income",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        formatter.convAmount(
                                            account.sumIncome,
                                            account.currencyUnit
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        softWrap = true,
                                    )
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        "Expenses",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        formatter.convAmount(
                                            account.sumExpense,
                                            account.currencyUnit
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        softWrap = true,
                                    )
                                }
                            }
                        }
                    }
                }
                 }
                }
                if (accountOverviewExpanded) {
                    Text(
                        "Income and expenses reflect the existing account summary, not a new monthly calculation. Currencies remain separate.",
                        modifier = Modifier.padding(
                            start = 8.dp,
                            end = 8.dp,
                            bottom = 4.dp
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

        KKMonthlyActivity(
            accounts = accounts,
            expanded = monthlyActivityExpanded,
            onExpandedChange = onMonthlyActivityExpandedChange
        )
        OutlinedButton(onClick = onInsights, modifier = Modifier.fillMaxWidth()) {
            Text("Explore detailed insights")
        }

    }
}


private data class UpcomingPlanRow(
    val id: Long, val title: String, val account: String, val currency: String,
    val amount: Long, val automatic: Boolean, val date: String?, val timestamp: Long?, val transfer: Boolean, val overdueDate: String?, val overdueCount: Int,
)

@Composable
private fun UpcomingPlanSummary(accounts: List<FullAccount>, onTemplates: () -> Unit) {
    val context = LocalContext.current
    val formatter = LocalCurrencyFormatter.current
    var rows by remember { mutableStateOf<List<UpcomingPlanRow>?>(null) }
    var unavailable by remember { mutableStateOf(false) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    var refresh by remember { mutableStateOf(0) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, context) {
        val changes = object : android.database.ContentObserver(android.os.Handler(android.os.Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { refresh++ }
        }
        val resolver = context.contentResolver
        resolver.registerContentObserver(TransactionProvider.PLAN_INSTANCE_STATUS_URI, true, changes)
        resolver.registerContentObserver(TransactionProvider.TEMPLATES_URI, true, changes)
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh++
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); resolver.unregisterContentObserver(changes) }
    }
    LaunchedEffect(context, refresh) {
        unavailable = false
        rows = null
        try {
            rows = withContext(Dispatchers.IO) {
                val uri = TransactionProvider.TEMPLATES_URI.buildUpon()
                    .appendBooleanQueryParameter(TransactionProvider.QUERY_PARAMETER_WITH_PLAN_INFO)
                    .build()
                context.contentResolver.query(uri, null, "$KEY_PARENTID IS NULL", null, KEY_TITLE)?.use { cursor ->
                    buildList {
                        while (cursor.moveToNext()) {
                            val date = cursor.getStringIfExists("arthvexa_next_occurrence")
                            val timestamp = cursor.getStringIfExists("arthvexa_next_occurrence_millis")?.toLongOrNull()
                            val overdueDate = cursor.getStringIfExists("arthvexa_overdue_date")
                            if (timestamp == null && overdueDate == null) continue
                            val execution = cursor.getIntIfExists(KEY_PLAN_EXECUTION) ?: continue
                            add(UpcomingPlanRow(
                                cursor.getLong(org.totschnig.myexpenses.provider.KEY_ROWID),
                                cursor.getStringIfExists(KEY_TITLE).orEmpty(),
                                cursor.getStringIfExists(KEY_ACCOUNT_LABEL).orEmpty(),
                                cursor.getStringIfExists(KEY_CURRENCY).orEmpty(),
                                cursor.getLong(KEY_AMOUNT), execution > 0, date, timestamp, !cursor.isNull(KEY_TRANSFER_ACCOUNT), cursor.getStringIfExists("arthvexa_overdue_date"), cursor.getStringIfExists("arthvexa_overdue_count")?.toIntOrNull() ?: 0,
                            ))
                        }
                    }.sortedBy { it.timestamp ?: Long.MAX_VALUE }
                } ?: emptyList()
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            unavailable = true
        }
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth().then(Modifier.clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { expanded = !expanded }), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Upcoming payments", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
                Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = if (expanded) "Collapse upcoming payments" else "Expand upcoming payments")
            }
            val plans = rows
            val today = java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }
            val tomorrow = (today.clone() as java.util.Calendar).apply { add(java.util.Calendar.DAY_OF_YEAR, 1) }.timeInMillis
            when {
                unavailable -> Text("Calendar information unavailable.")
                plans == null -> Text("Loading calendar occurrences…")
                plans.isEmpty() -> Text("No upcoming calendar occurrences available.")
                else -> {
                    Text("${plans.size} ${if (plans.size == 1) "plan" else "plans"} · Next dates from today", style = MaterialTheme.typography.bodySmall)
                    val overdue = plans.count { it.overdueDate != null }
                    if (overdue > 0) Text("$overdue overdue ${if (overdue == 1) "plan" else "plans"} · ${plans.sumOf { it.overdueCount }} ${if (plans.sumOf { it.overdueCount } == 1) "occurrence" else "occurrences"}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)
                    val dueToday = plans.count { it.timestamp?.let { stamp -> stamp >= today.timeInMillis && stamp < tomorrow } == true }
                    if (dueToday > 0) Text("$dueToday due today", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    if (expanded) plans.sortedWith(compareBy<UpcomingPlanRow> { it.overdueDate == null }.thenBy { it.timestamp ?: Long.MAX_VALUE }).take(3).forEachIndexed { index, plan ->
                        if (index > 0) androidx.compose.material3.HorizontalDivider(Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        val currency = accounts.firstOrNull { it.currencyUnit.code == plan.currency }?.currencyUnit
                        Row(Modifier.fillMaxWidth().clickable {
                            context.startActivity(android.content.Intent(context, org.totschnig.myexpenses.activity.ManageTemplates::class.java).apply {
                                putExtra(android.provider.CalendarContract.Events.CUSTOM_APP_URI, "content://arthvexa/templates/${plan.id}")
                                putExtra(org.totschnig.myexpenses.activity.ManageTemplates.EXTRA_REVIEW_BEFORE_SAVE, true)
                            })
                        }, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = androidx.compose.ui.Alignment.Top) {
                            Column(Modifier.weight(1f)) {
                                Text(plan.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
                                Text(plan.account, style = MaterialTheme.typography.bodySmall)
                                Text(plan.date?.let { "Occurrence: $it" } ?: "No upcoming occurrence", style = MaterialTheme.typography.bodySmall)
                                plan.overdueDate?.let { Text("${plan.overdueCount} overdue · since $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
                                if (plan.timestamp?.let { stamp -> stamp >= today.timeInMillis && stamp < tomorrow } == true) Text("Due today", style = MaterialTheme.typography.bodySmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = MaterialTheme.colorScheme.primary)
                                Text(if (plan.automatic) "Automatic execution" else "Manual · calendar action", color = if (plan.automatic) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            }
                            if (currency != null) Text((if (plan.transfer) "Transfer · " else "") + formatter.convAmount(plan.amount, currency), color = if (plan.transfer) MaterialTheme.colorScheme.onSurface else colorResource(if (plan.amount < 0) R.color.arthvexa_template_expense else R.color.arthvexa_template_income))
                        }
                    }
                    if (expanded && plans.size > 3) Text("Showing 3 of ${plans.size} plans", style = MaterialTheme.typography.bodySmall)
                    if (expanded) Text("Tap a plan to open its calendar. Totals exclude transfers.", style = MaterialTheme.typography.bodySmall)
                    if (expanded && overdue > 0) Text("Manual overdue: last 31 days. Estimates use current template amounts.", style = MaterialTheme.typography.bodySmall)
                    plans.filterNot { it.transfer }.groupBy { it.currency }.forEach { (code, group) ->
                        val currency = accounts.firstOrNull { it.currencyUnit.code == code }?.currencyUnit
                        if (currency != null) {
                            val overdueExpenses = group.filter { it.amount < 0 }.sumOf { it.amount * it.overdueCount.toLong() }
                            val overdueIncome = group.filter { it.amount > 0 }.sumOf { it.amount * it.overdueCount.toLong() }
                            if (overdueExpenses != 0L) Text("$code · Estimated overdue expenses: ${formatter.convAmount(overdueExpenses, currency)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                            if (overdueIncome != 0L) Text("$code · Estimated overdue inflows: ${formatter.convAmount(overdueIncome, currency)}", style = MaterialTheme.typography.bodySmall)
                            val expenses = group.filter { it.timestamp != null && it.amount < 0 }.sumOf { it.amount }
                            val income = group.filter { it.timestamp != null && it.amount > 0 }.sumOf { it.amount }
                            Text("$code · Next scheduled expenses: ${formatter.convAmount(expenses, currency)}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = colorResource(R.color.arthvexa_template_expense))
                            if (income != 0L) Text("$code · Next scheduled inflows: ${formatter.convAmount(income, currency)}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            if (expanded) OutlinedButton(onClick = onTemplates, modifier = Modifier.fillMaxWidth()) { Text("View all plans") }
        }
    }
}
