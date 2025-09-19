package com.ieeeconcordia.quickinv.repositories.digikey

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.http.X509TrustManagerExtensions
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import com.ieeeconcordia.quickinv.BuildConfig
import com.ieeeconcordia.quickinv.repositories.ExternalComponentRepository
import com.ieeeconcordia.quickinv.repositories.digikey.models.ProductDetails
import com.ieeeconcordia.quickinv.services.database.models.Component
import com.ieeeconcordia.quickinv.services.database.models.Media
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.url
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.network.tls.TLSConfigBuilder
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.sync.Mutex
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import net.openid.appauth.AppAuthConfiguration
import net.openid.appauth.AuthState
import net.openid.appauth.AuthorizationException
import net.openid.appauth.AuthorizationRequest
import net.openid.appauth.AuthorizationResponse
import net.openid.appauth.AuthorizationService
import net.openid.appauth.AuthorizationServiceConfiguration
import net.openid.appauth.ResponseTypeValues
import net.openid.appauth.TokenResponse
import net.openid.appauth.browser.BrowserAllowList
import net.openid.appauth.browser.VersionedBrowserMatcher
import javax.net.ssl.X509TrustManager

/**
 * A component repository that uses Digikey's API to get components. This class should be treated as a context-dependent
 * service, meaning that it should be created & destroyed with the context that it's used in.
 * @param context The context to use.
 */
class DigikeyComponentRepository(context: Context) : ExternalComponentRepository(context) {

    override val isReady: Boolean
        get() = authService != null && authState?.isAuthorized ?: false

    /**
     * Custom trust manager that works around the checking of the certificate chain.
     * See: [StackOverflow](https://stackoverflow.com/questions/69871695/ktor-socket-client-to-self-signed-server-domain-specific-configurations-require)
     * Should really just be used for Digikey.
     * To be honest, I don't know what I'm doing here. I just copied the code from the StackOverflow answer.
     * @param config The TLS config builder to use.
     * @constructor Creates a new custom trust manager.
     * @see X509TrustManager
     * @see TLSConfigBuilder
     * @see X509TrustManagerExtensions
     */
    @SuppressLint("CustomX509TrustManager")
    private class CustomTrustManager(private val config: TLSConfigBuilder) : X509TrustManager {
        private val delegate = config.build().trustManager
        private val extensions = X509TrustManagerExtensions(delegate)

        override fun checkClientTrusted(
            chain: Array<out java.security.cert.X509Certificate>?, authType: String?
        ) {
            delegate.checkClientTrusted(chain, authType)
        }

        override fun checkServerTrusted(
            chain: Array<out java.security.cert.X509Certificate>?, authType: String?
        ) {
            extensions.checkServerTrusted(chain, authType, config.serverName)
        }

        override fun getAcceptedIssuers(): Array<java.security.cert.X509Certificate> =
            delegate.acceptedIssuers ?: emptyArray()
    }

    companion object {
        private const val TAG = "DGKComponentRepository"

        private const val AUTHORIZATION_ENDPOINT: String = BuildConfig.DIGIKEY_AUTHORIZATION_ENDPOINT
        private const val TOKEN_ENDPOINT: String = BuildConfig.DIGIKEY_TOKEN_ENDPOINT
        private const val CLIENT_ID: String = BuildConfig.DIGIKEY_CLIENT_ID
        private const val CLIENT_SECRET: String = BuildConfig.DIGIKEY_CLIENT_SECRET
        private const val REDIRECT_URI: String = BuildConfig.DIGIKEY_REDIRECT_URI

        private const val DIGIKEY_API_DOMAIN: String = BuildConfig.DIGIKEY_API_DOMAIN
        private const val DIGIKEY_API_ROOT_URL: String = "https://$DIGIKEY_API_DOMAIN"

        private const val DIGIKEY_API_CLIENT_ID_HEADER: String = "X-DIGIKEY-Client-Id"
        private const val DIGIKEY_API_LOCALE_SITE_HEADER: String = "X-DIGIKEY-Locale-Site"
        private const val DIGIKEY_API_LOCALE_LANGUAGE_HEADER: String = "X-DIGIKEY-Locale-Language"
        private const val DIGIKEY_API_LOCALE_CURRENCY_HEADER: String = "X-DIGIKEY-Locale-Currency"

        private const val SP_AUTH_STATE_KEY: String = "authState"

        // additional token exchange options specific to Digikey
        private val tokenExchangeOpts = mapOf("client_secret" to CLIENT_SECRET)
    }

    private val authorizationResultChannel = Channel<Pair<AuthorizationResponse?, AuthorizationException?>>()
    private var oauth2Launcher: ActivityResultLauncher<Intent> =
        (this.currentContext as ComponentActivity).registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val authResponse = AuthorizationResponse.fromIntent(result.data!!)
                val authException = AuthorizationException.fromIntent(result.data!!)

