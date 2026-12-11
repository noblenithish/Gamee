package com.example.narrative

import com.example.data.BiomeRegion
import com.example.data.WeatherType

data class JournalEntry(
    val id: String,
    val chapterNumber: Int,
    val title: String,
    val locationLabel: String,
    val fatherDate: String,
    val fatherExcerpt: String,
    val adrianReflection: String,
    val cutsceneMood: String = "Golden light across the open road",
    val triggerMile: Float = 0f
)

data class KeepsakeItem(
    val id: String,
    val title: String,
    val origin: String,
    val description: String
)

data class EventChoice(
    val id: String,
    val label: String,
    val outcomeText: String,
    val fuelDelta: Float = 0f,
    val conditionDelta: Float = 0f,
    val tyreDelta: Float = 0f,
    val calmDelta: Float = 0f,
    val timeAdvanceHours: Float = 0f,
    val unlockJournalId: String? = null,
    val grantKeepsakeId: String? = null,
    val triggerWeather: WeatherType? = null
)

data class RoadsideEvent(
    val id: String,
    val title: String,
    val categoryLabel: String,
    val biome: BiomeRegion?,
    val minMile: Float,
    val maxMile: Float,
    val isOptional: Boolean = true,
    val promptText: String,
    val atmosphericNote: String,
    val mayaCallout: String,
    val choices: List<EventChoice>
)

data class RadioStation(
    val index: Int,
    val frequency: String,
    val name: String,
    val moodLabel: String,
    val playsMusic: Boolean,
    val broadcasts: List<String>
)

data class MapPointOfInterest(
    val id: String,
    val name: String,
    val mile: Float,
    val biome: BiomeRegion,
    val kind: PoiKind,
    val description: String,
    val inspectionNote: String
)

enum class PoiKind(val label: String) {
    CAMPSITE("Lakeside Camp"),
    VIEWPOINT("Scenic Overlook"),
    CAFE("Roadside Café"),
    FUEL_STOP("Service Pull-Off"),
    LANDMARK("Quiet Landmark"),
    HOME("Home")
}

object NarrativeCatalog {

