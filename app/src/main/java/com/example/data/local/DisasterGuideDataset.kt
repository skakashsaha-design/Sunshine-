package com.example.data.local

import com.example.domain.model.AlertCategory
import com.example.domain.model.DisasterCategory

data class DisasterSurvivalGuide(
    val id: String,
    val title: String,
    val emoji: String,
    val group: String, // Storms & Rain, Geo & Tsunami, Temp & Air, Medical & Power
    val immediateRule: String,
    val beforeTips: List<String>,
    val duringTips: List<String>,
    val afterTips: List<String>,
    val avoidDonts: List<String>,
    val matchedAlertCategories: Set<AlertCategory> = emptySet(),
    val matchedDisasterCategories: Set<DisasterCategory> = emptySet()
)

data class GoBagItem(
    val id: String,
    val title: String,
    val detail: String,
    val priority: String
)

object DisasterGuideDataset {

    val allGuides: List<DisasterSurvivalGuide> = listOf(
        DisasterSurvivalGuide(
            id = "cyclone",
            title = "Cyclone, Hurricane, Typhoon & Storm Surge",
            emoji = "🌀",
            group = "Storms & Rain",
            immediateRule = "Evacuate low-lying coastal zones early when Danger Signal >= 5 (BMD) or evacuation orders issue; move to a reinforced cyclone shelter.",
            beforeTips = listOf(
                "Store at least 3 days of clean drinking water (4 liters per person per day) and dry ready-to-eat food.",
                "Charge phones and power banks to 100%, seal key IDs/documents in waterproof bags, and secure loose tin sheets or outdoor gear.",
                "Know the nearest reinforced brick/concrete cyclone shelter and keep emergency numbers (BMD 1090, DDM 10941, 999) saved."
            ),
            duringTips = listOf(
                "Stay inside an interior windowless room away from glass windows and glass doors.",
                "Do NOT go outside during the calm 'eye' of the storm — destructive winds resume suddenly from the opposite direction.",
                "Unplug non-essential appliances and keep a battery flashlight/radio handy."
            ),
            afterTips = listOf(
                "Wait for official all-clear announcements before leaving shelter; watch for collapsed structures and flooded drains.",
                "Boil or chlorinate tap/tube-well water before drinking to prevent waterborne outbreaks.",
                "Report downed power lines and gas leaks to local utilities immediately."
            ),
            avoidDonts = listOf(
                "Never touch fallen or dangling electrical wires or walk through moving floodwater.",
                "Never use charcoal grills or fuel generators indoors (fatal carbon monoxide risk)."
            ),
            matchedAlertCategories = setOf(AlertCategory.CYCLONE, AlertCategory.HURRICANE, AlertCategory.TYPHOON, AlertCategory.TROPICAL_STORM, AlertCategory.STORM_SURGE),
            matchedDisasterCategories = setOf(DisasterCategory.CYCLONE)
        ),
        DisasterSurvivalGuide(
            id = "earthquake",
            title = "Earthquake & Aftershocks",
            emoji = "🫨",
            group = "Geo & Tsunami",
            immediateRule = "DROP to hands and knees, COVER your head and neck under a sturdy table or against an interior load-bearing wall, and HOLD ON.",
            beforeTips = listOf(
                "Anchor tall shelves, water heaters, and heavy mirrors to wall studs; keep shoes and a flashlight beside your bed.",
                "Identify safe spots in every room (under sturdy desks, away from windows and hanging fixtures) and learn gas/water shutoff valves."
            ),
            duringTips = listOf(
                "Stay indoors until shaking stops — most injuries happen while trying to run out through falling glass/masonry.",
                "If outdoors, move quickly to an open clear area away from buildings, flyovers, trees, and utility poles.",
                "If driving, pull over away from bridges, overpasses, and power lines and set the parking brake."
            ),
            afterTips = listOf(
                "Expect strong aftershocks; evacuate damaged buildings calmly via stairs (never elevators).",
                "If near the coast and shaking lasted >20 seconds or felt strong, move to high ground immediately without waiting for a tsunami siren.",
                "Check for gas smells — if detected, open windows, exit immediately, and do not flip light switches or light matches."
            ),
            avoidDonts = listOf(
                "Do NOT use elevators during or after an earthquake.",
                "Do NOT stand in doorways (modern doorways are no stronger than walls) or use open flames."
            ),
            matchedAlertCategories = setOf(AlertCategory.EARTHQUAKE),
            matchedDisasterCategories = setOf(DisasterCategory.EARTHQUAKE)
        ),
        DisasterSurvivalGuide(
            id = "tsunami",
            title = "Tsunami & Coastal Surge",
            emoji = "🌊",
            group = "Geo & Tsunami",
            immediateRule = "Move at least 30 meters (100 ft) above sea level or 3 km inland immediately if ocean water recedes unusually or shaking/warnings occur.",
            beforeTips = listOf(
                "Map uphill evacuation routes on foot from beaches, harbors, or coastal flats — roads often gridlock.",
                "Keep a whistle, life jacket/flotation, and waterproof Go-Bag ready in coastal residences."
            ),
            duringTips = listOf(
                "Natural warnings (strong coastal quake, roaring ocean sound, sudden shoreline drawdown) beat sirens — run uphill immediately on foot.",
                "If trapped in water, grab onto floating debris or climb onto the roof of a sturdy multi-story reinforced building."
            ),
            afterTips = listOf(
                "A tsunami is a wave train lasting hours — subsequent waves can be larger than the first. Stay on high ground until officials issue an All-Clear.",
                "Avoid damaged bridges, fuel spills, and submerged electrical lines."
            ),
            avoidDonts = listOf(
                "Never go to the beach to watch a tsunami or inspect exposed sea floor.",
                "Never return to coastal homes after the first wave passes."
            ),
            matchedAlertCategories = setOf(AlertCategory.TSUNAMI, AlertCategory.COASTAL_FLOOD),
            matchedDisasterCategories = setOf(DisasterCategory.TSUNAMI)
        ),
        DisasterSurvivalGuide(
            id = "flood",
            title = "Flash Flood, River Flood & Waterlogging",
            emoji = "💧",
            group = "Storms & Rain",
            immediateRule = "Turn Around, Don't Drown: 15 cm of fast water can sweep a person off their feet; 30–60 cm can float a vehicle.",
            beforeTips = listOf(
                "Elevate electrical appliances, medicines, and valuables above expected flood lines; clear roof gutters and storm drains.",
                "Keep waterproof boots, water purification tablets, and emergency power banks charged."
            ),
            duringTips = listOf(
                "Switch off the main electrical breaker and gas supply if floodwater begins entering the building.",
                "Move to upper floors or designated high ground; avoid basements, underpasses, and swollen river embankments."
            ),
            afterTips = listOf(
                "Wear gloves and boots while cleaning flood silt; discard any food or medication touched by floodwater.",
                "Watch for displaced snakes/insects and electrical hazards in damp walls before turning main power back on."
            ),
            avoidDonts = listOf(
                "Never walk, swim, or drive across flooded roads or submerged bridges.",
                "Never drink untreated flood-contaminated water."
            ),
            matchedAlertCategories = setOf(AlertCategory.FLASH_FLOOD, AlertCategory.RIVER_FLOOD, AlertCategory.COASTAL_FLOOD, AlertCategory.HEAVY_RAIN),
            matchedDisasterCategories = setOf(DisasterCategory.FLOOD)
        ),
        DisasterSurvivalGuide(
            id = "thunderstorm",
            title = "Thunderstorm, Lightning & Kalboishakhi Squall",
            emoji = "⛈️",
            group = "Storms & Rain",
            immediateRule = "When thunder roars, go indoors immediately into a grounded building or hard-top metal vehicle and wait 30 minutes after the last thunderclap.",
            beforeTips = listOf(
                "Monitor convective CAPE & squall watches; postpone boating, open-field farming, and rooftop work when squalls approach.",
                "Unplug sensitive electronics and outdoor roof antennas before the storm arrives."
            ),
            duringTips = listOf(
                "Stay away from windows, plumbing pipes, corded phones, and concrete walls containing metal rebar.",
                "If caught in an open field with zero shelter, stay low in a depression (never lie flat), keep feet close together, and stay far from isolated trees, metal fences, and water."
            ),
            afterTips = listOf(
                "Wait 30 full minutes after the final thunder before resuming outdoor swimming, boating, or field work.",
                "If someone is struck by lightning, they carry NO electric charge — immediately call emergency medical services and begin CPR if unresponsive."
            ),
            avoidDonts = listOf(
                "Never shelter under tall isolated trees, tin sheds without grounding, or stay in rivers/ponds/boats.",
                "Never touch wet metallic poles, umbrellas with metal tips, or wired chargers during close lightning."
            ),
            matchedAlertCategories = setOf(AlertCategory.THUNDERSTORM, AlertCategory.SEVERE_WEATHER, AlertCategory.STRONG_WIND),
            matchedDisasterCategories = setOf(DisasterCategory.SEVERE_STORM)
        ),
        DisasterSurvivalGuide(
            id = "tornado",
            title = "Tornado & Destructive Windstorm",
            emoji = "🌪️",
            group = "Storms & Rain",
            immediateRule = "Take shelter immediately in a basement, storm cellar, or the lowest windowless interior hallway/bathroom; cover your head with a helmet or thick cushions.",
            beforeTips = listOf(
                "Keep bike/motorcycle helmets, heavy shoes, and a whistle in your safest lowest-floor interior closet.",
                "Practice moving family members and pets there in under 60 seconds."
            ),
            duringTips = listOf(
                "Get low and shield your head and neck under sturdy furniture, mattresses, or heavy blankets.",
                "If in a mobile home or vehicle, abandon it immediately for a sturdy permanent building — or lie flat in a low ditch below road grade away from cars/trees."
            ),
            afterTips = listOf(
                "Wear thick-soled shoes to avoid nails and shattered glass; inspect gas/power lines before re-entering.",
                "Check on elderly or injured neighbors and use whistles/lights to signal rescuers if trapped."
            ),
            avoidDonts = listOf(
                "Never shelter under highway overpasses (wind tunnel effect increases debris lethality).",
                "Never waste time opening windows to 'equalize pressure'."
            ),
            matchedAlertCategories = setOf(AlertCategory.TORNADO, AlertCategory.STRONG_WIND),
            matchedDisasterCategories = setOf(DisasterCategory.SEVERE_STORM)
        ),
        DisasterSurvivalGuide(
            id = "wildfire",
            title = "Wildfire & Smoke Exposure",
            emoji = "🔥",
            group = "Temp & Air",
            immediateRule = "Evacuate immediately when authorities advise; wear fitted N95/P2 masks against dense wildfire smoke.",
            beforeTips = listOf(
                "Clear dry leaves, firewood, and brush at least 10 meters around homes; prepare a car facing outward in the driveway.",
                "Stock N95/KN95 respirators and spare HEPA air-purifier filters for smoke waves."
            ),
            duringTips = listOf(
                "Close all windows, vents, and fireplace dampers; run HVAC on recirculate mode.",
                "If trapped in a vehicle, roll windows up, turn vents off, stay below window level under a wool blanket, and keep headlights/hazards on."
            ),
            afterTips = listOf(
                "Watch for hidden hot embers, weakened burned trees, and ash-slicked roads.",
                "Protect lungs with N95 masks during ash cleanup and check air quality before unsealing indoor rooms."
            ),
            avoidDonts = listOf(
                "Never re-enter an evacuation zone until fire officials declare it safe.",
                "Do not rely on wet cloth masks for toxic wildfire particulates — use N95/FFP2."
            ),
            matchedAlertCategories = setOf(AlertCategory.WILDFIRE),
            matchedDisasterCategories = setOf(DisasterCategory.WILDFIRE)
        ),
        DisasterSurvivalGuide(
            id = "volcano",
            title = "Volcanic Eruption & Ashfall",
            emoji = "🌋",
            group = "Geo & Tsunami",
            immediateRule = "Evacuate river valleys and low slopes immediately (lahar mudflow zones); protect lungs and eyes from abrasive volcanic ash.",
            beforeTips = listOf(
                "Keep safety goggles, N95 respirators, plastic wrap (to seal electronics), and spare air filters ready near active volcanic zones."
            ),
            duringTips = listOf(
                "Move indoors, seal doors/windows with damp towels, and switch off HVAC fans that pull exterior air inside.",
                "Wear goggles instead of contact lenses during ashfall to prevent corneal scratching."
            ),
            afterTips = listOf(
                "Clear heavy wet volcanic ash off flat roofs carefully (wear safety harness/mask) before rain turns it into concrete-heavy weight.",
                "Flush vehicle windshields with water instead of dry wipers."
            ),
            avoidDonts = listOf(
                "Never drive through heavy ash clouds (it clogs engines and obscures zero-visibility drop-offs).",
                "Never shelter in valley bottoms downwind or downstream of volcanic slopes."
            ),
            matchedAlertCategories = setOf(AlertCategory.VOLCANO),
            matchedDisasterCategories = setOf(DisasterCategory.VOLCANO)
        ),
        DisasterSurvivalGuide(
            id = "landslide",
            title = "Landslide, Mudslide & Slope Collapse",
            emoji = "⛰️",
            group = "Geo & Tsunami",
            immediateRule = "If you hear rumbling earth, cracking trees, or see hillside water turn suddenly muddy, run PERPENDICULAR (sideways) out of the slide path immediately.",
            beforeTips = listOf(
                "Watch saturated hillslopes after >50–75 mm 24h rainfall; inspect retaining walls for new bulges, tilted poles, or stuck doors."
            ),
            duringTips = listOf(
                "Evacuate uphill or sideways away from the flow channel — never try to outrun a mudflow downhill.",
                "If escape is impossible, curl into a tight ball and protect your head."
            ),
            afterTips = listOf(
                "Stay clear of slide margins — secondary slope collapses often follow hours later.",
                "Check for ruptured water mains, utility lines, and damaged foundations."
            ),
            avoidDonts = listOf(
                "Never sleep on lower floors facing steep saturated slopes during heavy monsoon downpours.",
                "Do not return until geotechnical officials inspect slope stability."
            ),
            matchedAlertCategories = setOf(AlertCategory.LANDSLIDE, AlertCategory.HEAVY_RAIN),
            matchedDisasterCategories = setOf(DisasterCategory.LANDSLIDE)
        ),
        DisasterSurvivalGuide(
            id = "heatwave",
            title = "Extreme Heatwave & Wet-Bulb Crisis",
            emoji = "☀️",
            group = "Temp & Air",
            immediateRule = "Stop exertion if dizziness, nausea, confusion, or cessation of sweating occurs — cool rapidly with cold water/ice packs on neck, armpits, and groin.",
            beforeTips = listOf(
                "Stock oral rehydration salts (ORS), shade curtains, and battery/USB fans in case power grids brown out during peak AC load."
            ),
            duringTips = listOf(
                "Drink water + electrolytes steadily before feeling thirsty; reschedule outdoor labor to before 10:00 or after 17:00.",
                "Wet-bulb temperatures >= 30°C severely limit sweat evaporation — rely on cool showers, wet towels, and shaded ventilation."
            ),
            afterTips = listOf(
                "Check elderly relatives, infants, and outdoor workers daily until overnight lows drop.",
                "Rest in cool rooms and replenish electrolytes before resuming exercise."
            ),
            avoidDonts = listOf(
                "NEVER leave children, elders, or pets inside a parked vehicle even for 2 minutes.",
                "Avoid heavy alcohol, excess caffeine, and direct midday asphalt exposure."
            ),
            matchedAlertCategories = setOf(AlertCategory.EXTREME_HEAT),
            matchedDisasterCategories = setOf(DisasterCategory.EXTREME_WEATHER)
        ),
        DisasterSurvivalGuide(
            id = "coldwave",
            title = "Severe Cold Wave, Blizzard & Hypothermia",
            emoji = "❄️",
            group = "Temp & Air",
            immediateRule = "Dress in 3 dry insulated layers, protect extremities from frostbite, and ensure safe ventilation when heating indoors.",
            beforeTips = listOf(
                "Insulate exposed water pipes, keep extra blankets, battery CO alarms, and thermal emergency foil blankets in cars and homes."
            ),
            duringTips = listOf(
                "Keep skin dry — change wet socks/gloves immediately. Warm frostbitten skin gently with lukewarm (not hot!) water.",
                "If stranded in a blizzard inside a car, keep the exhaust pipe clear of snow before running the heater briefly."
            ),
            afterTips = listOf(
                "Watch for black ice on shaded roads and roofs shedding heavy snow/icicles.",
                "Open frozen pipes gently and monitor hypothermia signs (slurred speech, uncontrollable shivering stopping)."
            ),
            avoidDonts = listOf(
                "Never rub frostbitten skin vigorously or apply direct scalding heat.",
                "Never burn charcoal, kerosene, or run gas stoves indoors for room heating (deadly CO poisoning)."
            ),
            matchedAlertCategories = setOf(AlertCategory.EXTREME_COLD, AlertCategory.SNOW, AlertCategory.ICE),
            matchedDisasterCategories = setOf(DisasterCategory.EXTREME_WEATHER)
        ),
        DisasterSurvivalGuide(
            id = "fog",
            title = "Dense Fog & River/Highway Zero Visibility",
            emoji = "🌫️",
            group = "Storms & Rain",
            immediateRule = "Use LOW-BEAM headlights and fog lamps — high beams reflect off droplets and blind you; reduce speed to stop within visible distance.",
            beforeTips = listOf(
                "Delay highway/river-launch departures during dense winter riverine fog advisories; verify wipers and defrosters."
            ),
            duringTips = listOf(
                "Follow right-hand road edge markings rather than tailgating taillights ahead.",
                "If pulling off because you cannot see, exit travel lanes completely, turn OFF brake/driving lights, and turn ON hazard flashers so cars behind don't follow you off the road."
            ),
            afterTips = listOf(
                "Maintain cautious spacing as fog often thickens again abruptly near rivers, bridges, and paddy fields."
            ),
            avoidDonts = listOf(
                "Never use high-beam headlights or overtake blindly in fog.",
                "Never board overloaded river launches operating without radar in zero-visibility fog."
            ),
            matchedAlertCategories = setOf(AlertCategory.FOG)
        ),
        DisasterSurvivalGuide(
            id = "drought",
            title = "Drought & Water Scarcity",
            emoji = "🏜️",
            group = "Temp & Air",
            immediateRule = "Prioritize safe drinking/cooking water first; treat or boil stored water and capture clean rainwater safely.",
            beforeTips = listOf(
                "Fix dripping taps/tanks, store covered potable water reserves, and mulch home crops/soil to cut evaporation."
            ),
            duringTips = listOf(
                "Reuse clean greywater (rinse water) for toilets/plants while keeping drinking vessels strictly sanitary.",
                "Monitor well salinity/turbidity during prolonged dry seasons."
            ),
            afterTips = listOf(
                "Avoid sudden heavy flooding runoff across dry baked soil when the first rain arrives (flash flood hazard)."
            ),
            avoidDonts = listOf(
                "Do not irrigate at midday when evaporation wastes over half the water.",
                "Do not consume stagnant pond water without boiling/filtration."
            ),
            matchedAlertCategories = setOf(AlertCategory.DROUGHT),
            matchedDisasterCategories = setOf(DisasterCategory.DROUGHT)
        ),
        DisasterSurvivalGuide(
            id = "duststorm",
            title = "Dust Storm / Haboob & Air Hazard",
            emoji = "💨",
            group = "Temp & Air",
            immediateRule = "Pull completely off paved roadways, set parking brake, take foot OFF brake pedal, and turn OFF all lights so approaching drivers don't rear-end you.",
            beforeTips = listOf(
                "Keep N95 masks, eye drops/saline, and sealed drinking water in vehicle glove boxes in arid or dusty corridors."
            ),
            duringTips = listOf(
                "Seal mouth and nose with a wet cloth or N95 mask; shelter indoors away from glass windows.",
                "Keep asthma inhalers immediately accessible."
            ),
            afterTips = listOf(
                "Inspect vehicle air filters and wash outdoor fruit/water tanks before consumption."
            ),
            avoidDonts = listOf(
                "Never stop in an active traffic lane with brake lights glowing during a dust wall.",
                "Never exercise outdoors while PM10 dust spikes."
            ),
            matchedAlertCategories = setOf(AlertCategory.DUST_STORM)
        ),
        DisasterSurvivalGuide(
            id = "hail_ice",
            title = "Severe Hailstorm, Black Ice & Power Line Down",
            emoji = "🧊",
            group = "Storms & Rain",
            immediateRule = "Move under a solid roof away from skylights and glass; if inside a car, stop safely away from trees and cover eyes from potential glass shatter.",
            beforeTips = listOf(
                "Park vehicles under covered shelter and keep a winter traction/ice kit + flashlight in the trunk."
            ),
            duringTips = listOf(
                "Keep at least 10 meters (35 ft) clear of any downed electrical pole or wire — assume EVERY fallen line is energized.",
                "Walk slowly with short flat steps on glazed sidewalks ('penguin walk') to prevent head/hip falls."
            ),
            afterTips = listOf(
                "Inspect roofs, solar panels, and greenhouse glass for hail fractures before heavy rain follows."
            ),
            avoidDonts = listOf(
                "Never run outside during active hail to move a car or rescue laundry.",
                "Never drive over fallen cables or flooded puddles near downed utility poles."
            ),
            matchedAlertCategories = setOf(AlertCategory.ICE, AlertCategory.SNOW)
        ),
        DisasterSurvivalGuide(
            id = "medical_blackout",
            title = "First Aid, Safe ORS & Power Blackout Crisis",
            emoji = "🩹",
            group = "Medical & Power",
            immediateRule = "For severe bleeding, apply firm continuous direct pressure with a clean cloth; for heat/dehydration, mix Safe ORS (1L clean water + 6 level tsp sugar + 1/2 level tsp salt).",
            beforeTips = listOf(
                "Keep essential daily medicines (7+ days), prescription copies, antiseptic, bandages, and battery/hand-crank radio in your kit.",
                "Freeze water bottles in your freezer so power blackouts keep food chilled up to 24–48h."
            ),
            duringTips = listOf(
                "If unresponsive & not breathing normally: call local emergency (999/112/911) on speakerphone and push hard and fast in center of chest (~100–120/min).",
                "Keep refrigerator and freezer doors closed during blackouts; switch phone to Ultra Battery Saver + offline mode."
            ),
            afterTips = listOf(
                "Discard perishable meat/dairy if fridge stayed above 4°C (40°F) for over 4 hours.",
                "Restock expended bandages, batteries, and medicines immediately."
            ),
            avoidDonts = listOf(
                "Never mix salt/sugar ORS inaccurately (too much salt worsens dehydration).",
                "Never run portable generators within 6 meters (20 ft) of doors, windows, or vents."
            ),
            matchedAlertCategories = setOf(AlertCategory.OTHER),
            matchedDisasterCategories = setOf(DisasterCategory.OTHER)
        ),
        DisasterSurvivalGuide(
            id = "snake_bite",
            title = "Snake Bite — Immediate First Aid",
            emoji = "🐍",
            group = "Medical & Power",
            immediateRule = "Keep the person completely calm and still, immobilize the bitten limb below or at heart level, and transport immediately to the nearest hospital with antivenom.",
            beforeTips = listOf(
                "Carry a flashlight after dark in tall grass, floodwaters, and rural footpaths; wear closed boots."
            ),
            duringTips = listOf(
                "Remove rings, watches, and tight clothing immediately before swelling starts.",
                "Splint the limb gently to keep it motionless; note time of bite and snap a safe photo from a distance only if safe."
            ),
            afterTips = listOf(
                "Monitor breathing and alertness closely while en route to emergency hospital care (call 16263 / 999 / 911)."
            ),
            avoidDonts = listOf(
                "Do NOT cut the wound, suck out venom by mouth, or apply a tight tourniquet.",
                "Do NOT apply ice, herbal pastes, electric shock, or delay hospital antivenom for traditional remedies."
            )
        ),
        DisasterSurvivalGuide(
            id = "fire_burns",
            title = "Fire & Thermal Burns — First Minutes",
            emoji = "🔥",
            group = "Medical & Power",
            immediateRule = "Stop flames ('Stop, Drop, and Roll'), stay low under smoke, and cool any skin burn under cool (not ice-cold) running water for 15–20 minutes.",
            beforeTips = listOf(
                "Test smoke alarms monthly and keep a fire extinguisher + wet wool blanket near kitchen and fuse panels."
            ),
            duringTips = listOf(
                "Touch closed doors with the back of your hand before opening; crawl under smoke near cleaner floor air.",
                "Cover cooled burns loosely with sterile non-stick dressing or clean plastic wrap until medical care."
            ),
            afterTips = listOf(
                "Seek urgent hospital care for deep, facial, airway, hand/foot, chemical, or electrical burns."
            ),
            avoidDonts = listOf(
                "Do NOT apply ice, toothpaste, butter, oil, mud, or eggs onto a burn.",
                "Do NOT peel stuck clothing off burned skin or pop unbroken blisters."
            ),
            matchedAlertCategories = setOf(AlertCategory.WILDFIRE),
            matchedDisasterCategories = setOf(DisasterCategory.WILDFIRE)
        ),
        DisasterSurvivalGuide(
            id = "deep_cuts",
            title = "Severe Cuts & Bleeding — Quick Control",
            emoji = "🩸",
            group = "Medical & Power",
            immediateRule = "Press firmly and continuously directly over the wound with a clean cloth or sterile gauze for at least 10 minutes without peeking.",
            beforeTips = listOf(
                "Keep clean gauze pads, medical tape, antiseptic wipes, and nitrile gloves in home & car kits."
            ),
            duringTips = listOf(
                "If blood soaks through the first pad, add fresh gauze on top and keep pressing firmly.",
                "Keep the injured person lying flat, warm, and calm while calling ambulance / emergency services."
            ),
            afterTips = listOf(
                "Seek professional stitches or tetanus evaluation for deep, gaping, dirty, or animal-inflicted cuts."
            ),
            avoidDonts = listOf(
                "Do NOT pull out large embedded objects (glass, metal) — stabilize around the object and rush to ER.",
                "Do NOT lift the bandage early to check if bleeding has stopped."
            )
        ),
        DisasterSurvivalGuide(
            id = "poisoning",
            title = "Poisoning, Gas & Chemical Exposure",
            emoji = "☣️",
            group = "Medical & Power",
            immediateRule = "Call Poison Control or emergency services immediately with the container label in hand; move the person to fresh air for fumes and flush skin/eyes with clean water for 15+ minutes.",
            beforeTips = listOf(
                "Store pesticides, cleaners, and medicines in labeled child-locked cabinets; save Poison Control numbers offline."
            ),
            duringTips = listOf(
                "Brush dry powder chemicals off skin gently before rinsing continuously with lukewarm water.",
                "Place an unconscious but breathing person on their left side (recovery position) while waiting for rescue."
            ),
            afterTips = listOf(
                "Bring the exact chemical bottle or plant sample safely bagged for doctors to identify the antidote."
            ),
            avoidDonts = listOf(
                "Do NOT force vomiting or give milk/saltwater unless Poison Control specifically instructs it.",
                "Do NOT mix bleach and ammonia or enter sealed smoke/gas-filled pits without breathing protection."
            )
        ),
        DisasterSurvivalGuide(
            id = "drowning_downed_line",
            title = "Drowning & Downed Power Line Rescue",
            emoji = "🛟",
            group = "Medical & Power",
            immediateRule = "'Reach or Throw, Don't Go' for water rescue — extend a pole, rope, or floating bottle; for downed wires, stay 10+ meters back and call power utility first.",
            beforeTips = listOf(
                "Learn basic CPR and keep a long rope or empty sealed jerrycan near flood-prone docks or ponds."
            ),
            duringTips = listOf(
                "Never touch a victim still contacting a live electrical wire or electrified flood puddle — shut off mains or call utility first.",
                "Once safely ashore and unresponsive/not breathing, call emergency and start CPR immediately (airway + chest compressions)."
            ),
            afterTips = listOf(
                "Every near-drowning survivor MUST get hospital checkups for secondary lung fluid complications."
            ),
            avoidDonts = listOf(
                "Do NOT jump directly into swift floodwater or hold onto a drowning swimmer without a floatation aid.",
                "Do NOT step into flooded basements or alleys near fallen utility poles."
            ),
            matchedDisasterCategories = setOf(DisasterCategory.FLOOD)
        ),
        DisasterSurvivalGuide(
            id = "chemical_hazmat",
            title = "Chemical Spill, Gas Leak & Hazmat Cloud",
            emoji = "☢️",
            group = "Temp & Air",
            immediateRule = "Move immediately UPWIND and UPHILL away from strange odors or colored plumes; seal windows & AC vents if ordered to shelter-in-place.",
            beforeTips = listOf(
                "Keep plastic sheeting, duct tape, N95 masks, and clean bottled water inside your emergency room.",
                "Know how to shut off your home's gas line and HVAC air intake fans quickly."
            ),
            duringTips = listOf(
                "If indoors: lock all doors/windows, turn off fans/AC/exhaust vents, and seal gaps around doors with damp towels & tape.",
                "If exposed on skin/eyes: remove outer clothing into a sealed bag and flush skin/eyes with clean running water for 15–20 minutes."
            ),
            afterTips = listOf(
                "Do not return to evacuated zones until environmental responders declare air and tap water safe."
            ),
            avoidDonts = listOf(
                "Never drive through dense mysterious fog/smoke clouds or light matches/switches near suspected gas leaks.",
                "Never eat exposed produce or drink unsealed water after a chemical plume."
            ),
            matchedAlertCategories = setOf(AlertCategory.OTHER),
            matchedDisasterCategories = setOf(DisasterCategory.OTHER)
        ),
        DisasterSurvivalGuide(
            id = "biological_outbreak",
            title = "Infectious Outbreak & Waterborne Epidemic",
            emoji = "🦠",
            group = "Medical & Power",
            immediateRule = "Boil or chlorinate all drinking water after floods, wash hands frequently with soap, and isolate fever/diarrhea cases early with ORS hydration.",
            beforeTips = listOf(
                "Stock Oral Rehydration Salts (ORS), water-purification tablets, soap, alcohol sanitizer, and N95/surgical masks.",
                "Keep mosquito nets repaired to block dengue/malaria spikes following monsoon rains."
            ),
            duringTips = listOf(
                "Bring drinking water to a full rolling boil for at least 1 minute (3 minutes at high altitude).",
                "Seek clinic care promptly for persistent high fever, severe dehydration, or bloody diarrhea."
            ),
            afterTips = listOf(
                "Drain stagnant flowerpot/roof puddles after storms to eliminate Aedes mosquito breeding sites."
            ),
            avoidDonts = listOf(
                "Do NOT drink untreated flood-contaminated tube-well water or eat unwashed raw street food during outbreaks.",
                "Do NOT self-medicate antibiotics without medical guidance."
            ),
            matchedAlertCategories = setOf(AlertCategory.OTHER),
            matchedDisasterCategories = setOf(DisasterCategory.OTHER)
        ),
        DisasterSurvivalGuide(
            id = "avalanche_glof",
            title = "Avalanche & Glacial Lake Outburst (GLOF)",
            emoji = "🏔️",
            group = "Geo & Tsunami",
            immediateRule = "Move laterally off steep snow slopes or sprint perpendicular uphill out of mountain river valleys immediately at deep rumbling sounds.",
            beforeTips = listOf(
                "Check mountain weather & avalanche bulletins before trekking steep slopes above 30° incline.",
                "Carry an avalanche whistle, thermal foil blanket, and high-visibility outer layer."
            ),
            duringTips = listOf(
                "If caught in snow slide: discard heavy poles/gear, 'swim' aggressively toward the surface, and cup one hand over mouth/nose to create an air pocket.",
                "For glacial flood surges: abandon valley floor roads & bridges immediately for rocky high ridges."
            ),
            afterTips = listOf(
                "Watch for secondary snow slides or dammed river surges; treat survivors gently for hypothermia."
            ),
            avoidDonts = listOf(
                "Do NOT camp on dry riverbeds below mountain glaciers or beneath overhanging snow cornices."
            ),
            matchedAlertCategories = setOf(AlertCategory.SNOW, AlertCategory.FLASH_FLOOD, AlertCategory.LANDSLIDE),
            matchedDisasterCategories = setOf(DisasterCategory.LANDSLIDE, DisasterCategory.FLOOD)
        ),
        DisasterSurvivalGuide(
            id = "building_fire_smoke",
            title = "Structural Fire, Smoke & Crowd Stampede",
            emoji = "🔥",
            group = "Medical & Power",
            immediateRule = "Stay LOW below toxic smoke where cooler air remains, check closed door handles with back of hand before opening, and never use elevators.",
            beforeTips = listOf(
                "Always note two stair exits whenever entering hotels, shopping malls, high-rises, or stadiums.",
                "Keep an ABC dry-chemical fire extinguisher and smoke alarm battery checked at home."
            ),
            duringTips = listOf(
                "Crawl low under smoke with a damp cloth over nose and mouth toward nearest illuminated stairwell.",
                "If trapped: close door, stuff wet towels at bottom gap, and signal brightly at window for Fire Service rescue.",
                "In dense panicking crowds: keep arms folded protectively over chest, move diagonally toward edges, stay on your feet."
            ),
            afterTips = listOf(
                "Once outside, move well clear of glass facades and falling debris; never re-enter for belongings."
            ),
            avoidDonts = listOf(
                "Never take elevators during fire alarms or open a door whose metal handle feels hot.",
                "Never throw water on electrical or cooking-oil pan fires (smother with lid or use extinguisher)."
            ),
            matchedAlertCategories = setOf(AlertCategory.WILDFIRE),
            matchedDisasterCategories = setOf(DisasterCategory.WILDFIRE)
        )
    )

