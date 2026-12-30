package com.tdvorak.nothingmodes.ui.screens

import android.content.Context
import com.tdvorak.nothingmodes.capabilities.localizedAodMode
import com.tdvorak.nothingmodes.capabilities.localizedClockSection
import com.tdvorak.nothingmodes.capabilities.localizedDndMode
import com.tdvorak.nothingmodes.capabilities.localizedLocationMode
import com.tdvorak.nothingmodes.capabilities.localizedMediaCommand
import com.tdvorak.nothingmodes.capabilities.localizedNightMode
import com.tdvorak.nothingmodes.capabilities.localizedPrivacySensor
import com.tdvorak.nothingmodes.capabilities.localizedScreenOrientation
import com.tdvorak.nothingmodes.capabilities.localizedSettingNamespace
import com.tdvorak.nothingmodes.capabilities.localizedSettingsScreen
import com.tdvorak.nothingmodes.capabilities.localizedVolumeStream
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.ActionErrorPolicy
import com.tdvorak.nothingmodes.engine.model.AodMode
import com.tdvorak.nothingmodes.engine.model.CalendarDirection
import com.tdvorak.nothingmodes.engine.model.CallState
import com.tdvorak.nothingmodes.engine.model.ChargerSource
import com.tdvorak.nothingmodes.engine.model.ClockSection
import com.tdvorak.nothingmodes.engine.model.CmpOp
import com.tdvorak.nothingmodes.engine.model.ConnMedium
import com.tdvorak.nothingmodes.engine.model.ConnState
import com.tdvorak.nothingmodes.engine.model.DndMode
import com.tdvorak.nothingmodes.engine.model.GateDirection
import com.tdvorak.nothingmodes.engine.model.GeofenceEndMode
import com.tdvorak.nothingmodes.engine.model.HttpMethod
import com.tdvorak.nothingmodes.engine.model.IntentExtraType
import com.tdvorak.nothingmodes.engine.model.IntentTarget
import com.tdvorak.nothingmodes.engine.model.LocationMode
import com.tdvorak.nothingmodes.engine.model.MediaCommand
import com.tdvorak.nothingmodes.engine.model.NightMode
import com.tdvorak.nothingmodes.engine.model.PhoneEvent
import com.tdvorak.nothingmodes.engine.model.PrivacySensor
import com.tdvorak.nothingmodes.engine.model.ScreenOrientation
import com.tdvorak.nothingmodes.engine.model.ScreenState
import com.tdvorak.nothingmodes.engine.model.SettingNamespace
import com.tdvorak.nothingmodes.engine.model.SettingsScreen
import com.tdvorak.nothingmodes.engine.model.SolarEvent
import com.tdvorak.nothingmodes.engine.model.SpeechStream
import com.tdvorak.nothingmodes.engine.model.TextMatchMode
import com.tdvorak.nothingmodes.engine.model.Transition
import com.tdvorak.nothingmodes.engine.model.VolumeStream
import com.tdvorak.nothingmodes.strings.R as StringsR