    val journalEntries: List<JournalEntry> = listOf(
        JournalEntry(
            id = "entry_01",
            chapterNumber = 1,
            title = "Keys on the Workbench",
            locationLabel = "Mile 0 · Pinewood Outskirts",
            fatherDate = "October 14, 2009",
            fatherExcerpt = "Replaced the alternator belt and oiled the cedar table latch. If a road ever feels too loud in your head, take the old camper north until the pines drown out the clock.",
            adrianReflection = "I found this tucked under the passenger seat two weeks after I quit my job. The engine still turns over on the second try—just like he always promised.",
            cutsceneMood = "Cedar pines & fresh morning coffee",
            triggerMile = 0f
        ),
        JournalEntry(
            id = "entry_02",
            chapterNumber = 2,
            title = "Still Water at Pinewood Lake",
            locationLabel = "Mile 12 · Pinewood Valley",
            fatherDate = "October 16, 2009",
            fatherExcerpt = "Parked ten yards from the water before dusk. Made black coffee on the little propane burner and watched mist rise off the pine needles. Nobody needed anything from me tonight.",
            adrianReflection = "For the first time in months, my shoulders dropped away from my ears. Maybe slowing down isn't giving up.",
            cutsceneMood = "Mirror-still lake beneath evening mist",
            triggerMile = 12f
        ),
        JournalEntry(
            id = "entry_03",
            chapterNumber = 3,
            title = "Above the Timberline",
            locationLabel = "Mile 35 · Suncrest Pass",
            fatherDate = "October 19, 2009",
            fatherExcerpt = "Second gear all the way up the switchbacks. The old radiator complained, so we pulled off and watched hawks ride the warm air above the valley. Adrian would love this view someday.",
            adrianReflection = "He wrote my name in the margin here. I didn't know he was picturing me on this ridge.",
            cutsceneMood = "Granite switchbacks & soaring alpine wind",
            triggerMile = 35f
        ),
        JournalEntry(
            id = "entry_04",
            chapterNumber = 4,
            title = "Salt Mist & Warm Pie",
            locationLabel = "Mile 58 · Amber Coast Highway",
            fatherDate = "October 22, 2009",
            fatherExcerpt = "Rain came in sideways off the Pacific. Stopped at a six-stool diner called The Lantern where the waitress refilled my thermos without charging. Good people still keep lights on at the edge of the map.",
            adrianReflection = "The highway feels less lonely when you realize how many strangers are quietly rooting for each other.",
            cutsceneMood = "Amber diner glow above rolling coastal surf",
            triggerMile = 58f
        ),
        JournalEntry(
            id = "entry_05",
            chapterNumber = 5,
            title = "The Silent Radio",
            locationLabel = "Mile 82 · Red Mesa Flats",
            fatherDate = "October 25, 2009",
            fatherExcerpt = "Forty miles without another headlight. Left the radio off and listened to the wind tap the awning. Out here, grief doesn't vanish—it just finally has room to breathe.",
            adrianReflection = "I spent two years running from quiet rooms. Out in the red desert, the silence actually feels kind.",
            cutsceneMood = "Terracotta mesas under vast amber dusk",
            triggerMile = 82f
        ),
        JournalEntry(
            id = "entry_06",
            chapterNumber = 6,
            title = "Lanterns Along the Creek",
            locationLabel = "Mile 104 · Whispering Mill",
            fatherDate = "October 27, 2009",
            fatherExcerpt = "Crossed the old stone bridge before twilight. Kids were racing paper boats downstream while the mill bell rang six. I finally understood why people build porches facing west.",
            adrianReflection = "Maya smiled when she read this page aloud. It feels less like chasing a ghost now, and more like keeping a promise.",
            cutsceneMood = "Golden twilight over countryside orchards",
            triggerMile = 104f
        ),
        JournalEntry(
            id = "entry_07",
            chapterNumber = 7,
            title = "The Unfinished Page",
            locationLabel = "Mile 116 · Homeward Hollow",
            fatherDate = "October 28, 2009",
            fatherExcerpt = "Had to turn back early before the valley snow closed the pass. Leaving the last five pages blank. Whoever drives this old camper next—finish the last mile for both of us.",
            adrianReflection = "I'm not returning to the life that burned me out. I'm returning as someone who finally remembers how to live.",
            cutsceneMood = "Porch light waiting at the end of the lane",
            triggerMile = 116f
        )
    )

    val keepsakes: List<KeepsakeItem> = listOf(
        KeepsakeItem(
            id = "fathers_journal",
            title = "Father's Road Journal",
            origin = "Glovebox · Mile 0",
            description = "A weathered leather notebook filled with penciled maps, coffee rings, and unfinished pages."
        ),
        KeepsakeItem(
            id = "brass_compass",
            title = "Engraved Brass Compass",
            origin = "Pinewood Overlook · Mile 11",
            description = "Scratched on the lid: 'Not lost—just taking the scenic route.'"
        ),
        KeepsakeItem(
            id = "cassette_tape",
            title = "Cassette: 'For the Long Miles'",
            origin = "Suncrest Pass · Mile 34",
            description = "Hand-labeled mixtape of gentle acoustic guitar recordings and a short voice memo at the end."
        ),
        KeepsakeItem(
            id = "cafe_matchbook",
            title = "The Lantern Café Matchbook",
            origin = "Amber Coast Highway · Mile 58",
            description = "Still smells faintly of cedar smoke and cinnamon pie. A phone number from 2009 is scribbled inside."
        ),
        KeepsakeItem(
            id = "pine_polaroid",
            title = "Faded Polaroid of the RV",
            origin = "Abandoned Desert Outpost · Mile 81",
            description = "Your father leaning against this very camper at sunset, smiling with a tin mug in hand."
        ),
        KeepsakeItem(
            id = "stone_lantern_charm",
            title = "Carved Cedar Keychain",
            origin = "Whispering Mill · Mile 104",
            description = "Whittled by an old bridge carpenter—shaped like a tiny pine tree."
        ),
        KeepsakeItem(
            id = "dog_bandana",
            title = "Red Plaid Bandana",
            origin = "Homeward Hollow · Mile 112",
            description = "Left behind by the friendly shepherd's owner as a thank-you along with a jar of wildflower honey."
        )
    )

