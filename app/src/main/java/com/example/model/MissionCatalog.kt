package com.example.model

val PHONE_CONTACTS = listOf(
    PhoneContact("moira", "Moira", "Partner & Mission Lead", "M", 0xFFEC4899),
    PhoneContact("tactical", "Tactical", "Ex-Soldier & Weapons", "T", 0xFF22C55E),
    PhoneContact("yennefer", "Yennefer", "Clothes Shop & Intel", "Y", 0xFFA855F7),
    PhoneContact("dave", "Dave Norton", "Police Chief / FBI", "D", 0xFF2563EB),
    PhoneContact("catalina", "Catalina", "Mafia Wildcard", "C", 0xFFF97316),
    PhoneContact("avon", "Avon Hertz", "AI Tech Billionaire", "A", 0xFF06B6D4),
    PhoneContact("peter", "Peter Dreyfuss", "Mafia Boss Don", "P", 0xFFDC2626),
    PhoneContact("smuggler", "Shadow (Smuggler)", "Contraband ($60 / +$220)", "X", 0xFF9333EA)
)

val RADIO_STATIONS = listOf(
    RadioStation(0, "Luma FM", "West Coast Hip-Hop", floatArrayOf(110f, 130.8f, 146.8f, 110f, 164.8f, 146.8f, 130.8f, 98f), 260L),
    RadioStation(1, "Vice Beat", "80s Neon Synthwave", floatArrayOf(196f, 246.9f, 293.7f, 392f, 329.6f, 293.7f, 246.9f, 220f), 220L),
    RadioStation(2, "Luma Rock 99", "Street Rock", floatArrayOf(164.8f, 164.8f, 196f, 220f, 146.8f, 146.8f, 196f, 164.8f), 200L),
    RadioStation(3, "Night Drift", "Midnight Bass", floatArrayOf(98f, 116.5f, 130.8f, 146.8f, 130.8f, 116.5f, 98f, 87.3f), 240L)
)

