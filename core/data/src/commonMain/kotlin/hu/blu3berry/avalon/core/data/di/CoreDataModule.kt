package hu.blu3berry.avalon.core.data.di

// BuildKonfig's package comes from the module path via `Project.pathToPackageName()`.
import hu.blu3berry.avalon_core_data.BuildKonfig
import hu.blu3berry.avalon.core.data.network.AvalonJson
import hu.blu3berry.avalon.core.data.network.createGameStateStreamClient
import hu.blu3berry.avalon.core.data.network.createHttpClient
import hu.blu3berry.avalon.core.data.repository.AuthRepositoryImpl
import hu.blu3berry.avalon.core.data.repository.GameRepositoryImpl
import hu.blu3berry.avalon.core.data.repository.LobbyRepositoryImpl
import hu.blu3berry.avalon.core.data.repository.RejoinRepositoryImpl
import hu.blu3berry.avalon.core.data.repository.UserRepositoryImpl
import hu.blu3berry.avalon.core.data.session.SessionManagerImpl
import hu.blu3berry.avalon.core.data.storage.ActiveLobbyStorage
import hu.blu3berry.avalon.core.data.storage.SecureSettingsFactory
import hu.blu3berry.avalon.core.data.storage.SettingsActiveLobbyStorage
import hu.blu3berry.avalon.core.data.storage.SecureSettingsTokenStorage
import hu.blu3berry.avalon.core.data.storage.TokenStorage
import hu.blu3berry.avalon.core.data.stream.GameStateSource
import hu.blu3berry.avalon.core.data.stream.KtorGameStateSource
import hu.blu3berry.avalon.core.domain.repository.AuthRepository
import hu.blu3berry.avalon.core.domain.repository.GameRepository
import hu.blu3berry.avalon.core.domain.repository.LobbyRepository
import hu.blu3berry.avalon.core.domain.repository.RejoinRepository
import hu.blu3berry.avalon.core.domain.repository.UserRepository
import hu.blu3berry.avalon.core.domain.session.SessionManager
import com.russhwolf.settings.Settings
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.http.Url
import org.koin.core.module.Module
import org.koin.dsl.module
import hu.blu3berry.avalon.core.data.generated.auth.Api as AuthApi
import hu.blu3berry.avalon.core.data.generated.game.Api as GameApi

/**
 * Per-platform data bindings (HttpClientEngine factory + Android Context for encrypted prefs).
 * `includes()` into [coreDataModule] so consumers load a single cross-feature module.
 */
expect val platformCoreDataModule: Module

val coreDataModule: Module = module {
    includes(platformCoreDataModule)

    // One encrypted store shared by the token and the rejoin memory, each under its own keys.
    single<Settings> { get<SecureSettingsFactory>().create() }
    single<TokenStorage> { SecureSettingsTokenStorage(get()) }
    single<ActiveLobbyStorage> { SettingsActiveLobbyStorage(get()) }
    single<SessionManager> { SessionManagerImpl() }

    // The kmpgen `Api` objects are process-wide singletons that build their own client, so
    // they are configured once here rather than injected. The game API and ForwardAuth are
    // separate deployments with separate base URLs, hence two `Api` objects.
    //
    // `createdAtStart` because the generated `Api` objects are unusable until this has run and
    // nothing else forces it: Koin builds it during `startKoin`, before any repository can be
    // resolved. A repository added later inherits the guarantee without opting in.
    single<ApiConfigurator>(createdAtStart = true) {
        ApiConfigurator(
            engine = get(),
            tokenStorage = get(),
        ).also { it.configure() }
    }

    single<AuthRepository> {
        AuthRepositoryImpl(tokenStorage = get(), activeLobbyStorage = get(), sessionManager = get())
    }
    single<UserRepository> { UserRepositoryImpl(sessionManager = get()) }
    single<LobbyRepository> { LobbyRepositoryImpl(sessionManager = get()) }
    // The game-state stream (board #39) gets its own client: the kmpgen `Api` client cannot
    // stream. Same engine and token storage, so it authenticates exactly like the GET.
    single<GameStateSource> {
        KtorGameStateSource(
            client = createGameStateStreamClient(engine = get(), tokenStorage = get()),
            baseUrl = Url(BuildKonfig.GAME_BASE_URL),
        )
    }
    single<GameRepository> { GameRepositoryImpl(sessionManager = get(), gameStateSource = get()) }
    single<RejoinRepository> {
        RejoinRepositoryImpl(storage = get(), tokenStorage = get(), gameRepository = get())
    }
}

/**
 * Points both generated `Api` singletons at their deployment and at Avalon's client config.
 * Bound `createdAtStart` so it has run before any repository can be resolved — the generated
 * `Api` objects are unusable until then.
 */
class ApiConfigurator(
    private val engine: HttpClientEngine,
    private val tokenStorage: TokenStorage,
) {
    fun configure() {
        GameApi.baseUrl = Url(BuildKonfig.GAME_BASE_URL)
        GameApi.updateClient(json = AvalonJson, createHttpClient = ::buildClient)

        AuthApi.baseUrl = Url(BuildKonfig.AUTH_BASE_URL)
        AuthApi.updateClient(json = AvalonJson, createHttpClient = ::buildClient)
    }

    private fun buildClient(decorator: HttpClientConfig<*>.() -> Unit) =
        createHttpClient(
            engine = engine,
            tokenStorage = tokenStorage,
            decorator = decorator,
        )
}
