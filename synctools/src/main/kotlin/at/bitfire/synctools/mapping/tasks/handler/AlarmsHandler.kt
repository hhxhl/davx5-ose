/*
 * Copyright © All Contributors. See LICENSE and AUTHORS in the root directory for details.
 */

package at.bitfire.synctools.mapping.tasks.handler

import android.content.ContentValues
import android.content.Entity
import at.bitfire.synctools.icalendar.plusAssign
import at.bitfire.synctools.icalendar.propertyListOf
import at.bitfire.synctools.mapping.tasks.mimeType
import at.bitfire.synctools.storage.TaskProvider
import at.bitfire.synctools.storage.tasks.DmfsTasksContract
import net.fortuna.ical4j.model.Property
import net.fortuna.ical4j.model.component.VAlarm
import net.fortuna.ical4j.model.component.VToDo
import net.fortuna.ical4j.model.parameter.Related
import net.fortuna.ical4j.model.property.Action
import net.fortuna.ical4j.model.property.Description
import net.fortuna.ical4j.model.property.Summary
import net.fortuna.ical4j.model.property.Trigger
import org.dmfs.tasks.contract.TaskContract.Property.Alarm
import java.time.Duration
import java.time.Instant
import kotlin.jvm.optionals.getOrNull

class AlarmsHandler(
    private val providerName: TaskProvider.ProviderName? = null
) : DmfsTaskEntityHandler {

    override fun process(from: Entity, main: Entity, to: VToDo) {
        val summary = to.getProperty<Summary>(Property.SUMMARY).getOrNull()?.value
        for (row in from.subValues.filter { it.mimeType == Alarm.CONTENT_ITEM_TYPE }) {
            processAlarm(row.values, summary, to)
        }
    }

    private fun processAlarm(values: ContentValues, summary: String?, to: VToDo) {
        val absolute = if (providerName == TaskProvider.ProviderName.Etar)
            values.getAsLong(DmfsTasksContract.ETAR_ABSOLUTE_ALARM)
        else
            null
        val trigger = if (absolute != null)
            Trigger(Instant.ofEpochMilli(absolute))
        else {
            val minutes = values.getAsLong(Alarm.MINUTES_BEFORE) ?: return
            Trigger(Duration.ofMinutes(-minutes)).let {
                when (values.getAsInteger(Alarm.REFERENCE)) {
                    Alarm.ALARM_REFERENCE_START_DATE -> it.add(Related.START)
                    Alarm.ALARM_REFERENCE_DUE_DATE -> it.add(Related.END)
                    else -> it
                }
            }
        }
        var props = propertyListOf(
            trigger,
            Action(
                when (values.getAsInteger(Alarm.ALARM_TYPE)) {
                    Alarm.ALARM_TYPE_EMAIL -> Action.VALUE_EMAIL
                    Alarm.ALARM_TYPE_SOUND -> Action.VALUE_AUDIO
                    // show alarm by default
                    else -> Action.VALUE_DISPLAY
                }
            )
        )

        // If the alarm has a message, use it as description. Otherwise, use the task summary if any.
        (values.getAsString(Alarm.MESSAGE) ?: summary)?.let { props = props.add(Description(it)) }

        to += VAlarm(props)
    }

}