    val radioStations: List<RadioStation> = listOf(
        RadioStation(
            index = 0,
            frequency = "88.3 FM",
            name = "Pine Ridge Public",
            moodLabel = "Stories & Weather",
            playsMusic = true,
            broadcasts = listOf(
                "\"...clear evening across Pinewood Valley. If you're driving north tonight, take the curves slow and watch for elk near mile twelve.\"",
                "\"A listener from the coast writes: 'My father left me an old map with every good coffee stop circled in red.' Here's to the roads we inherit.\"",
                "\"Marine fog drifting onto Amber Highway before midnight. Keep your low beams warm and your kettle full, travelers.\"",
                "\"Midnight letter from a retired lighthouse keeper: 'You don't have to fix your whole life in one day. Just reach the next milepost safely.'\""
            )
        ),
        RadioStation(
            index = 1,
            frequency = "94.7 FM",
            name = "Highway Acoustic",
            moodLabel = "Warm Guitar & Quiet",
            playsMusic = true,
            broadcasts = listOf(
                "♪ Warm fingerpicked acoustic chords drifting between stretches of peaceful highway silence... ♪",
                "\"No commercials tonight on 94.7—just cedar wind, open asphalt, and a few quiet chords for the long drive.\"",
                "♪ Soft twilight harmonica and slow acoustic notes fading gently into the road hum... ♪"
            )
        ),
        RadioStation(
            index = 2,
            frequency = "101.5 FM",
            name = "Driftwood Dispatch",
            moodLabel = "Late-Night Voices",
            playsMusic = false,
            broadcasts = listOf(
                "\"Calling any southbound camper near Suncrest—the overlook gravel is dry and the sunset's worth ten minutes of your time.\"",
                "\"Red Mesa weather check: dry air, starlight visibility thirty miles. Good night to park and look straight up.\"",
                "\"Static softens into a familiar voice from an old tape archive: 'Every long journey eventually bends back toward home.'\""
            )
        ),
        RadioStation(
            index = 3,
            frequency = "OFF",
            name = "Radio Off",
            moodLabel = "Pure Ambience & Silence",
            playsMusic = false,
            broadcasts = listOf(
                "Only the hum of the engine, tyres on asphalt, and the wind outside."
            )
        )
    )

