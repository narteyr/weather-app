package hu.ait.weatherinfo.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.currentState
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import hu.ait.weatherinfo.MainActivity

/** What the worker saves for the widgets to draw. */
object WidgetKeys {
    val CITY = stringPreferencesKey("city")
    val TEMP = intPreferencesKey("temp")
    val HIGH = intPreferencesKey("high")
    val LOW = intPreferencesKey("low")
    val CONDITION = stringPreferencesKey("condition")            // "Overcast clouds"
    val CONDITION_MAIN = stringPreferencesKey("condition_main")  // "Clouds": picks the color
    val ICON = stringPreferencesKey("icon")                      // "04d": day or night
    val HEADLINE = stringPreferencesKey("headline")              // "Rain from 16:00, take an umbrella"
    val FEELS_LIKE = intPreferencesKey("feels_like")
    val HUMIDITY = intPreferencesKey("humidity")
    val WIND_KMH = intPreferencesKey("wind_kmh")
    val SUNRISE = stringPreferencesKey("sunrise")
    val SUNSET = stringPreferencesKey("sunset")
    val UPDATED_AT = longPreferencesKey("updated_at")

    fun read(state: Preferences): WidgetData? {
        val city = state[CITY] ?: return null
        return WidgetData(
            city = city,
            temp = state[TEMP] ?: 0,
            high = state[HIGH] ?: 0,
            low = state[LOW] ?: 0,
            condition = state[CONDITION] ?: "",
            conditionMain = state[CONDITION_MAIN] ?: "",
            icon = state[ICON] ?: "",
            headline = state[HEADLINE],
            feelsLike = state[FEELS_LIKE] ?: 0,
            humidity = state[HUMIDITY] ?: 0,
            windKmh = state[WIND_KMH] ?: 0,
            sunrise = state[SUNRISE] ?: "--",
            sunset = state[SUNSET] ?: "--",
        )
    }
}

/**
 * The Tintcast widgets. Each one draws the card as an image (see [WidgetRenderer]) at exactly
 * the size the user gave it, so it matches the app. Tapping opens Tintcast.
 */
abstract class TintcastWidget(private val variant: WidgetVariant) : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    // Exact: redraw for the real size (and orientation) instead of picking from fixed layouts
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent { WidgetContent(variant) }
    }
}

class SmallTintcastWidget : TintcastWidget(WidgetVariant.SMALL)
class MediumTintcastWidget : TintcastWidget(WidgetVariant.MEDIUM)
class LargeTintcastWidget : TintcastWidget(WidgetVariant.LARGE)

/** Shared receiver logic: start refreshes with the first widget, stop after the last one. */
abstract class TintcastWidgetReceiver : GlanceAppWidgetReceiver() {

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetUpdater.start(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        // Called when the last widget of THIS size is removed; other sizes may still be placed
        if (!anyTintcastWidgets(context)) WidgetUpdater.stop(context)
    }

    // A widget was added: fill it with fresh weather
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        WidgetUpdater.refreshNow(context)
    }
}

class SmallTintcastWidgetReceiver : TintcastWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SmallTintcastWidget()
}

class MediumTintcastWidgetReceiver : TintcastWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MediumTintcastWidget()
}

class LargeTintcastWidgetReceiver : TintcastWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LargeTintcastWidget()
}

private fun anyTintcastWidgets(context: Context): Boolean {
    val manager = AppWidgetManager.getInstance(context)
    return listOf(
        SmallTintcastWidgetReceiver::class.java,
        MediumTintcastWidgetReceiver::class.java,
        LargeTintcastWidgetReceiver::class.java,
    ).any { manager.getAppWidgetIds(ComponentName(context, it)).isNotEmpty() }
}


@Composable
private fun WidgetContent(variant: WidgetVariant) {
    val context = LocalContext.current
    val size = LocalSize.current
    val data = WidgetKeys.read(currentState<Preferences>())

    val image = remember(data, size, variant) {
        WidgetRenderer.render(context, data, variant, size.width.value, size.height.value)
    }

    Image(
        provider = ImageProvider(image),
        // Read out by screen readers, since the text is part of the image
        contentDescription = data?.let { "${it.city}, ${it.temp}°, ${it.condition}. ${it.headline ?: ""}" },
        contentScale = ContentScale.FillBounds,
        modifier = GlanceModifier
            .fillMaxSize()
            .clickable(actionStartActivity<MainActivity>())
    )
}
