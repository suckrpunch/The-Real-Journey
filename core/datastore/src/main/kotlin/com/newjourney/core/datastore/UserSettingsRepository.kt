package com.newjourney.core.datastore

import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.newjourney.core.model.AgeRange
import com.newjourney.core.model.BackgroundSound
import com.newjourney.core.model.BellSound
import com.newjourney.core.model.VoiceGuide
import com.newjourney.core.model.DailyGoal
import com.newjourney.core.model.Goal
import com.newjourney.core.model.ReminderSettings
import com.newjourney.core.model.ThemeMode
import com.newjourney.core.model.ThemePreference
import com.newjourney.core.model.TimerSettings
import com.newjourney.core.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** Small on-device settings: theme now; daily goal and reminder times join here later. */
interface UserSettingsRepository {
    val themePreference: Flow<ThemePreference>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setNightSchedule(startHour: Int, endHour: Int)

    /** Quotes the user saved with the heart button. Moves to the synced database in Phase 3. */
    val favoriteQuoteIds: Flow<Set<String>>
    suspend fun toggleFavoriteQuote(quoteId: String)

    /** Bells and background sound, remembered so Home's Begin uses the user's last choices. */
    val timerSettings: Flow<TimerSettings>
    suspend fun setTimerSettings(settings: TimerSettings)

    /** How loud the guiding voice is, 0.1 to 1, set with the slider during a session. */
    val voiceVolume: Flow<Float>
    suspend fun setVoiceVolume(volume: Float)

    /** Minutes a day the user aims for. Shown on Home; never used to scold. */
    val dailyGoalMinutes: Flow<Int>
    suspend fun setDailyGoalMinutes(minutes: Int)

    val reminderSettings: Flow<ReminderSettings>
    suspend fun setReminderSettings(settings: ReminderSettings)

    /** The day (epoch day) the "we're here when you're ready" note was last sent, or null. */
    val lastEncouragementDay: Flow<Long?>
    suspend fun setLastEncouragementDay(epochDay: Long?)

    /** The last Premium status confirmed by Google Play, so Premium keeps working offline. */
    val cachedPremium: Flow<Boolean>
    suspend fun setCachedPremium(premium: Boolean)

    /** Developer-only preview of Premium (debug builds). Never used in release builds. */
    val debugPremium: Flow<Boolean>
    suspend fun setDebugPremium(on: Boolean)

    /** The review access code entered on this device, if any (for Google Play's app reviewers). */
    val reviewCode: Flow<String?>
    suspend fun setReviewCode(code: String?)

    /** The tester code entered on this phone and when it was first entered (epoch ms), or null. */
    val testerCode: Flow<TesterCode?>
    suspend fun setTesterCode(code: TesterCode)

    /** Name, age range and goals from the introduction. Only on this phone. */
    val userProfile: Flow<UserProfile>
    suspend fun setUserProfile(profile: UserProfile)

    /** False until the introduction has been finished or skipped once. */
    val introductionDone: Flow<Boolean>
    suspend fun setIntroductionDone()

    /** Whether the short tour of the app (tips on Home) has been seen or skipped. */
    val appTourDone: Flow<Boolean>
    suspend fun setAppTourDone(done: Boolean)

    /** Journey stages whose arrival the user has already seen, by stage name. */
    val seenJourneyStages: Flow<Set<String>>
    suspend fun markJourneyStagesSeen(stages: Set<String>)

    /**
     * Milestones whose celebration the user has already seen, by milestone name.
     * null until the app first records them, so earlier milestones are never celebrated late.
     */
    val seenMilestones: Flow<Set<String>?>
    suspend fun markMilestonesSeen(milestones: Set<String>)
}

@Singleton
internal class DataStoreUserSettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : UserSettingsRepository {

    override val themePreference: Flow<ThemePreference> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { prefs ->
            val defaults = ThemePreference()
            ThemePreference(
                mode = prefs[Keys.THEME_MODE]
                    ?.let { stored -> ThemeMode.entries.firstOrNull { it.name == stored } }
                    ?: defaults.mode,
                nightStartHour = prefs[Keys.NIGHT_START] ?: defaults.nightStartHour,
                nightEndHour = prefs[Keys.NIGHT_END] ?: defaults.nightEndHour,
            )
        }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    override suspend fun setNightSchedule(startHour: Int, endHour: Int) {
        dataStore.edit {
            it[Keys.NIGHT_START] = startHour.coerceIn(0, 23)
            it[Keys.NIGHT_END] = endHour.coerceIn(0, 23)
        }
    }

    override val favoriteQuoteIds: Flow<Set<String>> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { it[Keys.FAVORITE_QUOTES] ?: emptySet() }