    val pointsOfInterest: List<MapPointOfInterest> = listOf(
        MapPointOfInterest(
            id = "poi_pine_lake",
            name = "Pinewood Lakeside Camp",
            mile = 11.5f,
            biome = BiomeRegion.PINEWOOD_VALLEY,
            kind = PoiKind.CAMPSITE,
            description = "A quiet cedar clearing beside mirror-still alpine water.",
            inspectionNote = "A ring of fire-warmed stones sits by the shore. Someone stacked dry kindling neatly under a tarp."
        ),
        MapPointOfInterest(
            id = "poi_pine_bridge",
            name = "Cedar Gorge Bridge",
            mile = 15.6f,
            biome = BiomeRegion.PINEWOOD_VALLEY,
            kind = PoiKind.LANDMARK,
            description = "A weathered timber-and-steel span crossing the sunlit pine gorge.",
            inspectionNote = "Mist curls up from the stream below while blue jays call across the trestle."
        ),
        MapPointOfInterest(
            id = "poi_timberline_fuel",
            name = "Foothills Service Pull-Off",
            mile = 21.0f,
            biome = BiomeRegion.PINEWOOD_VALLEY,
            kind = PoiKind.FUEL_STOP,
            description = "An old pine-shingle filling station before the steep mountain climb.",
            inspectionNote = "An enamel sign reads 'Check Coolant & Fuel Before Suncrest Pass.'"
        ),
        MapPointOfInterest(
            id = "poi_suncrest_view",
            name = "Suncrest Eagle Overlook",
            mile = 34.5f,
            biome = BiomeRegion.SUNCREST_PASS,
            kind = PoiKind.VIEWPOINT,
            description = "A high stone pull-off with panoramic views of the golden ridge.",
            inspectionNote = "Carved gently into the wooden railing: 'R.M. — Oct 2009.' Your father stood in this exact spot."
        ),
        MapPointOfInterest(
            id = "poi_summit_camp",
            name = "High Ridge Camp Clearing",
            mile = 44.0f,
            biome = BiomeRegion.SUNCREST_PASS,
            kind = PoiKind.CAMPSITE,
            description = "A sheltered granite saddle looking down toward the distant Pacific mist.",
            inspectionNote = "Crisp mountain air smells of fir resin and cold stone."
        ),
        MapPointOfInterest(
            id = "poi_lantern_cafe",
            name = "The Lantern Roadside Café",
            mile = 56.5f,
            biome = BiomeRegion.AMBER_COAST,
            kind = PoiKind.CAFE,
            description = "A warm timber diner perched above the misty coastal cliffs.",
            inspectionNote = "Warm amber light spills across wet gravel. The chalkboard outside reads: 'Fresh Coffee · Apple Pie · No Rush.'"
        ),
        MapPointOfInterest(
            id = "poi_driftwood_overlook",
            name = "Driftwood Headlands",
            mile = 67.0f,
            biome = BiomeRegion.AMBER_COAST,
            kind = PoiKind.VIEWPOINT,
            description = "A sea-breeze pull-off overlooking silver waves and sea stacks.",
            inspectionNote = "Salt spray shimmers in the low afternoon sun."
        ),
        MapPointOfInterest(
            id = "poi_mesa_outpost",
            name = "Red Mesa Fuel & Outpost",
            mile = 80.5f,
            biome = BiomeRegion.RED_MESA,
            kind = PoiKind.FUEL_STOP,
            description = "A weathered desert station with a working self-serve pump and shaded porch.",
            inspectionNote = "Wind chimes clink softly under the tin awning. The old red fuel pump hums steadily."
        ),
        MapPointOfInterest(
            id = "poi_starlight_arch",
            name = "Starlight Canyon Arch",
            mile = 91.5f,
            biome = BiomeRegion.RED_MESA,
            kind = PoiKind.LANDMARK,
            description = "A towering red sandstone span glowing orange at dusk.",
            inspectionNote = "The desert wind hums softly through the sandstone arch."
        ),
        MapPointOfInterest(
            id = "poi_whispering_mill",
            name = "Whispering Mill Village",
            mile = 104.0f,
            biome = BiomeRegion.HOMEWARD_HOLLOW,
            kind = PoiKind.CAFE,
            description = "A quiet riverside hamlet with cider stands and golden maples.",
            inspectionNote = "Warm bakery bread scents the country breeze."
        ),
        MapPointOfInterest(
            id = "poi_hollow_home",
            name = "Homeward Hollow Cottage",
            mile = 117.5f,
            biome = BiomeRegion.HOMEWARD_HOLLOW,
            kind = PoiKind.HOME,
            description = "The quiet countryside lane leading back to the porch light waiting for you.",
            inspectionNote = "Warm lights glow behind familiar windows. The last mile is finally behind you."
        )
    )

