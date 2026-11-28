package hu.ait.weatherinfo.ui.theme

import com.google.android.gms.maps.model.MapStyleOptions

/**
 * Map styles that match the paper / ink theme: flat, two-tone, almost like a printed map.
 * Icons and most labels are hidden so the map stays calm.
 * Styles are JSON: each rule picks map features and sets their colors.
 */
object MapStyles {

    private const val PAPER = """
    [
      {"elementType":"geometry","stylers":[{"color":"#ebe6da"}]},
      {"elementType":"labels.icon","stylers":[{"visibility":"off"}]},
      {"elementType":"labels.text.fill","stylers":[{"color":"#6b655b"}]},
      {"elementType":"labels.text.stroke","stylers":[{"color":"#f3efe6"}]},
      {"featureType":"administrative","elementType":"geometry","stylers":[{"visibility":"off"}]},
      {"featureType":"administrative.locality","elementType":"labels.text.fill","stylers":[{"color":"#15130f"}]},
      {"featureType":"poi","stylers":[{"visibility":"off"}]},
      {"featureType":"transit","stylers":[{"visibility":"off"}]},
      {"featureType":"road","elementType":"geometry","stylers":[{"color":"#f8f5ee"}]},
      {"featureType":"road","elementType":"labels","stylers":[{"visibility":"off"}]},
      {"featureType":"road.highway","elementType":"geometry","stylers":[{"color":"#dfd8c9"}]},
      {"featureType":"water","elementType":"geometry","stylers":[{"color":"#b9d0cf"}]},
      {"featureType":"landscape.natural","elementType":"geometry","stylers":[{"color":"#e4ddcf"}]}
    ]
    """

    private const val INK = """
    [
      {"elementType":"geometry","stylers":[{"color":"#1f1d1a"}]},
      {"elementType":"labels.icon","stylers":[{"visibility":"off"}]},
      {"elementType":"labels.text.fill","stylers":[{"color":"#a39c90"}]},
      {"elementType":"labels.text.stroke","stylers":[{"color":"#15130f"}]},
      {"featureType":"administrative","elementType":"geometry","stylers":[{"visibility":"off"}]},
      {"featureType":"administrative.locality","elementType":"labels.text.fill","stylers":[{"color":"#f3efe6"}]},
      {"featureType":"poi","stylers":[{"visibility":"off"}]},
      {"featureType":"transit","stylers":[{"visibility":"off"}]},
      {"featureType":"road","elementType":"geometry","stylers":[{"color":"#2c2925"}]},
      {"featureType":"road","elementType":"labels","stylers":[{"visibility":"off"}]},
      {"featureType":"road.highway","elementType":"geometry","stylers":[{"color":"#36322d"}]},
      {"featureType":"water","elementType":"geometry","stylers":[{"color":"#0f2a2a"}]},
      {"featureType":"landscape.natural","elementType":"geometry","stylers":[{"color":"#1a1816"}]}
    ]
    """

    fun forTheme(darkTheme: Boolean): MapStyleOptions = MapStyleOptions(if (darkTheme) INK else PAPER)
}