    override suspend fun toggleFavoriteQuote(quoteId: String) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_QUOTES] ?: emptySet()
            prefs[Keys.FAVORITE_QUOTES] = if (quoteId in current) current - quoteId else current + quoteId
        }
    }

    override val timerSettings: Flow<TimerSettings> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { prefs ->
            val defaults = TimerSettings()
            TimerSettings(
                startBell = prefs[Keys.START_BELL] ?: defaults.startBell,
                endBell = prefs[Keys.END_BELL] ?: defaults.endBell,
                sound = prefs[Keys.BACKGROUND_SOUND]
                    ?.let { stored -> BackgroundSound.entries.firstOrNull { it.name == stored } }
                    ?: defaults.sound,
                bell = prefs[Keys.BELL_SOUND]
                    ?.let { stored -> BellSound.entries.firstOrNull { it.name == stored } }
                    ?: defaults.bell,
                guide = prefs[Keys.VOICE_GUIDE]
                    ?.let { stored -> VoiceGuide.entries.firstOrNull { it.name == stored } }
                    ?: defaults.guide,
            )
        }

    override suspend fun setTimerSettings(settings: TimerSettings) {
        dataStore.edit {
            it[Keys.START_BELL] = settings.startBell
            it[Keys.END_BELL] = settings.endBell
            it[Keys.BACKGROUND_SOUND] = settings.sound.name
            it[Keys.BELL_SOUND] = settings.bell.name
            it[Keys.VOICE_GUIDE] = settings.guide.name
        }
    }

    private val safeData = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }

    override val voiceVolume: Flow<Float> = safeData.map { it[Keys.VOICE_VOLUME] ?: DEFAULT_VOICE_VOLUME }

    override suspend fun setVoiceVolume(volume: Float) {
        dataStore.edit { it[Keys.VOICE_VOLUME] = volume.coerceIn(MIN_VOICE_VOLUME, 1f) }
    }

    override val dailyGoalMinutes: Flow<Int> = safeData.map { it[Keys.DAILY_GOAL] ?: DailyGoal.DEFAULT_MINUTES }

    override suspend fun setDailyGoalMinutes(minutes: Int) {
        dataStore.edit { it[Keys.DAILY_GOAL] = minutes.coerceIn(1, 180) }
    }

    override val reminderSettings: Flow<ReminderSettings> = safeData.map { prefs ->
        val d = ReminderSettings()
        ReminderSettings(
            dailyOn = prefs[Keys.R_DAILY_ON] ?: d.dailyOn,
            dailyMinuteOfDay = prefs[Keys.R_DAILY_TIME] ?: d.dailyMinuteOfDay,
            dailySkipIfDone = prefs[Keys.R_DAILY_SKIP] ?: d.dailySkipIfDone,
            eveningOn = prefs[Keys.R_EVENING_ON] ?: d.eveningOn,
            eveningMinuteOfDay = prefs[Keys.R_EVENING_TIME] ?: d.eveningMinuteOfDay,
            weeklyOn = prefs[Keys.R_WEEKLY_ON] ?: d.weeklyOn,
            encourageOn = prefs[Keys.R_ENCOURAGE_ON] ?: d.encourageOn,
        )
    }

    override suspend fun setReminderSettings(settings: ReminderSettings) {
        dataStore.edit {
            it[Keys.R_DAILY_ON] = settings.dailyOn
            it[Keys.R_DAILY_TIME] = Math.floorMod(settings.dailyMinuteOfDay, 24 * 60)
            it[Keys.R_DAILY_SKIP] = settings.dailySkipIfDone
            it[Keys.R_EVENING_ON] = settings.eveningOn
            it[Keys.R_EVENING_TIME] = Math.floorMod(settings.eveningMinuteOfDay, 24 * 60)
            it[Keys.R_WEEKLY_ON] = settings.weeklyOn
            it[Keys.R_ENCOURAGE_ON] = settings.encourageOn
        }
    }

    override val lastEncouragementDay: Flow<Long?> = safeData.map { it[Keys.LAST_ENCOURAGEMENT] }

    override suspend fun setLastEncouragementDay(epochDay: Long?) {
        dataStore.edit {
            if (epochDay == null) it.remove(Keys.LAST_ENCOURAGEMENT) else it[Keys.LAST_ENCOURAGEMENT] = epochDay
        }
    }

    override val cachedPremium: Flow<Boolean> = safeData.map { it[Keys.CACHED_PREMIUM] ?: false }

    override suspend fun setCachedPremium(premium: Boolean) {
        dataStore.edit { it[Keys.CACHED_PREMIUM] = premium }
    }

    override val debugPremium: Flow<Boolean> = safeData.map { it[Keys.DEBUG_PREMIUM] ?: false }

    override suspend fun setDebugPremium(on: Boolean) {
        dataStore.edit { it[Keys.DEBUG_PREMIUM] = on }
    }

    override val userProfile: Flow<UserProfile> = safeData.map { prefs ->
        UserProfile(
            name = prefs[Keys.PROFILE_NAME].orEmpty(),
            ageRange = AgeRange.fromStored(prefs[Keys.PROFILE_AGE]),
            goals = Goal.fromStored(prefs[Keys.PROFILE_GOALS].orEmpty()),
        )
    }

    override suspend fun setUserProfile(profile: UserProfile) {
        dataStore.edit { prefs ->
            val name = UserProfile.cleanName(profile.name)
            if (name.isEmpty()) prefs.remove(Keys.PROFILE_NAME) else prefs[Keys.PROFILE_NAME] = name
            val age = profile.ageRange
            if (age == null) prefs.remove(Keys.PROFILE_AGE) else prefs[Keys.PROFILE_AGE] = age.name
            prefs[Keys.PROFILE_GOALS] = profile.goals.map { it.name }.toSet()
        }
    }

    override val introductionDone: Flow<Boolean> = safeData.map { it[Keys.INTRO_DONE] ?: false }

    override val appTourDone: Flow<Boolean> = safeData.map { it[Keys.APP_TOUR_DONE] ?: false }

    override suspend fun setAppTourDone(done: Boolean) {
        dataStore.edit { it[Keys.APP_TOUR_DONE] = done }
    }

    override suspend fun setIntroductionDone() {
        dataStore.edit { it[Keys.INTRO_DONE] = true }
    }

    override val reviewCode: Flow<String?> = safeData.map { it[Keys.REVIEW_CODE] }

    override suspend fun setReviewCode(code: String?) {
        dataStore.edit { if (code == null) it.remove(Keys.REVIEW_CODE) else it[Keys.REVIEW_CODE] = code }
    }

    override val testerCode: Flow<TesterCode?> = safeData.map { prefs ->
        val code = prefs[Keys.TESTER_CODE] ?: return@map null
        TesterCode(code, prefs[Keys.TESTER_STARTED] ?: return@map null)
    }

    override suspend fun setTesterCode(code: TesterCode) {
        dataStore.edit {
            it[Keys.TESTER_CODE] = code.code
            it[Keys.TESTER_STARTED] = code.startedAtMillis
        }
    }

    override val seenJourneyStages: Flow<Set<String>> = safeData.map { it[Keys.SEEN_STAGES] ?: emptySet() }

    override suspend fun markJourneyStagesSeen(stages: Set<String>) {
        dataStore.edit { it[Keys.SEEN_STAGES] = (it[Keys.SEEN_STAGES] ?: emptySet()) + stages }
    }

    override val seenMilestones: Flow<Set<String>?> = safeData.map { it[Keys.SEEN_MILESTONES] }

    override suspend fun markMilestonesSeen(milestones: Set<String>) {
        dataStore.edit { it[Keys.SEEN_MILESTONES] = (it[Keys.SEEN_MILESTONES] ?: emptySet()) + milestones }
    }

    private object Keys {
        val CACHED_PREMIUM = booleanPreferencesKey("premium_cached")
        val DEBUG_PREMIUM = booleanPreferencesKey("premium_debug_preview")
        val REVIEW_CODE = stringPreferencesKey("premium_review_code")
        val TESTER_CODE = stringPreferencesKey("premium_tester_code")
        val TESTER_STARTED = longPreferencesKey("premium_tester_started")
        val PROFILE_NAME = stringPreferencesKey("profile_name")
        val PROFILE_AGE = stringPreferencesKey("profile_age_range")
        val PROFILE_GOALS = stringSetPreferencesKey("profile_goals")
        val INTRO_DONE = booleanPreferencesKey("introduction_done")
        val APP_TOUR_DONE = booleanPreferencesKey("app_tour_done")
        val SEEN_STAGES = stringSetPreferencesKey("journey_seen_stages")
        val SEEN_MILESTONES = stringSetPreferencesKey("milestones_seen")
        val DAILY_GOAL = intPreferencesKey("daily_goal_minutes")
        val R_DAILY_ON = booleanPreferencesKey("reminder_daily_on")
        val R_DAILY_TIME = intPreferencesKey("reminder_daily_minute_of_day")
        val R_DAILY_SKIP = booleanPreferencesKey("reminder_daily_skip_if_done")
        val R_EVENING_ON = booleanPreferencesKey("reminder_evening_on")
        val R_EVENING_TIME = intPreferencesKey("reminder_evening_minute_of_day")
        val R_WEEKLY_ON = booleanPreferencesKey("reminder_weekly_on")
        val R_ENCOURAGE_ON = booleanPreferencesKey("reminder_encourage_on")
        val LAST_ENCOURAGEMENT = longPreferencesKey("last_encouragement_epoch_day")
        val START_BELL = booleanPreferencesKey("timer_start_bell")
        val END_BELL = booleanPreferencesKey("timer_end_bell")
        val BACKGROUND_SOUND = stringPreferencesKey("timer_background_sound")
        val BELL_SOUND = stringPreferencesKey("timer_bell_sound")
        val VOICE_GUIDE = stringPreferencesKey("timer_voice_guide")
        val VOICE_VOLUME = floatPreferencesKey("timer_voice_volume")
        val FAVORITE_QUOTES = stringSetPreferencesKey("favorite_quote_ids")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val NIGHT_START = intPreferencesKey("night_start_hour")
        val NIGHT_END = intPreferencesKey("night_end_hour")
    }
}

/** The voice starts a little below full, so it can be turned both up and down. */
const val DEFAULT_VOICE_VOLUME = 0.9f
const val MIN_VOICE_VOLUME = 0f

/** A tester code as entered on this phone: Premium lasts a fixed time from [startedAtMillis]. */
data class TesterCode(val code: String, val startedAtMillis: Long)
