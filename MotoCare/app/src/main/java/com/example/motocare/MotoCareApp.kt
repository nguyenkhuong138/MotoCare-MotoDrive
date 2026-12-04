package com.example.motocare

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.example.motocare.data.RemoteConfigRepo
import com.example.motocare.navigation.LocalNav
import com.example.motocare.navigation.Navigator
import com.example.motocare.navigation.Screen
import com.example.motocare.ui.screens.*

/** Gốc của app: chọn màn hình cần hiện theo Navigator */
@Composable
fun MotoCareApp() {
    val nav = remember { Navigator() }
    LaunchedEffect(Unit) { RemoteConfigRepo.init() }

    CompositionLocalProvider(LocalNav provides nav) {
        // Nút Back của điện thoại -> quay lại màn trước
        BackHandler(enabled = nav.canGoBack) { nav.back() }

        when (val s = nav.current) {
            Screen.Splash -> SplashScreen()
            Screen.Permission -> PermissionScreen()
            Screen.Login -> LoginScreen()
            Screen.Otp -> OtpScreen()
            Screen.Main -> MainScreen()
            Screen.IssueSelect -> IssueSelectScreen()
            Screen.ServiceSelect -> ServiceSelectScreen()
            Screen.BookingForm -> BookingFormScreen()
            Screen.Confirm -> ConfirmScreen()
            Screen.Searching -> SearchingScreen()
            Screen.NotFound -> NotFoundScreen()
            Screen.Tracking -> TrackingScreen()
            Screen.Quote -> QuoteScreen()
            Screen.Repairing -> RepairingScreen()
            Screen.Payment -> PaymentScreen()
            Screen.Rating -> RatingScreen()
            Screen.TechList -> TechListScreen()
            is Screen.TechProfile -> TechProfileScreen(s.techId)
            is Screen.Chat -> ChatScreen(s.techId)
            Screen.Notifications -> NotificationsScreen()
            Screen.Support -> SupportScreen()
            Screen.Terms -> TermsScreen()
            Screen.Addresses -> AddressesScreen()
        }
    }
}