                authorizationResultChannel.trySend(authResponse to authException)
                return@registerForActivityResult
            }

            authorizationResultChannel.trySend(null to null)
        }

    @OptIn(ExperimentalSerializationApi::class)
    private var jsonSerializer = Json {
        coerceInputValues = true
        explicitNulls = false
    }
    private var primaryHttpClient: HttpClient = HttpClient(CIO) {
        engine {
            https {
                serverName = DIGIKEY_API_DOMAIN
                trustManager = CustomTrustManager(this)
            }
        }
    }

    private var authState: AuthState? = null
    private var authService: AuthorizationService? = null

    private var lock: Mutex = Mutex()

    override suspend fun connect(): Result<Unit> {
        // we don't want subsequent calls to connect() to overlap with the first one
        // since this flow takes a while (user interaction, network requests, etc.)
        // we only allow one connection at a time, this whole function is a critical section
        if (lock.isLocked) {
            return Result.failure(Exception("The repository is already connecting."))
        }

        lock.lock() // locks to avoid multiple connections at once

        if (authState != null || authService != null) {
            disconnect() // disconnects if already connected to avoid any problems
        }

        // creates config for authorization service (endpoint, token; first, second legs of auth flow)
        val authConfig = AuthorizationServiceConfiguration(
            Uri.parse(AUTHORIZATION_ENDPOINT), Uri.parse(TOKEN_ENDPOINT)
        )

        // builds app auth config to allow only Chrome Custom Tabs (to avoid any problems with other browsers)
        val appAuthConfig = AppAuthConfiguration.Builder().setBrowserMatcher(
            BrowserAllowList(
                VersionedBrowserMatcher.CHROME_CUSTOM_TAB,
            )
        ).build()

        // creates auth state object to hold authorization state
        authService = AuthorizationService(currentContext, appAuthConfig)
        authState = getAuthStateInPrefs(currentContext) ?: AuthState(authConfig)

        // checks if we're already authorized
        // no need to do anything else if we are
        if (authState!!.isAuthorized) {
            lock.unlock() // unlocks to allow separate future connections
            return Result.success(Unit)
        }

        // builds authorization request
        val authRequestBuilder = AuthorizationRequest.Builder(
            authConfig, CLIENT_ID, ResponseTypeValues.CODE, Uri.parse(REDIRECT_URI)
        )

        // builds authorization request without PKCE because Digikey doesn't support it
        val authRequest = authRequestBuilder.setCodeVerifier(null, null, null).build()

        // creates authorization service & gets intent to start auth flow
        val authIntent = authService!!.getAuthorizationRequestIntent(authRequest)

        // starts auth flow
        oauth2Launcher.launch(authIntent)

        // wait for auth result
        val (authResponse, authException) = authorizationResultChannel.receive()

        if (authException != null) {
            lock.unlock()
            return Result.failure(authException)
        }

        if (authResponse == null) {
            lock.unlock()
            return Result.failure(Exception("Authorization failed or was canceled."))
        }

        if (authService == null || authState == null) {
            lock.unlock()
            return Result.failure(Exception("Authorization callback was called after the repository was disconnected."))
        }

        // first leg of auth flow is complete, now we need to exchange the auth code for an access token
        authState!!.updateAndSave(authResponse, authException, currentContext)

        val tokenExchangeChannel = Channel<Pair<TokenResponse?, AuthorizationException?>>()

        // 2nd leg of auth flow, exchange auth code for access token and saves it to auth state
        authService!!.performTokenRequest(authResponse.createTokenExchangeRequest(tokenExchangeOpts)) { tokenResponse, tokenException ->
            tokenExchangeChannel.trySend(tokenResponse to tokenException)
        }

        val (tokenResponse, tokenException) = tokenExchangeChannel.receive()

        if (tokenException != null) {
            lock.unlock()
            return Result.failure(tokenException)
        }

        if (tokenResponse == null) {
            lock.unlock()
            return Result.failure(Exception("Token exchange failed or was canceled."))
        }

        authState!!.updateAndSave(tokenResponse, tokenException, currentContext)

        lock.unlock()

        return Result.success(Unit)
    }

    override fun disconnect(): Boolean {
        // we might be in the process of connecting, so we can't disconnect yet; also, we have nothing to disconnect from
        if (!isReady) return false

        authService!!.dispose()

        authState = null
        authService = null

        return true
    }


    override suspend fun getComponentByPartNumber(partNumber: String): Result<Pair<Component, ProductDetails>> {
        if (!isReady) return Result.failure(IllegalStateException("The repository is not ready. Call connect() first."))

        val refreshResult = refreshTokensAndSave()
        if (refreshResult.isFailure) return Result.failure(refreshResult.exceptionOrNull()!!)

        val requestBuilder = getAuthenticatedRequestBuilder("/products/v4/search/$partNumber/productdetails")
        val response: HttpResponse = primaryHttpClient.get(requestBuilder)

        if (response.status.value != 200) return Result.failure(Exception("Request failed with status ${response.status.description} (${response.status.value})."))

        val digikeyProductDetails = jsonSerializer.decodeFromString<ProductDetails>(response.bodyAsText())

        val correspondingCoverImage = Media.create(
            url = digikeyProductDetails.product.photoUrl,
            hash = digikeyProductDetails.product.photoUrl // it's the same as the url, because we're not storing the image ourselves
        )
        val correspondingComponent = Component.create(
            coverImage = correspondingCoverImage,

            fields = digikeyProductDetails.product.parameters.associate { parameter ->
                parameter.parameterText to parameter.valueText
            },

            partNumber = digikeyProductDetails.product.manufacturerProductNumber,
            price = digikeyProductDetails.product.unitPrice,
            quantity = 0, // quantity & location are lab specific, so we don't know them until the user inputs them
            location = "",
            description = digikeyProductDetails.product.description.detailedDescription,
            datasheet = digikeyProductDetails.product.datasheetUrl,
            nfcTag = "" // we don't know the NFC tag until the user scans it
        )

        return Result.success(correspondingComponent to digikeyProductDetails)
    }

    /**
     * Refreshes the access token and saves it to the auth state. Should be called before every API call.
     */
    private suspend fun refreshTokensAndSave(): Result<Unit> {
        if (!isReady) return Result.failure(IllegalStateException("The repository is not ready. Call connect() first."))

        val tokenRefreshChannel = Channel<Pair<TokenResponse?, AuthorizationException?>>()

        if (authState!!.needsTokenRefresh) {
            authService!!.performTokenRequest(authState!!.createTokenRefreshRequest(tokenExchangeOpts)) { tokenResponse, tokenException ->
                tokenRefreshChannel.trySend(tokenResponse to tokenException)
            }

            val (tokenResponse, tokenException) = tokenRefreshChannel.receive()

            if (tokenException != null) {
                return Result.failure(tokenException)
            }

            if (tokenResponse == null) {
                return Result.failure(Exception("Token refresh failed or was canceled."))
            }

            authState!!.updateAndSave(tokenResponse, tokenException, currentContext)
        }

        return Result.success(Unit)
    }

    /**
     * Gets an HTTP request builder with the given path and the access token set as a header.
     * @param path The path to use, without the domain but with the leading slash.
     * @return The HTTP request builder.
     */
    private fun getAuthenticatedRequestBuilder(path: String): HttpRequestBuilder {
        val builder = HttpRequestBuilder().apply {
            url(getApiUrl(path))

            headers.apply {
                append("Authorization", "Bearer ${authState!!.accessToken}")
                append(DIGIKEY_API_CLIENT_ID_HEADER, CLIENT_ID)

                append(DIGIKEY_API_LOCALE_SITE_HEADER, "CA")
                append(DIGIKEY_API_LOCALE_LANGUAGE_HEADER, "en")
                append(DIGIKEY_API_LOCALE_CURRENCY_HEADER, "CAD")
            }
        }

        return builder
    }

    /**
     * Gets the API URL for the given path.
     * @param path The path to use, with the leading slash.
     */
    private fun getApiUrl(path: String): String {
        return "$DIGIKEY_API_ROOT_URL$path"
    }

    /**
     * Gets the auth state from shared preferences.
     * @param context The context to use.
     * @return The auth state.
     */
    private fun getAuthStateInPrefs(context: Context): AuthState? {
        val authPrefs = context.getSharedPreferences(SP_AUTH_STATE_KEY, Context.MODE_PRIVATE)
        val authStateJson = authPrefs.getString(SP_AUTH_STATE_KEY, null) ?: return null

        return AuthState.jsonDeserialize(authStateJson)
    }

    /**
     * Saves the auth state to shared preferences.
     * @param context The context to use.
     * @param authState The auth state to save.
     */
    private fun setAuthStateInPrefs(context: Context, authState: AuthState) {
        val authPrefs = context.getSharedPreferences(SP_AUTH_STATE_KEY, Context.MODE_PRIVATE)
        val authStateJson = authState.jsonSerializeString()

        authPrefs.edit().putString(SP_AUTH_STATE_KEY, authStateJson).apply()
    }

    /**
     * Wrapper for [AuthState.update] that also saves the auth state to shared preferences.
     * @param authResponse The authorization response.
     * @param authException The authorization exception.
     * @param context The context to use.
     */
    private fun AuthState.updateAndSave(
        authResponse: AuthorizationResponse, authException: AuthorizationException?, context: Context
    ) {
        update(authResponse, authException)

        // save auth state to shared preferences
        setAuthStateInPrefs(context, this)
    }

    /**
     * Wrapper for [AuthState.update] that also saves the auth state to shared preferences.
     * @param authResponse The token response.
     * @param authException The authorization exception.
     * @param context The context to use.
     */
    private fun AuthState.updateAndSave(
        authResponse: TokenResponse, authException: AuthorizationException?, context: Context
    ) {
        update(authResponse, authException)

        // save auth state to shared preferences
        setAuthStateInPrefs(context, this)
    }
}