    val goBagItems: List<GoBagItem> = listOf(
        GoBagItem("water", "Drinking Water (3 Days / 4L per person/day)", "Sealed bottles + water purification tablets", "Essential"),
        GoBagItem("food", "Non-Perishable Dry Food (72h)", "Biscuits, dates, energy bars, canned food + opener", "Essential"),
        GoBagItem("first_aid", "First-Aid Kit & 7-Day Prescriptions", "Bandages, antiseptic, ORS packets, pain/fever meds", "Essential"),
        GoBagItem("flashlight", "Flashlight / Headlamp + Extra Batteries", "Plus waterproof lighter/matches", "Essential"),
        GoBagItem("powerbank", "Charged Power Bank & Cables", "10,000+ mAh + car USB adapter", "Essential"),
        GoBagItem("whistle", "Loud Emergency Whistle", "Signals rescuers under debris without shouting", "Essential"),
        GoBagItem("masks", "N95 / FFP2 Masks & Dust Goggles", "Smoke, volcanic ash, dust & flood mold defense", "Safety"),
        GoBagItem("docs", "Waterproof Folder of IDs & Cash", "NID/Passport copies, blood card, small cash bills", "Safety"),
        GoBagItem("poncho", "Rain Poncho & Thermal Foil Blanket", "Hypothermia & storm protection", "Safety"),
        GoBagItem("radio", "Battery / Hand-Crank Weather Radio", "Works when cell towers go offline", "Comms"),
        GoBagItem("tools", "Multi-Tool, Gloves & Duct Tape", "Shut off valves and protect hands clearing debris", "Tools"),
        GoBagItem("hygiene", "Sanitizer, Wet Wipes & Soap", "Prevent post-flood infection", "Hygiene"),
        GoBagItem("baby_pet", "Infant / Elder / Pet Supplies", "Formula, diapers, spare glasses, pet food", "Family"),
        GoBagItem("shelter_map", "Written Family Contacts & Shelter Map", "In case phone battery dies completely", "Comms")
    )

    val groups: List<String> = listOf("All", "Storms & Rain", "Geo & Tsunami", "Temp & Air", "Medical & Power")

    fun matchForAlert(category: AlertCategory): List<DisasterSurvivalGuide> {
        val exact = allGuides.filter { category in it.matchedAlertCategories }
        return if (exact.isNotEmpty()) exact else listOf(allGuides.last())
    }

    fun matchForActiveHazards(
        alertCategories: Set<AlertCategory>,
        disasterCategories: Set<DisasterCategory>
    ): List<DisasterSurvivalGuide> {
        if (alertCategories.isEmpty() && disasterCategories.isEmpty()) return emptyList()
        return allGuides.filter { g ->
            g.matchedAlertCategories.any { it in alertCategories } ||
                g.matchedDisasterCategories.any { it in disasterCategories }
        }
    }
}
