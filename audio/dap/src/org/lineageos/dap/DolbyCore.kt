/*
 * Copyright (C) 2022 The LineageOS Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.lineageos.dap

import android.content.Context
import android.media.audiofx.AudioEffect
import android.util.Log
import androidx.preference.PreferenceManager
import java.util.UUID
import org.lineageos.dap.DolbyFragment.Companion.PREF_DOLBY_ENABLE
import org.lineageos.dap.DolbyFragment.Companion.PREF_DOLBY_MODES

object DolbyCore {
    private const val TAG = "SamsungDAP"

    private const val EFFECT_PARAM_PROFILE = 0
    private const val EFFECT_PARAM_REVERT_SPECIFIC_PARAMS = 12
    private const val EFFECT_PARAM_EFF_ENAB = 19
    private const val EFFECT_PARAM_CONTENT_PROC_ENABLE = 21
    private const val EFFECT_PARAM_CONTENT_TYPE = 26

    // dap_proxy in audio_effects.xml
    private val EFFECT_UUID_DAP = UUID.fromString("9d4921da-8225-4f29-aefa-39537a04bcaa")

    const val PROFILE_AUTO = 0
    const val PROFILE_MOVIE = 1
    const val PROFILE_MUSIC = 2
    const val PROFILE_VOICE = 3
    const val PROFILE_GAME = 4
    const val PROFILE_OFF = 5
    const val PROFILE_GAME_1 = 6
    const val PROFILE_GAME_2 = 7
    const val PROFILE_SPACIAL_AUDIO = 8

    private var audioEffect: AudioEffect? = null
    private var enabled = false
    private var profile = PROFILE_AUTO

    fun init(context: Context) {
        if (audioEffect != null) return
        val sharedPrefs = PreferenceManager.getDefaultSharedPreferences(context)
        enabled = sharedPrefs.getBoolean(PREF_DOLBY_ENABLE, false)
        profile =
            PREF_DOLBY_MODES.entries.firstOrNull { sharedPrefs.getBoolean(it.key, false) }?.value
                ?: PROFILE_AUTO
        updateEffect()
    }

    fun getProfile() = profile

    fun getProfileName(context: Context): String {
        val resourceName = PREF_DOLBY_MODES.filter { it.value == profile }.keys.first()

        return context.resources.getString(
            context.resources.getIdentifier(resourceName, "string", context.packageName)
        )
    }

    fun setProfile(profile: Int) {
        if (this.profile == profile) return
        this.profile = profile
        audioEffect?.let { applyProfile(it) }
    }

    fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
        updateEffect()
    }

    fun isEnabled() = enabled

    // per-session attachment mutes output in all modes (including PROFILE_OFF) on android 17
    private fun updateEffect() {
        if (!enabled) {
            audioEffect?.release()
            audioEffect = null
            return
        }
        if (audioEffect != null) return
        try {
            val effect = AudioEffect(AudioEffect.EFFECT_TYPE_NULL, EFFECT_UUID_DAP, 0, 0)
            audioEffect = effect
            applyProfile(effect)
        } catch (e: RuntimeException) {
            Log.e(TAG, "failed to attach to output mix", e)
        }
    }

    private fun applyProfile(effect: AudioEffect) {
        try {
            effect.setEnabled(true)
            effect.setParameter(EFFECT_PARAM_EFF_ENAB, 1)
            effect.setParameter(EFFECT_PARAM_PROFILE, profile)
            effect.setParameter(EFFECT_PARAM_REVERT_SPECIFIC_PARAMS, 0)
            effect.setParameter(EFFECT_PARAM_CONTENT_PROC_ENABLE, 1)
            effect.setParameter(EFFECT_PARAM_CONTENT_TYPE, 0)
        } catch (e: RuntimeException) {
            Log.e(TAG, "failed to apply profile", e)
        }
    }
}