    // Flow-friendly roadside events spaced cleanly across 120 miles so long peaceful stretches remain intact.
    val roadsideEvents: List<RoadsideEvent> = listOf(
        RoadsideEvent(
            id = "evt_scenic_pine",
            title = "Golden Timber Overlook",
            categoryLabel = "Scenic Viewpoint",
            biome = BiomeRegion.PINEWOOD_VALLEY,
            minMile = 6.0f,
            maxMile = 14.0f,
            promptText = "A wide gravel turnout opens between towering Douglas firs, framing a sunlit valley lake below. A rusted metal bench sits near the guardrail.",
            atmosphericNote = "Pine needles scent the cool air as golden light slips through the mist.",
            mayaCallout = "Hey Adrian—look right! That lake turnout is right out of your dad's notebook. Want to pull over?",
            choices = listOf(
                EventChoice(
                    id = "stop_overlook",
                    label = "Pull over and take in the view",
                    outcomeText = "You sit on the cool tailgate for twenty quiet minutes. Beneath the bench, you notice a small engraved brass compass wrapped in waxed canvas—your father's initials etched on the hinge.",
                    calmDelta = 14f,
                    timeAdvanceHours = 0.4f,
                    unlockJournalId = "entry_02",
                    grantKeepsakeId = "brass_compass"
                ),
                EventChoice(
                    id = "keep_rolling_pine",
                    label = "Slow down briefly, then drive on",
                    outcomeText = "You let the RV coast past the gap in the trees, carrying the flash of sunlit water with you down the highway.",
                    calmDelta = 5f
                )
            )
        ),
        RoadsideEvent(
            id = "evt_stranded_traveler",
            title = "A Stranded Cyclist",
            categoryLabel = "Roadside Encounter",
            biome = BiomeRegion.PINEWOOD_VALLEY,
            minMile = 16.5f,
            maxMile = 23.0f,
            promptText = "An older cyclist stands beside a loaded touring bike on the shoulder, squinting at a split chain and a dwindling canteen.",
            atmosphericNote = "The nearest town is fifteen miles back down the valley.",
            mayaCallout = "Cyclist on the shoulder ahead—looks like his chain snapped. Up to you if we stop and lend a hand.",
            choices = listOf(
                EventChoice(
                    id = "help_traveler",
                    label = "Share tools, water, and a cup of tea",
                    outcomeText = "You brew two mugs on the RV stove while helping link his chain. He tells you about crossing this same pass thirty years ago—and insists on topping off your spare jerrycan.",
                    fuelDelta = 14f,
                    calmDelta = 16f,
                    timeAdvanceHours = 0.6f
                ),
                EventChoice(
                    id = "give_water",
                    label = "Hand over a bottle of cold water",
                    outcomeText = "He smiles gratefully, waves as you ease back into Drive, and calls out: 'Safe miles ahead, friends!'",
                    calmDelta = 8f,
                    timeAdvanceHours = 0.15f
                ),
                EventChoice(
                    id = "pass_quietly",
                    label = "Continue on without stopping",
                    outcomeText = "You keep your eyes on the curving asphalt, wondering briefly where he's headed before the bend hides him.",
                    calmDelta = -2f
                )
            )
        ),
        RoadsideEvent(
            id = "evt_blocked_road",
            title = "Fallen Cedar Along the Switchback",
            categoryLabel = "Road Condition",
            biome = BiomeRegion.SUNCREST_PASS,
            minMile = 27.5f,
            maxMile = 37.0f,
            isOptional = true,
            promptText = "Last night's ridge wind brought a mossy cedar limb onto the outer lane. A narrow gravel logging bypass loops smoothly around the bend.",
            atmosphericNote = "Fresh sap smells sharp in the thin mountain air.",
            mayaCallout = "Whoa, fallen cedar branch on the shoulder up ahead—we can clear it or take the gravel bypass.",
            choices = listOf(
                EventChoice(
                    id = "clear_branches",
                    label = "Step out and drag the limbs aside",
                    outcomeText = "It takes fifteen minutes of steady work, but the asphalt opens cleanly. Tucked inside the guardrail post, a weatherproof tin holds your father's cassette tape labeled 'For the Long Miles.'",
                    calmDelta = 12f,
                    timeAdvanceHours = 0.4f,
                    unlockJournalId = "entry_03",
                    grantKeepsakeId = "cassette_tape"
                ),
                EventChoice(
                    id = "take_bypass",
                    label = "Ease slowly over the gravel bypass",
                    outcomeText = "The suspension creaks gently over loose stone, dusting the tyres, and brings you smoothly back onto the pass.",
                    tyreDelta = -5f,
                    fuelDelta = -2f,
                    timeAdvanceHours = 0.2f
                )
            )
        ),
        RoadsideEvent(
            id = "evt_flat_tyre",
            title = "Soft Thump on the Rear Axle",
            categoryLabel = "Vehicle Care",
            biome = BiomeRegion.SUNCREST_PASS,
            minMile = 39.5f,
            maxMile = 47.0f,
            isOptional = true,
            promptText = "The steering wheel tugs softly accompanied by a rhythmic rubber thump. A sharp sliver of alpine shale has nicked the rear outer tyre.",
            atmosphericNote = "A wide granite turnout offers level ground to work safely.",
            mayaCallout = "Hear that rhythmic thump from the rear tyre? There's a flat turnout right here if you want to check it.",
            choices = listOf(
                EventChoice(
                    id = "change_tyre_now",
                    label = "Jack up the RV and swap the spare tyre",
                    outcomeText = "You remember your father showing you how to tighten lug nuts in a star pattern. Hands dusted with mountain grit, you stand back—the camper sits level and solid again.",
                    tyreDelta = 42f,
                    conditionDelta = 8f,
                    calmDelta = 8f,
                    timeAdvanceHours = 0.65f
                ),
                EventChoice(
                    id = "patch_quickly",
                    label = "Use sealant plug for a quick roadside patch",
                    outcomeText = "The plug holds steady enough to keep cruising smoothly, though you'll want to check pressure again at camp.",
                    tyreDelta = 22f,
                    timeAdvanceHours = 0.25f
                )
            )
        ),
        RoadsideEvent(
            id = "evt_heavy_rain",
            title = "Sudden Coastal Squall",
            categoryLabel = "Dynamic Weather",
            biome = BiomeRegion.AMBER_COAST,
            minMile = 49.5f,
            maxMile = 55.5f,
            promptText = "Slate-blue clouds roll rapidly over the headlands. Heavy silver rain drums across the aluminum roof, softening visibility along the ocean cliffs.",
            atmosphericNote = "Inside the cab, the rain sounds almost like a lullaby.",
            mayaCallout = "Big silver rain front rolling in off the Pacific—feels cozy in here, doesn't it?",
            choices = listOf(
                EventChoice(
                    id = "park_rain_coffee",
                    label = "Pull into a cliff turnout and brew coffee",
                    outcomeText = "You flick on the amber cabin lamp and listen to rain race down the windshield while steam rises from two mugs. Twenty minutes later, the squall softens into luminous mist.",
                    calmDelta = 18f,
                    timeAdvanceHours = 0.5f,
                    triggerWeather = WeatherType.MISTY
                ),
                EventChoice(
                    id = "drive_through_rain",
                    label = "Switch on headlights and drive gently through",
                    outcomeText = "Wipers sweep in steady rhythm across the wet asphalt. You hold a calm, measured pace along the curving sea wall.",
                    fuelDelta = -3f,
                    calmDelta = 6f,
                    triggerWeather = WeatherType.RAIN
                )
            )
        ),
        RoadsideEvent(
            id = "evt_roadside_cafe",
            title = "The Lantern Roadside Café",
            categoryLabel = "Roadside Stop",
            biome = BiomeRegion.AMBER_COAST,
            minMile = 55.0f,
            maxMile = 63.0f,
            promptText = "A weathered wooden sign swings gently above a glowing diner window: 'HOT SOUP · PIE · COFFEE.' A single pickup truck sits outside.",
            atmosphericNote = "Warm amber light spills across the rain-darkened gravel lot.",
            mayaCallout = "That's The Lantern Café! Warm apple pie and coffee sounds unbeatable right now.",
            choices = listOf(
                EventChoice(
                    id = "visit_cafe",
                    label = "Step inside for coffee and a slice of pie",
                    outcomeText = "The owner, Clara, recognizes the stripes on your camper. 'Your dad sat in booth three back in '09,' she says softly, sliding over an old matchbook and refilling your thermos on the house.",
                    calmDelta = 22f,
                    fuelDelta = 18f,
                    timeAdvanceHours = 0.8f,
                    unlockJournalId = "entry_04",
                    grantKeepsakeId = "cafe_matchbook"
                ),
                EventChoice(
                    id = "grab_fuel_only",
                    label = "Top off fuel at the café's vintage pump",
                    outcomeText = "The mechanical dial clicks steadily back to full while sea gulls wheel overhead.",
                    fuelDelta = 42f,
                    calmDelta = 6f,
                    timeAdvanceHours = 0.2f
                )
            )
        ),
        RoadsideEvent(
            id = "evt_radio_broadcast",
            title = "Late-Signal Radio Broadcast",
            categoryLabel = "Radio Moment",
            biome = BiomeRegion.AMBER_COAST,
            minMile = 64.5f,
            maxMile = 71.5f,
            promptText = "Through soft static, a calm night-shift host reads a handwritten postcard pinned to the station corkboard since 2009—signed with your father's initials.",
            atmosphericNote = "\"To whoever is driving too fast toward nothing in particular: pull over before sunset.\"",
            mayaCallout = "Wait—listen to the radio! Did that host just read your dad's initials on the air?",
            choices = listOf(
                EventChoice(
                    id = "listen_broadcast",
                    label = "Ease off the gas and listen to the whole letter",
                    outcomeText = "You slow to a gentle cruise as the host finishes reading. For the next several miles, the road feels less like an escape and more like an arrival.",
                    calmDelta = 16f
                ),
                EventChoice(
                    id = "tune_silence",
                    label = "Turn the dial off and sit with the quiet",
                    outcomeText = "The cab falls peacefully silent except for the steady purr of the engine and ocean wind over the roof.",
                    calmDelta = 12f
                )
            )
        ),
        RoadsideEvent(
            id = "evt_abandoned_outpost",
            title = "Forgotten Desert Outpost",
            categoryLabel = "Hidden Location",
            biome = BiomeRegion.RED_MESA,
            minMile = 76.0f,
            maxMile = 86.0f,
            promptText = "A sun-bleached turquoise motel sign leans beside an empty desert courtyard. The wind stirs an old bulletin board beneath the shaded overhang.",
            atmosphericNote = "Terracotta dust glows amber in the slanted light.",
            mayaCallout = "Look at that vintage turquoise motel sign out in the red rock—there's a working fuel pump too.",
            choices = listOf(
                EventChoice(
                    id = "explore_outpost",
                    label = "Walk the porch and inspect the bulletin board",
                    outcomeText = "Behind a faded highway map, you spot a curling Polaroid of your father leaning against this very RV, grinning into the desert sunset. You tuck it carefully into the journal.",
                    calmDelta = 16f,
                    fuelDelta = 30f,
                    timeAdvanceHours = 0.5f,
                    unlockJournalId = "entry_05",
                    grantKeepsakeId = "pine_polaroid"
                ),
                EventChoice(
                    id = "admire_from_cab",
                    label = "Take a quiet look from the driver's seat",
                    outcomeText = "You watch dust devils dance across the empty lot before rolling smoothly back onto the red highway.",
                    calmDelta = 6f
                )
            )
        ),
        RoadsideEvent(
            id = "evt_desert_stargazer",
            title = "Astronomer on the Canyon Rim",
            categoryLabel = "Quiet Conversation",
            biome = BiomeRegion.RED_MESA,
            minMile = 87.5f,
            maxMile = 95.0f,
            promptText = "A young astronomer has set up a brass telescope on a sandstone ledge near Starlight Arch, sketching constellations in a pocket atlas.",
            atmosphericNote = "The desert air turns crisp and crystalline as shadows lengthen.",
            mayaCallout = "Someone set up a brass telescope by the canyon arch—bet the sky looks unreal through that lens.",
            choices = listOf(
                EventChoice(
                    id = "look_through_scope",
                    label = "Stop for a turn at the eyepiece",
                    outcomeText = "Through the glass, Jupiter's four moons shimmer like tiny pinpricks of silver. She laughs softly: 'Funny how small our deadlines look from four hundred million miles away.'",
                    calmDelta = 18f,
                    timeAdvanceHours = 0.4f
                ),
                EventChoice(
                    id = "wave_desert",
                    label = "Tap the horn gently and roll onward",
                    outcomeText = "She waves with her red-lensed flashlight as you cruise past the glowing canyon arch.",
                    calmDelta = 7f
                )
            )
        ),
        RoadsideEvent(
            id = "evt_mill_carpenter",
            title = "The Bridge Carpenter at Whispering Mill",
            categoryLabel = "Village Encounter",
            biome = BiomeRegion.HOMEWARD_HOLLOW,
            minMile = 99.0f,
            maxMile = 107.0f,
            promptText = "Beside the old timber bridge, a white-haired carpenter sits on a stack of cedar planks carving small pine-tree keychains while a kettle whistles.",
            atmosphericNote = "Golden autumn leaves drift lazily over the creek.",
            mayaCallout = "Whispering Mill is just ahead! Smells like cedar wood and apple cider.",
            choices = listOf(
                EventChoice(
                    id = "chat_carpenter",
                    label = "Share a mug of cider by the creek",
                    outcomeText = "He remembers a tall man in a cream camper buying fresh apples here in '09. He presses a hand-carved cedar pine keychain into your palm: 'For the home stretch.'",
                    calmDelta = 18f,
                    conditionDelta = 12f,
                    fuelDelta = 18f,
                    timeAdvanceHours = 0.5f,
                    unlockJournalId = "entry_06",
                    grantKeepsakeId = "stone_lantern_charm"
                ),
                EventChoice(
                    id = "cruise_village",
                    label = "Coast slowly across the bridge",
                    outcomeText = "The timber deck rumbles softly under your tyres as you roll into the sunlit orchards.",
                    calmDelta = 8f
                )
            )
        ),
        RoadsideEvent(
            id = "evt_lost_dog",
            title = "A Wandering Shepherd",
            categoryLabel = "Roadside Encounter",
            biome = BiomeRegion.HOMEWARD_HOLLOW,
            minMile = 108.5f,
            maxMile = 114.5f,
            promptText = "A dusty golden shepherd trots patiently beside a wooden fencepost, wearing a red plaid bandana with a brass tag from an orchard two miles ahead.",
            atmosphericNote = "He wags slowly as your RV slows to a stop.",
            mayaCallout = "Aww, hold on—there's a golden shepherd trotting along the fence with an orchard tag!",
            choices = listOf(
                EventChoice(
                    id = "return_dog",
                    label = "Give him water and escort him to the orchard",
                    outcomeText = "He hops happily onto the passenger rug for two quiet miles. At the orchard gate, a relieved farmer wraps you in a handshake, tops off your tank, and gifts you his spare bandana and warm cider.",
                    fuelDelta = 28f,
                    calmDelta = 22f,
                    timeAdvanceHours = 0.55f,
                    grantKeepsakeId = "dog_bandana",
                    unlockJournalId = "entry_07"
                ),
                EventChoice(
                    id = "leave_water_bowl",
                    label = "Leave fresh water and alert the orchard up the lane",
                    outcomeText = "He laps up the water gratefully, and five minutes later you spot the farmer's truck heading down the lane to pick him up.",
                    calmDelta = 12f,
                    timeAdvanceHours = 0.25f
                )
            )
        ),
        RoadsideEvent(
            id = "evt_local_story",
            title = "Evening Fire at the Pull-Off",
            categoryLabel = "Quiet Conversation",
            biome = BiomeRegion.HOMEWARD_HOLLOW,
            minMile = 114.5f,
            maxMile = 118.5f,
            promptText = "A retired watchmaker sits in a folding chair beside a glowing camp lantern, sketching the valley hills as dusk settles just before Homeward Hollow.",
            atmosphericNote = "Crickets begin their steady chorus in the tall grass.",
            mayaCallout = "We're almost home, Adrian. Look at that warm camp lantern by the bend.",
            choices = listOf(
                EventChoice(
                    id = "share_story",
                    label = "Pull up a chair and talk until the stars appear",
                    outcomeText = "You tell him about the burnout, the journal, and the old camper. 'Funny thing about clocks,' he smiles, 'they only tell you what's passing, never what's worth keeping.'",
                    calmDelta = 20f,
                    conditionDelta = 12f,
                    timeAdvanceHours = 0.6f,
                    unlockJournalId = "entry_07"
                ),
                EventChoice(
                    id = "wave_warmly",
                    label = "Exchange a friendly wave and keep rolling",
                    outcomeText = "He raises his thermos in a quiet salute as your taillights fade down the country lane toward home.",
                    calmDelta = 7f
                )
            )
        )
    )
}