/** Localized display label for any supported engine enum value. */
fun localizedEnumLabel(
    context: Context,
    value: Enum<*>,
): String =
    when (value) {
        is DndMode -> localizedDndMode(context, value)
        is NightMode -> localizedNightMode(context, value)
        is AodMode -> localizedAodMode(context, value)
        is VolumeStream -> localizedVolumeStream(context, value)
        is SettingNamespace -> localizedSettingNamespace(context, value)
        is LocationMode -> localizedLocationMode(context, value)
        is SettingsScreen -> localizedSettingsScreen(context, value)
        is ScreenOrientation -> localizedScreenOrientation(context, value)
        is MediaCommand -> localizedMediaCommand(context, value)
        is PrivacySensor -> localizedPrivacySensor(context, value)
        is ClockSection -> localizedClockSection(context, value)
        is CmpOp ->
            context.getString(
                when (value) {
                    CmpOp.EQ -> StringsR.string.enum_cmp_eq
                    CmpOp.NEQ -> StringsR.string.enum_cmp_neq
                    CmpOp.GT -> StringsR.string.enum_cmp_gt
                    CmpOp.LT -> StringsR.string.enum_cmp_lt
                    CmpOp.GTE -> StringsR.string.enum_cmp_gte
                    CmpOp.LTE -> StringsR.string.enum_cmp_lte
                    CmpOp.CONTAINS -> StringsR.string.enum_cmp_contains
                },
            )
        is ScreenState ->
            context.getString(
                when (value) {
                    ScreenState.ON -> StringsR.string.enum_screen_on
                    ScreenState.OFF -> StringsR.string.enum_screen_off
                },
            )
        is ChargerSource ->
            context.getString(
                when (value) {
                    ChargerSource.AC -> StringsR.string.enum_charger_ac
                    ChargerSource.USB -> StringsR.string.enum_charger_usb
                    ChargerSource.WIRELESS -> StringsR.string.enum_charger_wireless
                    ChargerSource.DOCK -> StringsR.string.enum_charger_dock
                },
            )
        is ConnMedium ->
            context.getString(
                when (value) {
                    ConnMedium.WIFI -> StringsR.string.enum_conn_wifi
                    ConnMedium.BT -> StringsR.string.enum_conn_bt
                    ConnMedium.POWER -> StringsR.string.enum_conn_power
                    ConnMedium.AIRPLANE -> StringsR.string.enum_conn_airplane
                },
            )
        is ConnState ->
            context.getString(
                when (value) {
                    ConnState.CONNECTED -> StringsR.string.enum_conn_connected
                    ConnState.DISCONNECTED -> StringsR.string.enum_conn_disconnected
                },
            )
        is Transition ->
            context.getString(
                when (value) {
                    Transition.ENTER -> StringsR.string.enum_transition_enter
                    Transition.EXIT -> StringsR.string.enum_transition_exit
                    Transition.DWELL -> StringsR.string.enum_transition_dwell
                },
            )
        is GateDirection ->
            context.getString(
                when (value) {
                    GateDirection.INSIDE -> StringsR.string.enum_gate_inside
                    GateDirection.OUTSIDE -> StringsR.string.enum_gate_outside
                },
            )
        is GeofenceEndMode ->
            context.getString(
                when (value) {
                    GeofenceEndMode.MANUAL -> StringsR.string.enum_geofence_end_manual
                    GeofenceEndMode.ON_EXIT -> StringsR.string.enum_geofence_end_on_exit
                    GeofenceEndMode.GATED -> StringsR.string.enum_geofence_end_gated
                },
            )
        is CalendarDirection ->
            context.getString(
                when (value) {
                    CalendarDirection.START -> StringsR.string.enum_cal_start
                    CalendarDirection.END -> StringsR.string.enum_cal_end
                },
            )
        is SpeechStream ->
            context.getString(
                when (value) {
                    SpeechStream.MEDIA -> StringsR.string.enum_speech_media
                    SpeechStream.ALARM -> StringsR.string.enum_speech_alarm
                    SpeechStream.NOTIFICATION -> StringsR.string.enum_speech_notification
                    SpeechStream.RINGTONE -> StringsR.string.enum_speech_ringtone
                    SpeechStream.CALL -> StringsR.string.enum_speech_call
                    SpeechStream.SYSTEM -> StringsR.string.enum_speech_system
                    SpeechStream.ACCESSIBILITY -> StringsR.string.enum_speech_accessibility
                },
            )
        is IntentExtraType ->
            context.getString(
                when (value) {
                    IntentExtraType.STRING -> StringsR.string.enum_extra_string
                    IntentExtraType.INT -> StringsR.string.enum_extra_int
                    IntentExtraType.LONG -> StringsR.string.enum_extra_long
                    IntentExtraType.FLOAT -> StringsR.string.enum_extra_float
                    IntentExtraType.DOUBLE -> StringsR.string.enum_extra_double
                    IntentExtraType.BOOLEAN -> StringsR.string.enum_extra_boolean
                },
            )
        is IntentTarget ->
            context.getString(
                when (value) {
                    IntentTarget.BROADCAST -> StringsR.string.enum_intent_target_broadcast
                    IntentTarget.ACTIVITY -> StringsR.string.enum_intent_target_activity
                    IntentTarget.SERVICE -> StringsR.string.enum_intent_target_service
                },
            )
        is Action.TextTransformType ->
            context.getString(
                when (value) {
                    Action.TextTransformType.UPPERCASE -> StringsR.string.enum_transform_uppercase
                    Action.TextTransformType.LOWERCASE -> StringsR.string.enum_transform_lowercase
                    Action.TextTransformType.TRIM -> StringsR.string.enum_transform_trim
                    Action.TextTransformType.CAPITALIZE -> StringsR.string.enum_transform_capitalize
                },
            )
        is HttpMethod ->
            context.getString(
                when (value) {
                    HttpMethod.GET -> StringsR.string.enum_http_get
                    HttpMethod.POST -> StringsR.string.enum_http_post
                    HttpMethod.PUT -> StringsR.string.enum_http_put
                    HttpMethod.DELETE -> StringsR.string.enum_http_delete
                },
            )
        is TextMatchMode ->
            context.getString(
                when (value) {
                    TextMatchMode.CONTAINS -> StringsR.string.enum_text_match_contains
                    TextMatchMode.EXACT -> StringsR.string.enum_text_match_exact
                    TextMatchMode.REGEX -> StringsR.string.enum_text_match_regex
                },
            )
        is PhoneEvent ->
            context.getString(
                when (value) {
                    PhoneEvent.INCOMING_CALL -> StringsR.string.enum_phone_incoming_call
                    PhoneEvent.CALL_ENDED -> StringsR.string.enum_phone_call_ended
                    PhoneEvent.SMS_RECEIVED -> StringsR.string.enum_phone_sms_received
                },
            )
        is CallState ->
            context.getString(
                when (value) {
                    CallState.IDLE -> StringsR.string.enum_call_idle
                    CallState.INCOMING -> StringsR.string.enum_call_incoming
                    CallState.ACTIVE -> StringsR.string.enum_call_active
                    CallState.ENDED -> StringsR.string.enum_call_ended
                },
            )
        is SolarEvent ->
            context.getString(
                when (value) {
                    SolarEvent.SUNRISE -> StringsR.string.enum_solar_sunrise
                    SolarEvent.SUNSET -> StringsR.string.enum_solar_sunset
                },
            )
        is ActionErrorPolicy ->
            context.getString(
                when (value) {
                    ActionErrorPolicy.CONTINUE -> StringsR.string.enum_error_continue
                    ActionErrorPolicy.RETRY_ONCE -> StringsR.string.enum_error_retry_once
                    ActionErrorPolicy.STOP -> StringsR.string.enum_error_stop
                },
            )
        is ConditionMode ->
            context.getString(
                when (value) {
                    ConditionMode.ALL -> StringsR.string.cond_mode_all
                    ConditionMode.ANY -> StringsR.string.cond_mode_any
                    ConditionMode.NONE -> StringsR.string.cond_mode_none
                },
            )
        else -> value.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
    }
