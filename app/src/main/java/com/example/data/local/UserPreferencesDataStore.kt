package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.IconBoxStyle
import com.example.data.model.UserAccount
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "swift_pay_prefs")

class UserPreferencesDataStore(private val context: Context) {

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val MOBILE_NUMBER = stringPreferencesKey("mobile_number")
        val UPI_ID = stringPreferencesKey("upi_id")
        val BANK_NAME = stringPreferencesKey("bank_name")
        val MASKED_ACCOUNT = stringPreferencesKey("masked_account")
        val BALANCE_PAISE = longPreferencesKey("balance_paise")
        val UPI_PIN = stringPreferencesKey("upi_pin")
        val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        val IS_DARK_THEME = booleanPreferencesKey("is_dark_theme")
        val ICON_BOX_STYLE = stringPreferencesKey("icon_box_style")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val SHOW_RECEIVE_DETAILS = booleanPreferencesKey("show_receive_details")
    }

    val userAccountFlow: Flow<UserAccount> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val styleName = prefs[Keys.ICON_BOX_STYLE] ?: IconBoxStyle.SOLID.name
            val iconStyle = runCatching { IconBoxStyle.valueOf(styleName) }
                .getOrDefault(IconBoxStyle.SOLID)
            UserAccount(
                userName = prefs[Keys.USER_NAME] ?: DEFAULT_USER_NAME,
                mobileNumber = prefs[Keys.MOBILE_NUMBER] ?: "",
                upiId = prefs[Keys.UPI_ID] ?: DEFAULT_UPI_ID,
                bankName = prefs[Keys.BANK_NAME] ?: "HDFC Bank",
                maskedAccountNumber = prefs[Keys.MASKED_ACCOUNT] ?: "•••• 4829",
                balancePaise = prefs[Keys.BALANCE_PAISE] ?: DEFAULT_BALANCE_PAISE,
                upiPin = prefs[Keys.UPI_PIN] ?: DEFAULT_PIN,
                isLoggedIn = prefs[Keys.IS_LOGGED_IN] ?: false,
                isDarkTheme = prefs[Keys.IS_DARK_THEME] ?: false,
                iconBoxStyle = iconStyle,
                soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                showReceiveDetails = prefs[Keys.SHOW_RECEIVE_DETAILS] ?: false
            )
        }

    suspend fun loginUser(
        userName: String,
        mobileNumber: String,
        upiId: String,
        bankName: String,
        maskedAccount: String
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = userName
            prefs[Keys.MOBILE_NUMBER] = mobileNumber
            prefs[Keys.UPI_ID] = upiId
            prefs[Keys.BANK_NAME] = bankName
            prefs[Keys.MASKED_ACCOUNT] = maskedAccount
            val currentBalance = prefs[Keys.BALANCE_PAISE]
            if (currentBalance == null || currentBalance < LOW_BALANCE_THRESHOLD_PAISE) {
                prefs[Keys.BALANCE_PAISE] = DEFAULT_BALANCE_PAISE
            }
            if (prefs[Keys.UPI_PIN] == null) {
                prefs[Keys.UPI_PIN] = DEFAULT_PIN
            }
            prefs[Keys.IS_LOGGED_IN] = true
        }
    }

    suspend fun updateUserName(newName: String) {
        val clean = newName.trim().ifBlank { DEFAULT_USER_NAME }
        val handlePrefix = clean.lowercase().filter { it.isLetterOrDigit() }.take(12).ifBlank { "upistudio" }
        context.dataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = clean
            prefs[Keys.UPI_ID] = "$handlePrefix@okhdfcbank"
        }
    }

    suspend fun updateBalance(newBalancePaise: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BALANCE_PAISE] = newBalancePaise.coerceAtLeast(0L)
        }
    }

    suspend fun updatePin(newPin: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.UPI_PIN] = newPin
        }
    }

    suspend fun setDarkTheme(isDark: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.IS_DARK_THEME] = isDark
        }
    }

    suspend fun setIconBoxStyle(style: IconBoxStyle) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ICON_BOX_STYLE] = style.name
        }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SOUND_ENABLED] = enabled
        }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.HAPTICS_ENABLED] = enabled
        }
    }

    suspend fun setShowReceiveDetails(show: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SHOW_RECEIVE_DETAILS] = show
        }
    }

    suspend fun resetWalletBalance() {
        context.dataStore.edit { prefs ->
            prefs[Keys.BALANCE_PAISE] = DEFAULT_BALANCE_PAISE
        }
    }

    suspend fun logout() {
        context.dataStore.edit { prefs ->
            prefs[Keys.IS_LOGGED_IN] = false
        }
    }

    companion object {
        const val DEFAULT_USER_NAME = "Upi studio"
        const val DEFAULT_UPI_ID = "upistudio@okhdfcbank"
        const val DEFAULT_BALANCE_PAISE = 10_000_000L // ₹1,00,000.00
        const val LOW_BALANCE_THRESHOLD_PAISE = 10_000L // ₹100.00
        const val DEFAULT_PIN = "1234"
    }
}
