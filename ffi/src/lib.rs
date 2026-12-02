//! Liaisons UniFFI du cœur hey-stream.
//!
//! Une seule classe, [`HeyStreamCore`], par abonnement. Toutes ses méthodes
//! sont **bloquantes** : les interfaces les appellent hors du fil principal
//! (`Dispatchers.IO` en Kotlin, une `Task` détachée en Swift). Les lectures
//! du cache répondent en millisecondes ; seules les méthodes réseau
//! (`authenticate`, `refresh*`, `now_next`, `movie_info`, `series_info`)
//! peuvent durer quelques secondes, et le cache reste lisible pendant ce
//! temps : le téléchargement se fait hors du verrou, et l'enregistrement
//! d'une section passe par une seconde connexion SQLite.

use std::ops::{Deref, DerefMut};
use std::path::PathBuf;
use std::sync::{Mutex, MutexGuard};
use std::time::{SystemTime, UNIX_EPOCH};

use xtream_core as xc;

uniffi::setup_scaffolding!();

// --- Erreurs -----------------------------------------------------------------

/// Erreurs remontées aux interfaces, qui les traduisent. Aucune ne contient
/// d'URL ni d'identifiant.
#[derive(Debug, thiserror::Error, uniffi::Error)]
pub enum HeyStreamError {
    #[error("URL du serveur invalide")]
    InvalidServerUrl,
    #[error("identifiants manquants")]
    MissingCredentials,
    #[error("identifiants refusés")]
    Unauthorized,
    #[error("abonnement expiré ou désactivé")]
    AccountInactive,
    #[error("API Xtream introuvable")]
    NotFound,
    #[error("erreur du serveur")]
    Server { status: u16 },
    #[error("réponse inattendue")]
    UnexpectedStatus { status: u16 },
    #[error("réponse illisible")]
    InvalidResponse,
    #[error("erreur réseau")]
    Network,
    #[error("erreur du cache local")]
    Storage,
    #[error("catégorie verrouillée")]
    ParentalLock,
    #[error("le code doit comporter 4 chiffres")]
    InvalidPin,
    #[error("code incorrect")]
    WrongPin,
    #[error("trop de codes incorrects")]
    TooManyAttempts { retry_in_secs: i64 },
    /// Après `sign_out`, ou cache repris par un autre objet (connexion à un
    /// autre identifiant ou à une autre adresse) : l'objet ne sert plus, en
    /// créer un nouveau.
    #[error("abonnement déconnecté")]
    SignedOut,
}

impl From<xc::Error> for HeyStreamError {
    fn from(error: xc::Error) -> Self {
        use xc::Error as E;
        match error {
            E::InvalidServerUrl => Self::InvalidServerUrl,
            E::MissingCredentials => Self::MissingCredentials,
            E::Unauthorized => Self::Unauthorized,
            E::AccountInactive => Self::AccountInactive,
            E::NotFound => Self::NotFound,
            E::Server(status) => Self::Server { status },
            E::UnexpectedStatus(status) => Self::UnexpectedStatus { status },
            E::InvalidResponse => Self::InvalidResponse,
            // Le détail réseau contient l'URL, donc les identifiants : on ne
            // le transmet pas.
            E::Network(_) => Self::Network,
            E::Storage(_) => Self::Storage,
            // Cache repris par un objet plus récent : celui-ci ne sert plus.
            E::AccountChanged => Self::SignedOut,
            E::ParentalLock => Self::ParentalLock,
            E::InvalidPin => Self::InvalidPin,
            E::WrongPin => Self::WrongPin,
            E::TooManyAttempts { retry_in_secs } => Self::TooManyAttempts { retry_in_secs },
        }
    }
}

type Result<T> = std::result::Result<T, HeyStreamError>;

// --- Types exposés -------------------------------------------------------------

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum Section {
    Live,
    Movies,
    Series,
}