val STORY_MISSIONS: List<StoryMission> = listOf(
    // ACT I: VILLAGE TO KING'S RISE (M1-M10)
    StoryMission(1, "Act I: Arrival", MissionType.STORY_MOIRA, "Village to City", "Answer Moira's call, drive 1000km East from Luma Village to City (-28, 36)", "$100 + Safe House", 100, -28f, 36f),
    StoryMission(2, "Act I: Arrival", MissionType.STORY_YENNEFER, "First Job", "Visit Yennefer's Shop (38, -42), buy outfit & get Ahmed's Pistol (42 bullets)", "Pistol + 42 Bullets + Style", 150, 38f, -42f),
    StoryMission(3, "Act I: Arrival", MissionType.STORY_TARGETS, "Tactical Training", "Meet Tactical (-85, -35) & shoot 4 training targets", "M16A1 Carbine + 90 Ammo", 250, -85f, -35f, count = 4),
    StoryMission(4, "Act I: Arrival", MissionType.STORY_M4, "Mafia Territory", "Cross Ocean Hwy to Neighbor City (1320, 0) — defeat Claude & Mafia", "$500 + Bat + Respect", 500, 1320f, 0f, count = 3),
    StoryMission(5, "Act I: Arrival", MissionType.STORY_M5, "Police Chase", "Dave Norton Checkpoint (1068, 0): Hands Up, Bribe $150, or escape 120s", "$750 + Street Respect", 750, 1068f, 0f, durationSec = 120f),
    StoryMission(6, "Act I: Arrival", MissionType.STORY_CATALINA, "Catalina Betrayal", "Meet Catalina at East Pier (460, 28) — stop fleeing Alfa GTAM & take her down", "SMG + Alfa Romeo GTAM", 650, 460f, 28f),
    StoryMission(7, "Act I: Arrival", MissionType.STORY_ROBOTS, "Avon Tech", "Fight alongside Tactical & destroy 5 Rogue AI Robots at Tech Plaza (140, 120)", "ARX-160 Rifle + $800", 800, 140f, 120f, count = 5),
    StoryMission(8, "Act I: Arrival", MissionType.STORY_SWAT, "SWAT Attack", "Team up with Tactical & defeat 5 SWAT Units in Downtown (0, 0) siege", "Sniper Rifle + $1,200", 1200, 0f, 0f, count = 5),
    StoryMission(9, "Act I: Arrival", MissionType.STORY_FINAL4V4, "Showdown at Docks", "Dom + Moira + Tactical + Yennefer vs Peter, Claude, Avon & Catalina (1320, 0)", "$2,500 + Syndicate Vault", 2500, 1320f, 0f, count = 4),
    StoryMission(10, "Act I: Arrival", MissionType.REACH, "King's Foundation", "Claim Downtown Mansion (40, -92) & unlock Underground Operations", "Mansion Safe House + $3,000", 3000, 40f, -92f),

    // ACT II: STREET SYNDICATE & CITY WHEELS (M11-M20)
    StoryMission(11, "Act II: Street Hustle", MissionType.TAXI_RUN, "Taxi Night Shift", "Pick up Moira's VIP client & drop them near Central Plaza (80, 48)", "$420 + Street Cred", 420, 80f, 48f),
    StoryMission(12, "Act II: Street Hustle", MissionType.CRANE_JOB, "Harbor Crane Recovery", "Deliver heavy salvage crate to East Freight Yard (410, 180)", "$580 + Dock Permit", 580, 410f, 180f),
    StoryMission(13, "Act II: Street Hustle", MissionType.MOTO_RUN, "Ducati Express Courier", "Rush confidential ledger to North Boulevard (-160, -210)", "$520 + Courier Rep", 520, -160f, -210f),
    StoryMission(14, "Act II: Street Hustle", MissionType.REACH, "Smuggler Dock Drop", "Collect Shadow's encrypted drive at South Pier (478, 130)", "$600 + Intel File", 600, 478f, 130f),
    StoryMission(15, "Act II: Street Hustle", MissionType.SURVIVE_WANTED, "Police Perimeter Run", "Lose or survive 2★ patrol sweep for 35 seconds", "$650 + Escape Instinct", 650, -110f, 95f, durationSec = 35f, stars = 2),
    StoryMission(16, "Act II: Street Hustle", MissionType.KILL_SQUAD, "Downtown Alley Ambush", "Clear 4 rival gangsters blocking West Market (-190, 55)", "$700 + AK-47 Unlock", 700, -190f, 55f, count = 4, role = "mafia", unlockWeapon = WeaponId.AK47),
    StoryMission(17, "Act II: Street Hustle", MissionType.DIVE_SALVAGE, "Shallow Reef Salvage", "Swim east past the beach & dive deep to grab sunken crate (565, 120)", "$850 + Diver Badge", 850, 565f, 120f),
    StoryMission(18, "Act II: Street Hustle", MissionType.REACH, "Runway Midnight Signal", "Reach Airport Runway hangar entrance (-340, -190) before curfew", "$680 + Airfield Key", 680, -340f, -190f),
    StoryMission(19, "Act II: Street Hustle", MissionType.KILL_SQUAD, "Motel Debt Collection", "Take down 4 loan-shark enforcers at South Strip (120, 260)", "$740 + Cash Vault", 740, 120f, 260f, count = 4, role = "mafia"),
    StoryMission(20, "Act II: Street Hustle", MissionType.KILL_SQUAD, "Syndicate Compound Sweep", "Eliminate 5 armored syndicate guards at East Yard (340, -140)", "$1,100 + Deagle Unlock", 1100, 340f, -140f, count = 5, role = "mafia", unlockWeapon = WeaponId.DEAGLE),

    // ACT III: PACIFIC DEEP DIVE & COASTAL OPS (M21-M30)
    StoryMission(21, "Act III: Pacific Depths", MissionType.DIVE_SALVAGE, "Sunken Blackbox", "Dive underwater to the seabed floor & recover flight box (552, -160)", "$920 + Coastal Respect", 920, 552f, -160f),
    StoryMission(22, "Act III: Pacific Depths", MissionType.REACH, "Coast Guard Lookout", "Scout the smugglers' speedboat berth near East Pier (504, 42)", "$640 + Pier Access", 640, 504f, 42f),
    StoryMission(23, "Act III: Pacific Depths", MissionType.DIVE_SALVAGE, "Deep Trench Gold Bars", "Dive -11m deep in Pacific Ocean for lost cartel bullion (630, 210)", "$1,250 + Bullion Cut", 1250, 630f, 210f),
    StoryMission(24, "Act III: Pacific Depths", MissionType.SURVIVE_WANTED, "Harbor Coast Pursuit", "Evade 3★ harbor units for 40 seconds", "$880 + Evasion Bonus", 880, 420f, -40f, durationSec = 40f, stars = 3),
    StoryMission(25, "Act III: Pacific Depths", MissionType.DIVE_SALVAGE, "Catalina's Sunken Safe", "Dive down to Catalina's wrecked yacht cargo (710, -240)", "$1,350 + Vault Codes", 1350, 710f, -240f),
    StoryMission(26, "Act III: Pacific Depths", MissionType.CRANE_JOB, "Pier Container Hoist", "Move heavy harbor crane cargo to Seaside Dock (465, -260)", "$790 + Port Cut", 790, 465f, -260f),
    StoryMission(27, "Act III: Pacific Depths", MissionType.DIVE_SALVAGE, "Subsea Server Relay", "Dive beneath the waves to tap Avon's subsea node (680, 140)", "$1,300 + Firewall Key", 1300, 680f, 140f),
    StoryMission(28, "Act III: Pacific Depths", MissionType.KILL_SQUAD, "Beachside Sniper Nest", "Neutralize 5 Mafia lookouts overlooking East Coast (445, -180)", "$980 + Shotgun Unlock", 980, 445f, -180f, count = 5, role = "mafia", unlockWeapon = WeaponId.SHOTGUN),
    StoryMission(29, "Act III: Pacific Depths", MissionType.TAXI_RUN, "Boardwalk VIP Transfer", "Escort diplomat smoothly from Beachfront to Downtown (18, 86)", "$720 + Diplomatic Pass", 720, 18f, 86f),
    StoryMission(30, "Act III: Pacific Depths", MissionType.KILL_SQUAD, "Pier Warehouse Raid", "Storm the smuggling warehouse & defeat 6 armed guards (468, 220)", "$1,450 + Harbor Control", 1450, 468f, 220f, count = 6, role = "mafia"),

    // ACT IV: MOTORCYCLE SYNDICATE & HIGHWAY WARS (M31-M40)
    StoryMission(31, "Act IV: Highway Wars", MissionType.MOTO_RUN, "Neon Streetbike Sprint", "Race through Midtown avenues to West Junction (-280, 140)", "$760 + Bike Tune", 760, -280f, 140f),
    StoryMission(32, "Act IV: Highway Wars", MissionType.REACH, "Bridge Supply Drop", "Pick up Tactical's ammo crate on Ocean Highway (690, 0)", "$700 + Rifle Ammo", 700, 690f, 0f),
    StoryMission(33, "Act IV: Highway Wars", MissionType.MOTO_RUN, "Superbike Bridge Dash", "Blast full throttle across Ocean Highway into Neighbor City (1210, 0)", "$890 + Speed Demon", 890, 1210f, 0f),
    StoryMission(34, "Act IV: Highway Wars", MissionType.KILL_SQUAD, "Highway Toll Ambush", "Clear 5 cartel gunmen blocking Neighbor Tollgate (1150, 28)", "$1,050 + Passage Rights", 1050, 1150f, 28f, count = 5, role = "mafia"),
    StoryMission(35, "Act IV: Highway Wars", MissionType.CRANE_JOB, "Wrecked Convoy Tow", "Clear overturned convoy frame back to West Yard (-240, -120)", "$880 + Salvage Fee", 880, -240f, -120f),
    StoryMission(36, "Act IV: Highway Wars", MissionType.KILL_SQUAD, "Neighbor Alley Sweep", "Eliminate 6 rival bikers holding North Plaza (1360, -140)", "$1,180 + Club Respect", 1180, 1360f, -140f, count = 6, role = "mafia"),
    StoryMission(37, "Act IV: Highway Wars", MissionType.TAXI_RUN, "Downtown Taxi Surge", "Complete rush-hour executive drop at Tech Square (165, -75)", "$740 + Tip Bonus", 740, 165f, -75f),
    StoryMission(38, "Act IV: Highway Wars", MissionType.REACH, "Fuel Depot Sabotage", "Plant tracker at West Fuel Station (-365, 225)", "$820 + Syndicate Intel", 820, -365f, 225f),
    StoryMission(39, "Act IV: Highway Wars", MissionType.MOTO_RUN, "Hyperbike Circuit", "Complete high-speed loop back to Moira's Hub (-30, 32)", "$950 + Racing Crown", 950, -30f, 32f),
    StoryMission(40, "Act IV: Highway Wars", MissionType.KILL_SQUAD, "Cartel Enforcer Purge", "Defeat 6 heavy enforcers invading South Docks (210, 340)", "$1,600 + Highway King", 1600, 210f, 340f, count = 6, role = "mafia"),

    // ACT V: AVON HERTZ & CYBERNETIC UPRISING (M41-M50)
    StoryMission(41, "Act V: Cyber Uprising", MissionType.REACH, "Avon Signal Trace", "Triangulate encrypted AI tower at North Tech (-60, -280)", "$860 + Scanner", 860, -60f, -280f),
    StoryMission(42, "Act V: Cyber Uprising", MissionType.KILL_SQUAD, "Tech Plaza Drone Purge", "Destroy 5 rogue Avon combat drones at Tech Plaza (155, 135)", "$1,250 + Tech Scrap", 1250, 155f, 135f, count = 5, role = "robot"),
    StoryMission(43, "Act V: Cyber Uprising", MissionType.DIVE_SALVAGE, "Underwater Fiber Tap", "Dive underwater off East Pier & splice Avon's fiber cable (590, -95)", "$1,400 + Root Access", 1400, 590f, -95f),
    StoryMission(44, "Act V: Cyber Uprising", MissionType.CRANE_JOB, "EMP Battery Haul", "Transport shielded EMP generator to Tactical Yard (-85, -35)", "$1,050 + EMP Charge", 1050, -85f, -35f),
    StoryMission(45, "Act V: Cyber Uprising", MissionType.KILL_SQUAD, "North Firewall Breach", "Smash 6 armored AI sentinels guarding North Grid (240, -310)", "$1,420 + Cyber Breach", 1420, 240f, -310f, count = 6, role = "robot"),
    StoryMission(46, "Act V: Cyber Uprising", MissionType.MOTO_RUN, "Cyber-Bike Interceptor", "Chase rogue data courier before West Tunnel (-410, -20)", "$1,080 + Encrypted Key", 1080, -410f, -20f),
    StoryMission(47, "Act V: Cyber Uprising", MissionType.DIVE_SALVAGE, "Deep Abyss AI Core", "Dive -11m deep to extract Avon's submerged quantum core (760, 190)", "$1,650 + Quantum Core", 1650, 760f, 190f),
    StoryMission(48, "Act V: Cyber Uprising", MissionType.KILL_SQUAD, "Airport Hangar Lockdown", "Clear 6 robotic security units near Runway Hub (-310, -240)", "$1,500 + Hangar Safe", 1500, -310f, -240f, count = 6, role = "robot"),
    StoryMission(49, "Act V: Cyber Uprising", MissionType.KILL_SQUAD, "Tactical Defense Line", "Hold Midtown Crossing with Tactical against 6 AI units (0, -140)", "$1,580 + Heavy Armor", 1580, 0f, -140f, count = 6, role = "robot"),
    StoryMission(50, "Act V: Cyber Uprising", MissionType.KILL_SQUAD, "Server Farm Meltdown", "Destroy Avon's 7 elite Cyber-Guards at Mainframe Plaza (185, 195)", "$2,200 + Cyber Victor", 2200, 185f, 195f, count = 7, role = "robot"),

    // ACT VI: FBI FILES & DAVE NORTON'S SHADOW WAR (M51-M60)
    StoryMission(51, "Act VI: FBI Shadow War", MissionType.REACH, "Dave's Dead Drop", "Meet FBI contact discreetly behind Civic Bank (-145, 190)", "$920 + Federal Dossier", 920, -145f, 190f),
    StoryMission(52, "Act VI: FBI Shadow War", MissionType.TAXI_RUN, "Undercover Taxi Pickup", "Extract informant quietly in a cab to Yennefer Boutique (38, -42)", "$960 + Witness Intel", 960, 38f, -42f),
    StoryMission(53, "Act VI: FBI Shadow War", MissionType.SURVIVE_WANTED, "Black-Ops Manhunt", "Outsmart 4★ federal lockdown for 55 seconds", "$1,350 + Ghost Protocol", 1350, -260f, 260f, durationSec = 55f, stars = 4),
    StoryMission(54, "Act VI: FBI Shadow War", MissionType.KILL_SQUAD, "Evidence Vault Raid", "Eliminate 6 corrupt tactical agents guarding East Annex (280, 95)", "$1,480 + Vault Drive", 1480, 280f, 95f, count = 6, role = "swat"),
    StoryMission(55, "Act VI: FBI Shadow War", MissionType.DIVE_SALVAGE, "Submerged Evidence Case", "Dive underwater to retrieve dumped federal blackbox (615, 290)", "$1,550 + Clean Slate", 1550, 615f, 290f),
    StoryMission(56, "Act VI: FBI Shadow War", MissionType.REACH, "Safe House Relocation", "Escort federal files safely to West Villa (-310, 85)", "$1,020 + Safe Route", 1020, -310f, 85f),
    StoryMission(57, "Act VI: FBI Shadow War", MissionType.KILL_SQUAD, "Witness Ambush Defense", "Repel 6 strike-team mercenaries attacking Midtown (-95, 110)", "$1,540 + Tactical Honor", 1540, -95f, 110f, count = 6, role = "swat"),
    StoryMission(58, "Act VI: FBI Shadow War", MissionType.CRANE_JOB, "Armored Van Extraction", "Tow seized federal transport to Industrial Depot (-220, -290)", "$1,280 + Hardware Cut", 1280, -220f, -290f),
    StoryMission(59, "Act VI: FBI Shadow War", MissionType.MOTO_RUN, "Freeway Phantom Escape", "Weave past blockades on bike to East Pier (460, 28)", "$1,190 + Zero Trace", 1190, 460f, 28f),
    StoryMission(60, "Act VI: FBI Shadow War", MissionType.KILL_SQUAD, "Federal Strike Break", "Defeat 7 heavy SWAT operators sealing Central Loop (15, -18)", "$2,400 + Shadow Immunity", 2400, 15f, -18f, count = 7, role = "swat"),

    // ACT VII: NEIGHBOR CITY MAFIA CONQUEST (M61-M70)
    StoryMission(61, "Act VII: Neighbor Conquest", MissionType.REACH, "Bridgehead Recon", "Cross Ocean Highway into Neighbor City Plaza (1220, 45)", "$1,100 + Foothold", 1100, 1220f, 45f),
    StoryMission(62, "Act VII: Neighbor Conquest", MissionType.KILL_SQUAD, "Neighbor Docks Clearance", "Eliminate 6 Mafia dock enforcers (1160, -120)", "$1,520 + Pier Control", 1520, 1160f, -120f, count = 6, role = "mafia"),
    StoryMission(63, "Act VII: Neighbor Conquest", MissionType.CRANE_JOB, "Mafia Armored Hauler", "Confiscate heavy syndicate truck into East Plaza (1380, 90)", "$1,400 + Cartel Cash", 1400, 1380f, 90f),
    StoryMission(64, "Act VII: Neighbor Conquest", MissionType.DIVE_SALVAGE, "Shipwreck Gold Salvage", "Dive deep underwater between cities for sunken gold chest (820, -180)", "$1,950 + Treasure Chest", 1950, 820f, -180f),
    StoryMission(65, "Act VII: Neighbor Conquest", MissionType.KILL_SQUAD, "East Turf Shootout", "Sweep 6 Peter Dreyfuss gunmen out of Old Market (1430, -85)", "$1,680 + District Cut", 1680, 1430f, -85f, count = 6, role = "mafia"),
    StoryMission(66, "Act VII: Neighbor Conquest", MissionType.TAXI_RUN, "Casino Don Shuttle", "Infiltrate Neighbor Strip by taxi to Grand Vault (1320, 140)", "$1,320 + High Roller", 1320, 1320f, 140f),
    StoryMission(67, "Act VII: Neighbor Conquest", MissionType.KILL_SQUAD, "Casino District Blitz", "Neutralize 7 elite cartel lieutenants in Neighbor Center (1335, 10)", "$1,920 + Casino Deed", 1920, 1335f, 10f, count = 7, role = "mafia"),
    StoryMission(68, "Act VII: Neighbor Conquest", MissionType.MOTO_RUN, "Coastline Escape Run", "Ride across Ocean Highway back to East Beach (485, 0)", "$1,350 + Untouchable", 1350, 485f, 0f),
    StoryMission(69, "Act VII: Neighbor Conquest", MissionType.KILL_SQUAD, "Peter's Inner Guard", "Break Peter's 7 veteran bodyguards in East Quarter (1475, 12)", "$2,150 + Mafia Crown", 2150, 1475f, 12f, count = 7, role = "mafia"),
    StoryMission(70, "Act VII: Neighbor Conquest", MissionType.REACH, "Neighbor City Annexed", "Raise Dom's flag at Neighbor City Monument (1320, -45)", "$2,800 + Dual City Boss", 2800, 1320f, -45f),

    // ACT VIII: STORM OVER LUMA VILLAGE (M71-M78)
    StoryMission(71, "Act VIII: Village Return", MissionType.REACH, "Return to Luma Village", "Drive West 1000km back to Luma Village Roots (-995, 0)", "$1,450 + Home Respect", 1450, -995f, 0f),
    StoryMission(72, "Act VIII: Village Return", MissionType.KILL_SQUAD, "Village Raid Defense", "Defeat 6 raiders threatening Luma Village (-970, 28)", "$1,850 + Village Hero", 1850, -970f, 28f, count = 6, role = "mafia"),
    StoryMission(73, "Act VIII: Village Return", MissionType.MOTO_RUN, "Desert Highway Convoy", "Race back East on two wheels to City Outskirts (-420, 0)", "$1,420 + Highway Ace", 1420, -420f, 0f),
    StoryMission(74, "Act VIII: Village Return", MissionType.DIVE_SALVAGE, "Sunken Heritage Chest", "Dive deep off South Beach to rescue family vault (585, 360)", "$2,100 + Legacy Relic", 2100, 585f, 360f),
    StoryMission(75, "Act VIII: Village Return", MissionType.SURVIVE_WANTED, "Downtown Martial Law", "Survive 4★ total lockdown pursuit for 60 seconds", "$2,250 + Iron Will", 2250, 0f, 0f, durationSec = 60f, stars = 4),
    StoryMission(76, "Act VIII: Village Return", MissionType.KILL_SQUAD, "SWAT Command Purge", "Dismantle 7 armored SWAT responders at Civic Square (-65, 165)", "$2,350 + Heavy Firepower", 2350, -65f, 165f, count = 7, role = "swat"),
    StoryMission(77, "Act VIII: Village Return", MissionType.CRANE_JOB, "Heavy Hauler Rescue", "Haul seized bullion rig back to Downtown Garage (-28, 36)", "$1,750 + Crew Payday", 1750, -28f, 36f),
    StoryMission(78, "Act VIII: Village Return", MissionType.REACH, "Alliance War Council", "Regroup with Moira, Tactical & Yennefer at Central Plaza (25, -25)", "$1,900 + Final Prep", 1900, 25f, -25f),

    // ACT IX: THE GRAND EMPIRE FINALE (M79-M84)
    StoryMission(79, "Act IX: Empire Finale", MissionType.DIVE_SALVAGE, "Abyssal Vault Key", "Dive to the deep Pacific trench & recover Master Key (880, 240)", "$2,600 + Master Key", 2600, 880f, 240f),
    StoryMission(80, "Act IX: Empire Finale", MissionType.MOTO_RUN, "Airport Interceptor Run", "Sprint by bike to lock down the runway jet gate (-360, -210)", "$1,980 + Airspace Locked", 1980, -360f, -210f),
    StoryMission(81, "Act IX: Empire Finale", MissionType.KILL_SQUAD, "Cyber-Mafia Citadel", "Crush 8 hybrid AI-Mafia shock troops at Tech Plaza (140, 120)", "$2,900 + Citadel Broken", 2900, 140f, 120f, count = 8, role = "robot"),
    StoryMission(82, "Act IX: Empire Finale", MissionType.SURVIVE_WANTED, "Citywide Manhunt", "Outlast 5★ maximum heat across Los Santos for 75 seconds", "$3,200 + Unbroken Legend", 3200, 240f, 0f, durationSec = 75f, stars = 5),
    StoryMission(83, "Act IX: Empire Finale", MissionType.KILL_SQUAD, "Last Stand at East Pier", "Wipe out the final 8 syndicate holdouts by the ocean (455, 10)", "$4,000 + Undisputed Ruler", 4000, 455f, 10f, count = 8, role = "mafia"),
    StoryMission(84, "Act IX: Empire Finale", MissionType.REACH, "Emperor of Luma V", "Return to your Gold Mansion (40, -92) & claim the entire Empire!", "$25,000 + Emperor Crown + All Weapons", 25000, 40f, -92f)
)