impl From<Section> for xc::Section {
    fn from(s: Section) -> Self {
        match s {
            Section::Live => xc::Section::Live,
            Section::Movies => xc::Section::Movies,
            Section::Series => xc::Section::Series,
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum PlaybackKind {
    Movie,
    Episode,
}

impl From<PlaybackKind> for xc::PlaybackKind {
    fn from(k: PlaybackKind) -> Self {
        match k {
            PlaybackKind::Movie => xc::PlaybackKind::Movie,
            PlaybackKind::Episode => xc::PlaybackKind::Episode,
        }
    }
}

impl From<xc::PlaybackKind> for PlaybackKind {
    fn from(k: xc::PlaybackKind) -> Self {
        match k {
            xc::PlaybackKind::Movie => PlaybackKind::Movie,
            xc::PlaybackKind::Episode => PlaybackKind::Episode,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct AccountInfo {
    /// Expiration (secondes Unix), absente pour un compte illimité.
    pub expires_at: Option<i64>,
    pub max_connections: Option<i64>,
    pub active_connections: Option<i64>,
    /// Date de la vérification auprès du fournisseur (secondes Unix).
    pub checked_at: i64,
}

impl From<xc::CachedAccount> for AccountInfo {
    fn from(a: xc::CachedAccount) -> Self {
        Self {
            expires_at: a.expires_at,
            max_connections: a.max_connections,
            active_connections: a.active_connections,
            checked_at: a.checked_at,
        }
    }
}

/// Format du direct que le lecteur préfère : `Ts` pour Media3 (Android),
/// `Hls` pour AVPlayer (Apple), qui ne lit pas le TS continu.
#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum LiveFormat {
    Ts,
    Hls,
}

impl From<LiveFormat> for xc::LiveFormat {
    fn from(f: LiveFormat) -> Self {
        match f {
            LiveFormat::Ts => xc::LiveFormat::Ts,
            LiveFormat::Hls => xc::LiveFormat::Hls,
        }
    }
}

/// Réglage de langue des films et des épisodes.
#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum TrackPreference {
    /// Piste par défaut du fichier.
    Auto,
    /// Piste dans la langue de l'app, sans sous-titres.
    Dubbed,
    /// Piste d'origine, avec les sous-titres dans la langue de l'app.
    OriginalSubtitled,
}

impl From<TrackPreference> for xc::TrackPreference {
    fn from(p: TrackPreference) -> Self {
        match p {
            TrackPreference::Auto => xc::TrackPreference::Auto,
            TrackPreference::Dubbed => xc::TrackPreference::Dubbed,
            TrackPreference::OriginalSubtitled => xc::TrackPreference::OriginalSubtitled,
        }
    }
}

impl From<xc::TrackPreference> for TrackPreference {
    fn from(p: xc::TrackPreference) -> Self {
        match p {
            xc::TrackPreference::Auto => TrackPreference::Auto,
            xc::TrackPreference::Dubbed => TrackPreference::Dubbed,
            xc::TrackPreference::OriginalSubtitled => TrackPreference::OriginalSubtitled,
        }
    }
}

/// Une piste audio ou de sous-titres, telle que le lecteur la décrit.
#[derive(Debug, Clone, uniffi::Record)]
pub struct TrackInfo {
    pub language: Option<String>,
    pub label: Option<String>,
    /// Sous-titres « forcés » (dialogues étrangers seulement).
    pub forced: bool,
}

impl From<TrackInfo> for xc::TrackInfo {
    fn from(t: TrackInfo) -> Self {
        Self {
            language: t.language,
            label: t.label,
            forced: t.forced,
        }
    }
}

/// Pistes à sélectionner : des numéros dans les listes données à
/// `choose_tracks`. Tout à vide : rien n'est demandé, la piste par défaut reste.
#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct TrackChoice {
    pub audio: Option<u32>,
    pub text: Option<u32>,
    /// Couper les sous-titres.
    pub text_off: bool,
}

impl From<xc::TrackChoice> for TrackChoice {
    fn from(c: xc::TrackChoice) -> Self {
        Self {
            audio: c.audio.map(|index| index as u32),
            text: c.text.map(|index| index as u32),
            text_off: c.text_off,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct CategoryEntry {
    pub id: String,
    pub name: String,
    pub is_adult: bool,
    pub locked: bool,
    pub hidden: bool,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct CatalogItem {
    pub section: Section,
    pub id: i64,
    pub name: String,
    pub image: Option<String>,
    pub category_id: Option<String>,
    pub extension: Option<String>,
    pub epg_channel_id: Option<String>,
    pub rating: Option<String>,
    pub plot: Option<String>,
    /// Numéro donné par le fournisseur (chaînes).
    pub number: Option<i64>,
    /// Lecture commencée : le film, ou le dernier épisode commencé de la série.
    pub progress: Option<Progress>,
    /// Film vu, ou série dont tous les épisodes connus (dernière fiche
    /// chargée) sont vus.
    pub watched: bool,
}

#[derive(Debug, Clone, Copy, uniffi::Record)]
pub struct Progress {
    pub position_ms: i64,
    pub duration_ms: i64,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct SectionRefresh {
    pub section: Section,
    /// Faux si la section était à jour (moins de 24 h).
    pub refreshed: bool,
    /// Vrai si le fournisseur a renvoyé une liste vide et que le cache a été
    /// gardé.
    pub kept_cache: bool,
    /// Vrai si cette section n'a pas pu être téléchargée (cache intact).
    pub failed: bool,
    pub items: u64,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct Programme {
    pub title: String,
    pub description: Option<String>,
    pub start: i64,
    pub stop: i64,
}

/// Programme en cours d'une chaîne, lu dans le cache.
#[derive(Debug, Clone, uniffi::Record)]
pub struct ChannelNow {
    pub stream_id: i64,
    pub programme: Programme,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct NowNext {
    pub now: Option<Programme>,
    pub next: Option<Programme>,
    /// Programmes après le suivant (au plus deux).
    pub later: Vec<Programme>,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct Resume {
    pub kind: PlaybackKind,
    pub id: i64,
    pub position_ms: i64,
    pub duration_ms: i64,
    pub title: String,
    pub image: Option<String>,
    pub extension: Option<String>,
    pub series_id: Option<i64>,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct ResumeEntry {
    pub resume: Resume,
    pub updated_at: i64,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct MovieInfo {
    pub name: Option<String>,
    pub plot: Option<String>,
    pub year: Option<String>,
    pub duration_secs: Option<i64>,
    pub rating: Option<String>,
    pub image: Option<String>,
    pub extension: Option<String>,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct Episode {
    pub id: i64,
    pub season: i64,
    pub number: Option<i64>,
    pub title: Option<String>,
    pub extension: Option<String>,
    pub plot: Option<String>,
    pub image: Option<String>,
    pub duration_secs: Option<i64>,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct Season {
    pub number: i64,
    pub name: Option<String>,
    pub episodes: Vec<Episode>,
}

/// Réponses du panneau enregistrées (outils de test) et place occupée.
#[derive(Debug, Clone, uniffi::Record)]
pub struct RecordingSummary {
    pub responses: u32,
    pub bytes: u64,
}

impl From<xc::RecordingSummary> for RecordingSummary {
    fn from(s: xc::RecordingSummary) -> Self {
        Self {
            responses: s.responses,
            bytes: s.bytes,
        }
    }
}

/// Version de l'app publiée sur GitHub, plus récente que celle installée.
#[derive(Debug, Clone, uniffi::Record)]
pub struct AppUpdate {
    pub version: String,
    /// Notes de la release (Markdown).
    pub notes: String,
    pub apk_url: String,
    pub size: u64,
    pub sha256: Option<String>,
    /// Clé du téléchargement (APK testeur) ; aucune pour GitHub.
    pub token: Option<String>,
}

impl From<xc::AppUpdate> for AppUpdate {
    fn from(u: xc::AppUpdate) -> Self {
        Self {
            version: u.version,
            notes: u.notes,
            apk_url: u.apk_url,
            size: u.size,
            sha256: u.sha256,
            token: u.token,
        }
    }
}

impl From<AppUpdate> for xc::AppUpdate {
    fn from(u: AppUpdate) -> Self {
        Self {
            version: u.version,
            notes: u.notes,
            apk_url: u.apk_url,
            size: u.size,
            sha256: u.sha256,
            token: u.token,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct SeriesInfo {
    pub name: Option<String>,
    pub plot: Option<String>,
    pub year: Option<String>,
    pub rating: Option<String>,
    pub cover: Option<String>,
    pub seasons: Vec<Season>,
}

impl From<xc::CachedCategory> for CategoryEntry {
    fn from(c: xc::CachedCategory) -> Self {
        Self {
            id: c.id,
            name: c.name,
            is_adult: c.is_adult,
            locked: c.locked,
            hidden: c.hidden,
        }
    }
}

impl From<xc::CatalogItem> for CatalogItem {
    fn from(i: xc::CatalogItem) -> Self {
        Self {
            section: match i.section {
                xc::Section::Live => Section::Live,
                xc::Section::Movies => Section::Movies,
                xc::Section::Series => Section::Series,
            },
            id: i.id,
            name: i.name,
            image: i.image,
            category_id: i.category_id,
            extension: i.extension,
            epg_channel_id: i.epg_channel_id,
            rating: i.rating,
            plot: i.plot,
            number: i.number,
            progress: i.progress.map(|p| Progress {
                position_ms: p.position_ms,
                duration_ms: p.duration_ms,
            }),
            watched: i.watched,
        }
    }
}

impl From<xc::Programme> for Programme {
    fn from(p: xc::Programme) -> Self {
        Self {
            title: p.title,
            description: p.description,
            start: p.start,
            stop: p.stop,
        }
    }
}

impl From<Resume> for xc::Resume {
    fn from(r: Resume) -> Self {
        Self {
            kind: r.kind.into(),
            id: r.id,
            position_ms: r.position_ms,
            duration_ms: r.duration_ms,
            title: r.title,
            image: r.image,
            extension: r.extension,
            series_id: r.series_id,
        }
    }
}

impl From<xc::Resume> for Resume {
    fn from(r: xc::Resume) -> Self {
        Self {
            kind: r.kind.into(),
            id: r.id,
            position_ms: r.position_ms,
            duration_ms: r.duration_ms,
            title: r.title,
            image: r.image,
            extension: r.extension,
            series_id: r.series_id,
        }
    }
}

impl From<xc::Episode> for Episode {
    fn from(e: xc::Episode) -> Self {
        Self {
            id: e.id,
            season: e.season,
            number: e.number,
            title: e.title,
            extension: e.extension,
            plot: e.plot,
            image: e.image,
            duration_secs: e.duration_secs,
        }
    }
}

impl From<xc::SeriesInfo> for SeriesInfo {
    fn from(s: xc::SeriesInfo) -> Self {
        Self {
            name: s.name,
            plot: s.plot,
            year: s.year,
            rating: s.rating,
            cover: s.cover,
            seasons: s
                .seasons
                .into_iter()
                .map(|season| Season {
                    number: season.number,
                    name: season.name,
                    episodes: season.episodes.into_iter().map(Into::into).collect(),
                })
                .collect(),
        }
    }
}

fn items(list: Vec<xc::CatalogItem>) -> Vec<CatalogItem> {
    list.into_iter().map(Into::into).collect()
}

fn now() -> i64 {
    SystemTime::now()
        .duration_since(UNIX_EPOCH)
        .map(|d| d.as_secs() as i64)
        .unwrap_or(0)
}

// --- Objet principal -----------------------------------------------------------

/// Un abonnement Xtream et son cache local.
///
/// Verrous, toujours pris dans cet ordre : `refresh_gate`, `writer`, `store`.
#[derive(uniffi::Object)]
pub struct HeyStreamCore {
    client: xc::XtreamClient,
    account: xc::AccountKey,
    /// Lectures du cache et petites écritures (favoris, reprise, EPG…).
    store: Mutex<Store>,
    /// Seconde connexion au même fichier, réservée à l'enregistrement des
    /// sections : des dizaines de milliers de lignes écrites sans bloquer les
    /// lectures (SQLite en WAL).
    writer: Mutex<xc::Catalog>,
    runtime: tokio::runtime::Runtime,
    /// Un seul rafraîchissement à la fois : deux appels simultanés (lancement
    /// et bouton manuel) ne téléchargent pas deux fois le catalogue.
    refresh_gate: Mutex<()>,
    /// Dernière tentative de téléchargement de chaque section, réussie ou non.
    attempts: Mutex<[Option<i64>; 3]>,
    /// Dernière fiche série chargée, pour l'épisode suivant sans requête.
    last_series: Mutex<Option<(i64, xc::SeriesInfo)>>,
}

/// Cache et lien avec l'abonnement, sous le même verrou.
struct Store {
    catalog: xc::Catalog,
    account: AccountState,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
enum AccountState {
    /// Le cache est celui de cet abonnement.
    Bound,
    /// Le cache est celui d'un autre identifiant ou d'une autre adresse : il
    /// n'est ni effacé ni rafraîchi avant qu'`authenticate` réussisse.
    Pending,
    /// Après `sign_out`.
    SignedOut,
}

impl Deref for Store {
    type Target = xc::Catalog;
    fn deref(&self) -> &xc::Catalog {
        &self.catalog
    }
}

impl DerefMut for Store {
    fn deref_mut(&mut self) -> &mut xc::Catalog {
        &mut self.catalog
    }
}

/// Une section tentée il y a moins d'une minute (réussite ou échec) n'est
/// pas retéléchargée, même si le rafraîchissement est forcé.
const MIN_ATTEMPT_INTERVAL_SECS: i64 = 60;

#[uniffi::export]
impl HeyStreamCore {
    /// Ouvre l'abonnement ; le cache est stocké dans `data_dir/catalog.db`.
    /// Ne fait aucune requête réseau. Si le cache est celui d'un autre
    /// identifiant ou d'une autre adresse, il n'est effacé (autre
    /// identifiant) ou rechargé (autre adresse) qu'après un `authenticate`
    /// réussi : une faute de frappe dans le formulaire n'efface rien.
    #[uniffi::constructor]
    pub fn new(
        server_url: String,
        username: String,
        password: String,
        data_dir: String,
    ) -> Result<std::sync::Arc<Self>> {
        let client = xc::XtreamClient::new(&xc::Credentials {
            server_url,
            username,
            password,
        })?;
        let path = PathBuf::from(data_dir).join("catalog.db");
        let mut catalog = xc::Catalog::open(&path)?;
        let account = client.account_key();
        let state = match catalog.account_match(&account)? {
            xc::AccountMatch::Same => AccountState::Bound,
            // Cache neuf, ou restes d'une déconnexion : ils ne sont à personne.
            xc::AccountMatch::Unbound => {
                catalog.bind_account(&account)?;
                AccountState::Bound
            }
            xc::AccountMatch::OtherServer | xc::AccountMatch::OtherUser => AccountState::Pending,
        };
        let mut writer = xc::Catalog::open(&path)?;
        // Un objet remplacé par une nouvelle connexion (« Modifier l'adresse
        // du serveur ») peut finir un téléchargement : il n'écrit pas dans le
        // cache repris par l'autre abonnement.
        writer.restrict_sections_to(&account);
        let runtime = tokio::runtime::Builder::new_multi_thread()
            .worker_threads(2)
            .enable_all()
            .build()
            .map_err(|_| HeyStreamError::Storage)?;
        Ok(std::sync::Arc::new(Self {
            client,
            account,
            store: Mutex::new(Store {
                catalog,
                account: state,
            }),
            writer: Mutex::new(writer),
            runtime,
            refresh_gate: Mutex::new(()),
            attempts: Mutex::new([None; 3]),
            last_series: Mutex::new(None),
        }))
    }

    // Réseau -----------------------------------------------------------------

    /// Vérifie les identifiants (formulaire de connexion, infos abonnement).
    /// Réussi, il lie le cache à cet abonnement et retient ses infos pour
    /// `account_info`.
    pub fn authenticate(&self) -> Result<AccountInfo> {
        self.check_signed_in()?;
        let account = self.runtime.block_on(self.client.authenticate())?;
        self.bind_if_pending()?;
        let mut store = self.lock()?;
        // Cache repris pendant la requête par un objet plus récent (vérification
        // du lancement encore en cours, puis « Modifier l'adresse du serveur ») :
        // ces infos ne sont pas celles de son abonnement.
        if store.account_match(&self.account)? != xc::AccountMatch::Same {
            return Err(HeyStreamError::SignedOut);
        }
        Ok(store.save_account(&account, now())?.into())
    }

    /// Infos de la dernière authentification réussie (date d'expiration pour
    /// l'accueil), sans requête réseau : disponibles hors ligne. `None` tant
    /// que cet abonnement n'a jamais été vérifié sur l'appareil.
    pub fn account_info(&self) -> Result<Option<AccountInfo>> {
        let store = self.lock()?;
        // Cache d'un autre abonnement : ses infos ne sont pas celles-ci.
        if store.account == AccountState::Pending {
            return Ok(None);
        }
        Ok(store.cached_account()?.map(Into::into))
    }

    /// Rafraîchit les sections de plus de 24 h (toutes si `force`). Une
    /// section en échec n'empêche pas les autres (`failed`) ; une erreur
    /// n'est renvoyée que si toutes les sections à rafraîchir ont échoué.
    pub fn refresh(&self, force: bool) -> Result<Vec<SectionRefresh>> {
        let _gate = self
            .refresh_gate
            .lock()
            .unwrap_or_else(|poisoned| poisoned.into_inner());
        // Cache d'un autre abonnement : identifiants vérifiés avant de le
        // remplacer.
        if self.lock()?.account == AccountState::Pending {
            self.authenticate()?;
        }
        let mut results = Vec::new();
        let mut first_error = None;
        let (mut attempted, mut succeeded) = (0, 0);
        for section in [Section::Live, Section::Movies, Section::Series] {
            // Cache repris entre-temps par un autre objet : rien de plus à
            // télécharger pour celui-ci.
            self.check_bound()?;
            let mut entry = SectionRefresh {
                section,
                refreshed: false,
                kept_cache: false,
                failed: false,
                items: 0,
            };
            if self.refresh_due(section, force)? {
                attempted += 1;
                self.attempts_lock()[section as usize] = Some(now());
                // Téléchargement hors verrou : le cache reste lisible.
                let fetched = self
                    .runtime
                    .block_on(xc::fetch_section(&self.client, section.into()));
                match fetched
                    .map_err(HeyStreamError::from)
                    .and_then(|data| self.store_section(&data))
                {
                    Ok(xc::RefreshOutcome::Updated { items, .. }) => {
                        succeeded += 1;
                        entry.refreshed = true;
                        entry.items = items as u64;
                    }
                    Ok(xc::RefreshOutcome::KeptCache) => {
                        succeeded += 1;
                        entry.kept_cache = true;
                    }
                    Err(error) => {
                        entry.failed = true;
                        first_error.get_or_insert(error);
                    }
                }
            }
            results.push(entry);
        }
        match first_error {
            Some(error) if attempted > 0 && succeeded == 0 => Err(error),
            _ => Ok(results),
        }
    }

    /// Programme en cours et suivant d'une chaîne (cache, puis fournisseur au
    /// plus une fois toutes les 15 min).
    pub fn now_next(&self, stream_id: i64) -> Result<NowNext> {
        let t = now();
        // La demande est réservée sous le verrou : un appel simultané pour la
        // même chaîne lit le cache sans envoyer de seconde requête. En cas
        // d'erreur réseau, le cache reste tel quel.
        let claimed = self.lock()?.claim_epg_fetch(stream_id, t)?;
        if claimed && let Ok(programmes) = self.runtime.block_on(self.client.short_epg(stream_id)) {
            self.lock()?.store_epg(stream_id, &programmes, t)?;
        }
        let nn = self.lock()?.now_next(stream_id, t)?;
        Ok(NowNext {
            now: nn.now.map(Into::into),
            next: nn.next.map(Into::into),
            later: nn.later.into_iter().map(Into::into).collect(),
        })
    }

    /// Programme en cours des chaînes d'une liste, seulement s'il est déjà en
    /// cache : aucune requête au fournisseur. Les chaînes sans rien en cache
    /// sont absentes du résultat.
    pub fn cached_now(&self, stream_ids: Vec<i64>) -> Result<Vec<ChannelNow>> {
        Ok(self
            .lock()?
            .cached_now(&stream_ids, now())?
            .into_iter()
            .map(|(stream_id, programme)| ChannelNow {
                stream_id,
                programme: programme.into(),
            })
            .collect())
    }

    pub fn movie_info(&self, stream_id: i64) -> Result<MovieInfo> {
        let info = self.runtime.block_on(self.client.movie_info(stream_id))?;
        Ok(MovieInfo {
            name: info.name,
            plot: info.plot,
            year: info.year,
            duration_secs: info.duration_secs,
            rating: info.rating,
            image: info.image,
            extension: info.extension,
        })
    }

    pub fn series_info(&self, series_id: i64) -> Result<SeriesInfo> {
        Ok(self.load_series(series_id)?.into())
    }

    /// Épisode qui suit `episode_id` (lecture automatique), d'après la fiche
    /// déjà chargée par `series_info`, sinon rechargée.
    pub fn next_episode(&self, series_id: i64, episode_id: i64) -> Result<Option<Episode>> {
        let cached = self
            .last_series_lock()
            .as_ref()
            .filter(|(id, _)| *id == series_id)
            .map(|(_, info)| info.next_episode(episode_id).cloned());
        let next = match cached {
            Some(next) => next,
            None => self
                .load_series(series_id)?
                .next_episode(episode_id)
                .cloned(),
        };
        Ok(next.map(Into::into))
    }

    // Outils de test -------------------------------------------------------

    /// Enregistre (`Some(dossier)`) ou non (`None`) chaque réponse du panneau,
    /// nettoyée, pendant l'usage normal (voir `recording_summary`,
    /// `export_recording`). Aucune requête en plus. `full` : listes entières
    /// (APK testeur, voir `upload_telemetry`).
    pub fn set_recording(&self, dir: Option<String>, full: bool) -> Result<()> {
        match dir {
            Some(dir) if full => self.client.start_full_recording(dir)?,
            Some(dir) => self.client.start_recording(dir)?,
            None => self.client.stop_recording(),
        }
        Ok(())
    }

    pub fn is_recording(&self) -> bool {
        self.client.is_recording()
    }

    /// Déconnexion : efface catalogue, favoris, reprise, code PIN et EPG de
    /// cet abonnement. Un enregistrement en cours se termine d'abord ; un
    /// téléchargement en cours ne sera pas enregistré. L'objet ne sert plus
    /// ensuite (`SignedOut`).
    pub fn sign_out(&self) -> Result<()> {
        let _writer = self.writer_lock();
        let mut store = self.lock_any();
        store.account = AccountState::SignedOut;
        *self.last_series_lock() = None;
        Ok(store.clear_all()?)
    }

    /// URL d'une chaîne en direct, dans le format que préfère le lecteur si
    /// le fournisseur l'autorise, sinon dans l'autre. À donner au lecteur
    /// uniquement (jamais journalisée).
    pub fn live_url(&self, stream_id: i64, preferred: LiveFormat) -> Result<String> {
        let format = self.lock()?.live_format(preferred.into())?;
        Ok(self
            .client
            .stream_url(xc::StreamKind::Live, stream_id, Some(format.extension()))
            .to_string())
    }

    /// URL de lecture d'un film ou d'un épisode (extension du catalogue ou de
    /// la fiche). Pour le direct, `live_url` choisit le format. À donner au
    /// lecteur uniquement (jamais journalisée).
    pub fn stream_url(&self, kind: StreamKind, id: i64, extension: Option<String>) -> String {
        self.client
            .stream_url(kind.into(), id, extension.as_deref())
            .to_string()
    }

    // Catalogue --------------------------------------------------------------

    /// Dernière mise à jour réussie du catalogue (secondes Unix), la plus
    /// ancienne des trois sections ; `None` avant le premier chargement.
    pub fn catalog_updated_at(&self) -> Result<Option<i64>> {
        Ok(self.lock()?.updated_at()?)
    }

    pub fn categories(&self, section: Section) -> Result<Vec<CategoryEntry>> {
        Ok(self
            .lock()?
            .categories(section.into())?
            .into_iter()
            .map(Into::into)
            .collect())
    }

    pub fn all_categories(&self, section: Section) -> Result<Vec<CategoryEntry>> {
        Ok(self
            .lock()?
            .all_categories(section.into())?
            .into_iter()
            .map(Into::into)
            .collect())
    }

    pub fn count(&self, section: Section, category_id: Option<String>) -> Result<u64> {
        Ok(self.lock()?.count(section.into(), category_id.as_deref())? as u64)
    }

    pub fn items(
        &self,
        section: Section,
        category_id: Option<String>,
        offset: u32,
        limit: u32,
    ) -> Result<Vec<CatalogItem>> {
        Ok(items(self.lock()?.items(
            section.into(),
            category_id.as_deref(),
            offset as usize,
            limit as usize,
        )?))
    }

    /// « Récents » : les 100 derniers films (ou séries) ajoutés, paginés.
    pub fn latest(&self, section: Section, offset: u32, limit: u32) -> Result<Vec<CatalogItem>> {
        Ok(items(self.lock()?.latest(
            section.into(),
            offset as usize,
            limit as usize,
        )?))
    }

    pub fn latest_count(&self, section: Section) -> Result<u64> {
        Ok(self.lock()?.latest_count(section.into())? as u64)
    }

    pub fn item(&self, section: Section, id: i64) -> Result<Option<CatalogItem>> {
        Ok(self.lock()?.item(section.into(), id)?.map(Into::into))
    }

    pub fn search(&self, section: Section, query: String, limit: u32) -> Result<Vec<CatalogItem>> {
        Ok(items(self.lock()?.search(
            section.into(),
            &query,
            limit as usize,
        )?))
    }

    // Favoris, récents, reprise ---------------------------------------------

    pub fn toggle_favorite(&self, section: Section, id: i64) -> Result<bool> {
        Ok(self.lock()?.toggle_favorite(section.into(), id, now())?)
    }

    pub fn is_favorite(&self, section: Section, id: i64) -> Result<bool> {
        Ok(self.lock()?.is_favorite(section.into(), id)?)
    }

    pub fn favorites(&self, section: Section, offset: u32, limit: u32) -> Result<Vec<CatalogItem>> {
        Ok(items(self.lock()?.favorites(
            section.into(),
            offset as usize,
            limit as usize,
        )?))
    }

    pub fn add_recent(&self, section: Section, id: i64) -> Result<()> {
        Ok(self.lock()?.add_recent(section.into(), id, now())?)
    }

    pub fn recents(&self, section: Section, limit: u32) -> Result<Vec<CatalogItem>> {
        Ok(items(self.lock()?.recents(section.into(), limit as usize)?))
    }

    pub fn save_progress(&self, resume: Resume) -> Result<()> {
        Ok(self.lock()?.save_progress(&resume.into(), now())?)
    }

    pub fn progress(&self, kind: PlaybackKind, id: i64) -> Result<Option<i64>> {
        Ok(self.lock()?.progress(kind.into(), id)?)
    }

    pub fn clear_progress(&self, kind: PlaybackKind, id: i64) -> Result<()> {
        Ok(self.lock()?.clear_progress(kind.into(), id)?)
    }

    /// Marque un film ou un épisode comme vu ou non vu (bouton de la fiche).
    /// Vu, il quitte « Continuer ». `series_id` : série parente d'un épisode.
    pub fn set_watched(
        &self,
        kind: PlaybackKind,
        id: i64,
        series_id: Option<i64>,
        watched: bool,
    ) -> Result<()> {
        Ok(self
            .lock()?
            .set_watched(kind.into(), id, series_id, watched, now())?)
    }

    pub fn is_watched(&self, kind: PlaybackKind, id: i64) -> Result<bool> {
        Ok(self.lock()?.is_watched(kind.into(), id)?)
    }

    /// Catégorie « Continuer » : `Movie` pour Films, `Episode` pour Séries
    /// (une entrée par série), `None` pour tout.
    pub fn continue_watching(
        &self,
        kind: Option<PlaybackKind>,
        limit: u32,
    ) -> Result<Vec<ResumeEntry>> {
        Ok(self
            .lock()?
            .continue_watching(kind.map(Into::into), limit as usize)?
            .into_iter()
            .map(|e| ResumeEntry {
                resume: e.resume.into(),
                updated_at: e.updated_at,
            })
            .collect())
    }

    // Contrôle parental ------------------------------------------------------

    pub fn has_pin(&self) -> Result<bool> {
        Ok(self.lock()?.has_pin()?)
    }

    pub fn set_pin(&self, new_pin: String, current: Option<String>) -> Result<()> {
        Ok(self.lock()?.set_pin(&new_pin, current.as_deref(), now())?)
    }

    /// Vérifie un code sans rien déverrouiller : l'ancien code d'un changement
    /// ou d'une suppression est contrôlé dès la première étape. Compte dans
    /// les 5 essais, comme `unlock_parental`.
    pub fn verify_pin(&self, pin: String) -> Result<()> {
        Ok(self.lock()?.verify_pin(&pin, now())?)
    }

    /// Supprime le code parental (le code actuel est exigé). Les catégories
    /// adultes redeviennent verrouillées, comme avant tout code : en ouvrir
    /// une propose d'en créer un.
    pub fn clear_pin(&self, current: String) -> Result<()> {
        Ok(self.lock()?.clear_pin(&current, now())?)
    }

    pub fn unlock_parental(&self, pin: String) -> Result<()> {
        Ok(self.lock()?.unlock_parental(&pin, now())?)
    }

    pub fn lock_parental(&self) {
        self.lock_any().lock_parental();
    }

    pub fn is_parental_unlocked(&self) -> bool {
        self.lock_any().is_parental_unlocked()
    }

    pub fn set_category_hidden(&self, section: Section, id: String, hidden: bool) -> Result<()> {
        Ok(self
            .lock()?
            .set_category_hidden(section.into(), &id, hidden)?)
    }

    // Langue et dernière catégorie ----------------------------------------------

    /// Réglage de langue des films et des épisodes ; `Auto` tant qu'il n'a pas
    /// été choisi.
    pub fn track_preference(&self) -> Result<TrackPreference> {
        Ok(self.lock()?.track_preference()?.into())
    }

    pub fn set_track_preference(&self, preference: TrackPreference) -> Result<()> {
        Ok(self.lock()?.set_track_preference(preference.into())?)
    }

    /// Dernière catégorie ouverte d'une section : la clé de l'interface, gardée
    /// telle quelle par le cœur ; `None` si aucune.
    pub fn last_category(&self, section: Section) -> Result<Option<String>> {
        Ok(self.lock()?.last_category(section.into())?)
    }

    /// Retient la catégorie ouverte d'une section ; `None` l'oublie.
    pub fn set_last_category(&self, section: Section, key: Option<String>) -> Result<()> {
        Ok(self
            .lock()?
            .set_last_category(section.into(), key.as_deref())?)
    }
}

impl HeyStreamCore {
    fn refresh_due(&self, section: Section, force: bool) -> Result<bool> {
        let t = now();
        if !force && !self.lock()?.needs_refresh(section.into(), t)? {
            return Ok(false);
        }
        // Tentée il y a moins d'une minute, par exemple par un appel qui
        // attendait derrière le même verrou : pas de nouveau téléchargement,
        // même après un échec.
        Ok(self.attempts_lock()[section as usize]
            .is_none_or(|at| t < at || t - at >= MIN_ATTEMPT_INTERVAL_SECS))
    }

    /// Enregistre une section sur la connexion d'écriture, sauf après une
    /// déconnexion survenue pendant le téléchargement, ou si un autre objet a
    /// repris le cache entre-temps (refusé par le cœur, dans la transaction
    /// même : `restrict_sections_to`).
    fn store_section(&self, data: &xc::SectionData) -> Result<xc::RefreshOutcome> {
        let mut writer = self.writer_lock();
        self.check_signed_in()?;
        Ok(writer.store_section(data, now())?)
    }

    /// Le cache est toujours lié à cet abonnement : sinon un objet plus récent
    /// l'a repris (autre identifiant, autre adresse) ou s'est déconnecté.
    fn check_bound(&self) -> Result<()> {
        match self.lock()?.account_match(&self.account)? {
            xc::AccountMatch::Same => Ok(()),
            _ => Err(HeyStreamError::SignedOut),
        }
    }

    /// Lie le cache à cet abonnement après une authentification réussie :
    /// cache d'un autre identifiant effacé, d'une autre adresse à recharger.
    fn bind_if_pending(&self) -> Result<()> {
        if self.lock()?.account != AccountState::Pending {
            return Ok(());
        }
        let _writer = self.writer_lock();
        let mut store = self.lock()?;
        if store.account == AccountState::Pending {
            store.bind_account(&self.account)?;
            store.account = AccountState::Bound;
            *self.attempts_lock() = [None; 3];
        }
        Ok(())
    }

    fn load_series(&self, series_id: i64) -> Result<xc::SeriesInfo> {
        let info = self.runtime.block_on(self.client.series_info(series_id))?;
        let episodes: Vec<i64> = info
            .seasons
            .iter()
            .flat_map(|s| s.episodes.iter().map(|e| e.id))
            .collect();
        // Pour la marque « vue » de la série. Secondaire : un échec (cache
        // occupé, déconnexion) n'empêche pas d'ouvrir la fiche.
        if let Ok(mut store) = self.lock() {
            let _ = store.remember_episodes(series_id, &episodes);
        }
        *self.last_series_lock() = Some((series_id, info.clone()));
        Ok(info)
    }

    fn last_series_lock(&self) -> MutexGuard<'_, Option<(i64, xc::SeriesInfo)>> {
        self.last_series
            .lock()
            .unwrap_or_else(|poisoned| poisoned.into_inner())
    }

    fn attempts_lock(&self) -> MutexGuard<'_, [Option<i64>; 3]> {
        self.attempts
            .lock()
            .unwrap_or_else(|poisoned| poisoned.into_inner())
    }

    fn writer_lock(&self) -> MutexGuard<'_, xc::Catalog> {
        self.writer
            .lock()
            .unwrap_or_else(|poisoned| poisoned.into_inner())
    }

    /// Le cache, sauf après `sign_out`.
    fn lock(&self) -> Result<MutexGuard<'_, Store>> {
        let store = self.lock_any();
        if store.account == AccountState::SignedOut {
            return Err(HeyStreamError::SignedOut);
        }
        Ok(store)
    }

    fn check_signed_in(&self) -> Result<()> {
        self.lock().map(drop)
    }

    /// Un panic pendant une écriture ne doit pas rendre le cache inutilisable :
    /// SQLite garantit déjà la cohérence des transactions.
    fn lock_any(&self) -> MutexGuard<'_, Store> {
        self.store
            .lock()
            .unwrap_or_else(|poisoned| poisoned.into_inner())
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum StreamKind {
    Live,
    Movie,
    Series,
}

impl From<StreamKind> for xc::StreamKind {
    fn from(k: StreamKind) -> Self {
        match k {
            StreamKind::Live => xc::StreamKind::Live,
            StreamKind::Movie => xc::StreamKind::Movie,
            StreamKind::Series => xc::StreamKind::Series,
        }
    }
}

/// Version de la bibliothèque, pour l'écran « À propos ».
#[uniffi::export]
pub fn core_version() -> String {
    env!("CARGO_PKG_VERSION").to_owned()
}

// --- Enregistrement des réponses (outils de test) ----------------------------

/// Réponses enregistrées dans `dir` (rien s'il n'existe pas).
#[uniffi::export]
pub fn recording_summary(dir: String) -> RecordingSummary {
    xc::recording_summary(dir).into()
}

/// Réunit les réponses enregistrées dans `dir` en un fichier JSON `path`, à
/// partager.
#[uniffi::export]
pub fn export_recording(dir: String, path: String) -> Result<RecordingSummary> {
    Ok(xc::export_recording(dir, path, now())?.into())
}

#[uniffi::export]
pub fn clear_recording(dir: String) -> Result<()> {
    Ok(xc::clear_recording(dir)?)
}

// --- Mise à jour de l'app ------------------------------------------------------

/// Plus haute version publiée sur GitHub, si elle dépasse `current_version`.
/// Bloquant (une requête, 20 s au plus).
#[uniffi::export]
pub fn check_app_update(current_version: String) -> Result<Option<AppUpdate>> {
    let update = block_on(xc::check_update(
        xc::GITHUB_API,
        xc::UPDATE_REPO,
        &current_version,
    ))?;
    Ok(update.map(Into::into))
}

/// APK testeur : dernière version servie par le service de collecte, si elle
/// dépasse `current_version`. Bloquant (une requête, 20 s au plus).
#[uniffi::export]
pub fn check_tester_update(
    endpoint: String,
    key: String,
    current_version: String,
    device: String,
) -> Result<Option<AppUpdate>> {
    let update = block_on(xc::check_tester_update(
        &endpoint,
        &key,
        &current_version,
        &device,
    ))?;
    Ok(update.map(Into::into))
}

/// Avancement d'un téléchargement : `total` à 0 s'il est inconnu. Appelé
/// depuis le fil du téléchargement ; ne doit jamais lever d'exception.
#[uniffi::export(with_foreign)]
pub trait UpdateProgress: Send + Sync {
    fn on_progress(&self, received: u64, total: u64);
}

/// Télécharge et vérifie l'APK de `update` dans `path`. Bloquant. En cas
/// d'erreur, rien n'est laissé dans `path`.
#[uniffi::export]
pub fn download_app_update(
    update: AppUpdate,
    path: String,
    progress: std::sync::Arc<dyn UpdateProgress>,
) -> Result<()> {
    let update: xc::AppUpdate = update.into();
    // Au plus un appel par pour cent : pas un appel Kotlin par paquet reçu.
    let mut reported = None;
    block_on(xc::download_update(
        &update,
        std::path::Path::new(&path),
        |received, total| {
            let step = (received * 100).checked_div(total);
            if step.is_none() || step != reported || received == total {
                reported = step;
                progress.on_progress(received, total);
            }
        },
    ))?;
    Ok(())
}

// --- Données des testeurs -----------------------------------------------------

/// Un flux désigné sans son adresse : sorte (`live`, `movie`, `series`),
/// numéro et format du fichier.
#[derive(Debug, Clone, uniffi::Record)]
pub struct StreamRef {
    pub kind: String,
    pub stream_id: i64,
    pub container: Option<String>,
}

/// Sorte et numéro d'un flux d'après son adresse, `None` si elle n'a pas la
/// forme Xtream. Pour les données de l'APK testeur : jamais l'URL elle-même.
#[uniffi::export]
pub fn describe_stream_url(url: String) -> Option<StreamRef> {
    xc::describe_stream_url(&url).map(|(kind, stream_id, container)| StreamRef {
        kind: kind.to_owned(),
        stream_id,
        container,
    })
}

/// Titre d'une fiche sans « (année) » quand la fiche montre déjà cette année
/// (« 22 Jump Street (2014) » au-dessus de « 2014 » donne « 22 Jump
/// Street »). Sans année, ou avec une autre, le titre reste tel quel. Les
/// grilles gardent l'année dans le titre.
#[uniffi::export]
pub fn title_without_year(name: String, year: Option<String>) -> String {
    match year {
        Some(year) => xc::title_without_year(&name, &year),
        None => name,
    }
}

/// Pistes à prendre au lancement d'un film ou d'un épisode selon le réglage de
/// langue. `app_language` : langue de l'app (« fr », « en »…). Les numéros
/// renvoyés sont ceux de `audio` et de `text`. Rien n'est demandé quand rien
/// ne convient (aucune piste doublée, aucune piste d'origine).
#[uniffi::export]
pub fn choose_tracks(
    preference: TrackPreference,
    app_language: String,
    audio: Vec<TrackInfo>,
    text: Vec<TrackInfo>,
) -> TrackChoice {
    let audio: Vec<xc::TrackInfo> = audio.into_iter().map(Into::into).collect();
    let text: Vec<xc::TrackInfo> = text.into_iter().map(Into::into).collect();
    xc::choose_tracks(preference.into(), &app_language, &audio, &text).into()
}

/// Pourquoi la lecture s'arrête sans relancer : voir `playback_retry`.
#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum StopReason {
    /// 509 : abonnement utilisé ailleurs.
    SubscriptionInUse,
    /// 401 ou 403 : compte expiré ou refusé.
    AccountRefused,
    /// 404 encore après un essai : flux introuvable.
    NotFound,
    /// Toutes les relances ont échoué.
    Failed,
}

/// Suite à donner à un échec de lecture.
#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum RetryAction {
    /// Rouvrir le flux après `delay_secs` secondes.
    Retry { delay_secs: u32 },
    /// Abandonner et dire pourquoi.
    Stop { reason: StopReason },
}

impl From<xc::StopReason> for StopReason {
    fn from(r: xc::StopReason) -> Self {
        match r {
            xc::StopReason::SubscriptionInUse => StopReason::SubscriptionInUse,
            xc::StopReason::AccountRefused => StopReason::AccountRefused,
            xc::StopReason::NotFound => StopReason::NotFound,
            xc::StopReason::Failed => StopReason::Failed,
        }
    }
}

impl From<xc::RetryAction> for RetryAction {
    fn from(a: xc::RetryAction) -> Self {
        match a {
            xc::RetryAction::Retry { delay_secs } => RetryAction::Retry { delay_secs },
            xc::RetryAction::Stop(reason) => RetryAction::Stop {
                reason: reason.into(),
            },
        }
    }
}

/// Que faire après l'échec de lecture d'un flux. `status` : code HTTP de la
/// réponse du fournisseur, absent sans réponse (coupure, flux terminé) ;
/// `attempt` : relances déjà faites (0 au premier échec). 509, 401 et 403
/// arrêtent aussitôt, 404 a une relance, le reste suit 1, 2, 4, 8, 8, 8 s.
#[uniffi::export]
pub fn playback_retry(status: Option<u16>, attempt: u32) -> RetryAction {
    xc::playback_retry(status, attempt).into()
}

/// Résultat de `upload_telemetry`.
#[derive(Debug, Clone, uniffi::Enum)]
pub enum TelemetryUpload {
    /// Fichiers envoyés et effacés ; octets avant compression.
    Sent { files: u32, bytes: u64 },
    /// Collecte coupée à distance : rien n'est envoyé.
    Paused,
}

/// Envoie au service de collecte les réponses enregistrées (`responses_dir`,
/// enregistrement complet) et les événements (`events_dir`, fichiers
/// `.jsonl`), puis les efface. Bloquant. Aucune requête au panneau.
#[uniffi::export]
pub fn upload_telemetry(
    endpoint: String,
    key: String,
    device: String,
    app_version: String,
    responses_dir: String,
    events_dir: String,
) -> Result<TelemetryUpload> {
    let target = xc::TelemetryTarget {
        endpoint,
        key,
        device,
        app_version,
    };
    // Les événements d'abord : petits, et les plus utiles.
    let dirs = [
        (xc::TelemetryKind::Events, PathBuf::from(events_dir)),
        (xc::TelemetryKind::Responses, PathBuf::from(responses_dir)),
    ];
    Ok(match block_on(xc::upload_telemetry(&target, &dirs))? {
        xc::UploadOutcome::Sent { files, bytes } => TelemetryUpload::Sent { files, bytes },
        xc::UploadOutcome::Paused => TelemetryUpload::Paused,
    })
}

/// Journal des événements de l'APK testeur (voir `upload_telemetry`) : une
/// ligne JSON par événement dans `dir`. Les fichiers laissés ouverts par un
/// lancement arrêté net deviennent prêts à partir dès l'ouverture.
#[derive(uniffi::Object)]
pub struct TelemetryLog {
    log: Mutex<xc::EventLog>,
}

#[uniffi::export]
impl TelemetryLog {
    #[uniffi::constructor]
    pub fn new(dir: String, launch: String) -> Self {
        Self {
            log: Mutex::new(xc::EventLog::open(dir, &launch)),
        }
    }

    /// Ajoute un événement (objet JSON sur une ligne ; sinon ignoré).
    pub fn append(&self, line: String) {
        let now_ms = SystemTime::now()
            .duration_since(UNIX_EPOCH)
            .map_or(0, |d| d.as_millis() as i64);
        self.lock().append(&line, now_ms);
    }

    /// Le fichier en cours devient prêt à partir.
    pub fn rotate(&self) {
        self.lock().rotate();
    }

    /// Efface tout ce qui attend (collecte coupée à distance).
    pub fn clear(&self) {
        self.lock().clear();
    }
}

impl TelemetryLog {
    fn lock(&self) -> MutexGuard<'_, xc::EventLog> {
        self.log
            .lock()
            .unwrap_or_else(|poisoned| poisoned.into_inner())
    }
}

/// Exécute une tâche réseau hors de tout objet `HeyStreamCore`.
fn block_on<F: std::future::Future>(future: F) -> F::Output {
    tokio::runtime::Builder::new_current_thread()
        .enable_all()
        .build()
        .expect("runtime tokio")
        .block_on(future)
}

// --- Paniques ----------------------------------------------------------------

/// Reçoit chaque panique du cœur, rattrapée ou non, pour les rapports de
/// plantage de l'app. Le message vient du code du cœur ; l'app en retire
/// tout de même les URL avant de l'envoyer.
#[uniffi::export(with_foreign)]
pub trait PanicObserver: Send + Sync {
    /// `location` : fichier source et ligne (`core/src/catalog.rs:42`), seule
    /// trace lisible, la bibliothèque étant livrée sans symboles.
    fn on_panic(&self, message: String, location: String);
}

/// Observateur des paniques ; le crochet de panique est installé une fois.
static PANIC_OBSERVER: Mutex<Option<std::sync::Arc<dyn PanicObserver>>> = Mutex::new(None);

/// Transmet les paniques suivantes à `observer`, en plus du message habituel
/// sur la sortie d'erreur. Un nouvel appel remplace l'observateur précédent.
/// `on_panic` ne doit jamais lever d'exception : une panique dans le crochet
/// arrêterait l'app.
#[uniffi::export]
pub fn observe_panics(observer: std::sync::Arc<dyn PanicObserver>) {
    static INSTALL: std::sync::Once = std::sync::Once::new();
    *PANIC_OBSERVER
        .lock()
        .unwrap_or_else(|poisoned| poisoned.into_inner()) = Some(observer);
    INSTALL.call_once(|| {
        let default = std::panic::take_hook();
        std::panic::set_hook(Box::new(move |info| {
            default(info);
            let Some(observer) = PANIC_OBSERVER.try_lock().ok().and_then(|o| o.clone()) else {
                return;
            };
            let payload = info.payload();
            let message = payload
                .downcast_ref::<&str>()
                .map(|s| (*s).to_owned())
                .or_else(|| payload.downcast_ref::<String>().cloned())
                .unwrap_or_default();
            let location = info
                .location()
                .map(|l| format!("{}:{}", l.file(), l.line()))
                .unwrap_or_default();
            observer.on_panic(message, location);
        }));
    });
}
