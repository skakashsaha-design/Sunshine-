package com.example.data.local

import com.example.domain.model.EmergencyNumberEntry

object EmergencyNumbersDataset {

    val allEntries: List<EmergencyNumberEntry> = listOf(
        // Bangladesh (Comprehensive National, Weather, Utility & Rescue Helplines)
        EmergencyNumberEntry("BD", "Bangladesh", "National Emergency Service (Police / Fire / Ambulance)", "National Emergency Service", "999", "National Emergency", "Bangladesh Government ICT Division", "2025-10"),
        EmergencyNumberEntry("BD", "Bangladesh", "Bangladesh Meteorological Department (BMD)", "Weather & Cyclone IVR Forecast", "1090", "Weather Service", "BMD / DDM Verified", "2025-10"),
        EmergencyNumberEntry("BD", "Bangladesh", "Department of Disaster Management (DDM)", "Disaster Early Warning Hotline", "10941", "Disaster Service", "DDM Bangladesh", "2025-10"),
        EmergencyNumberEntry("BD", "Bangladesh", "Bangladesh Fire Service & Civil Defence", "Fire & Rescue Control Room", "16163", "Fire & Rescue", "FSCD Bangladesh", "2025-10"),
        EmergencyNumberEntry("BD", "Bangladesh", "Shastho Batayon (DGHS)", "24/7 Medical Helpline & Ambulance", "16263", "Medical", "Ministry of Health BD", "2025-10"),
        EmergencyNumberEntry("BD", "Bangladesh", "Bangladesh Coast Guard", "Maritime Search & Rescue", "16111", "Coast Guard", "Bangladesh Coast Guard", "2025-10"),
        EmergencyNumberEntry("BD", "Bangladesh", "National Women & Children Helpline", "Emergency Protection & Rescue", "109", "Crisis Helpline", "Ministry of Women & Children Affairs", "2025-10"),
        EmergencyNumberEntry("BD", "Bangladesh", "Child Helpline Bangladesh", "24/7 Child Protection & Rescue", "1098", "Crisis Helpline", "Dept. of Social Services BD", "2025-10"),
        EmergencyNumberEntry("BD", "Bangladesh", "DESCO / DPDC Power Support", "Electricity Outage & Line Hazard", "16116", "Utilities", "Dhaka Power Utilities", "2025-10"),
        EmergencyNumberEntry("BD", "Bangladesh", "Titas Gas Transmission", "Gas Leak Emergency", "16496", "Utilities", "Titas Gas", "2025-10"),
        EmergencyNumberEntry("BD", "Bangladesh", "Dhaka WASA", "Water Supply & Drainage", "16162", "Utilities", "Dhaka WASA", "2025-10"),
        EmergencyNumberEntry("BD", "Bangladesh", "Bangladesh Government Info Service", "National Citizen & Relief Helpline", "333", "Government", "a2i Bangladesh", "2025-10"),
        EmergencyNumberEntry("BD", "Bangladesh", "Krishi Call Center (MOA)", "Agriculture & Storm Crop Advisory", "16123", "Weather Service", "Ministry of Agriculture BD", "2025-10"),
        EmergencyNumberEntry("BD", "Bangladesh", "Bangladesh Railway Helpline", "Rail Transit & Safety Assistance", "131", "Transport", "Bangladesh Railway", "2025-10"),
        EmergencyNumberEntry("BD", "Bangladesh", "RAB / Bomb Disposal & Counter-Terror", "Explosive Threat & Bomb Disposal Squad (via 999 / DMP CTTC)", "999", "Bomb Squad", "Bangladesh Police / RAB Bomb Squad", "2025-10"),
        EmergencyNumberEntry("BD", "Bangladesh", "Dhaka Medical College Hospital Emergency", "24/7 National Trauma, Burn & Antivenom Center", "+880255165088", "Medical", "DMCH Dhaka", "2025-10"),
        EmergencyNumberEntry("BD", "Bangladesh", "National Burn & Plastic Surgery Institute", "24/7 Burn & Fire Injury Emergency", "16263", "Medical", "SHNIBPS Dhaka", "2025-10"),

        // India
        EmergencyNumberEntry("IN", "India", "ERSS India", "Single Emergency Number (Police / Fire / Medical)", "112", "National Emergency", "MHA Government of India", "2025-10"),
        EmergencyNumberEntry("IN", "India", "National Disaster Management Authority", "NDMA Disaster Helpline", "1078", "Disaster Service", "NDMA India", "2025-10"),
        EmergencyNumberEntry("IN", "India", "State Disaster Relief Control", "State Disaster Management Helpline", "1070", "Disaster Service", "NDMA / SDMA India", "2025-10"),
        EmergencyNumberEntry("IN", "India", "India Police", "Police Emergency", "100", "Police", "Government of India", "2025-10"),
        EmergencyNumberEntry("IN", "India", "Fire & Rescue India", "Fire Service", "101", "Fire & Rescue", "Government of India", "2025-10"),
        EmergencyNumberEntry("IN", "India", "Ambulance Service (EMRI)", "Medical Emergency Ambulance", "108", "Medical", "NHM India", "2025-10"),
        EmergencyNumberEntry("IN", "India", "Maternal & Patient Ambulance", "Medical Transport Helpline", "102", "Medical", "NHM India", "2025-10"),
        EmergencyNumberEntry("IN", "India", "NSG / State Bomb Detection & Disposal", "Suspicious Object & Bomb Disposal Dispatch (Dial 112)", "112", "Bomb Squad", "MHA / State Police India", "2025-10"),
        EmergencyNumberEntry("IN", "India", "AIIMS National Poisons Info Centre", "24/7 Poison & Snakebite Toxicity Support", "1800116117", "Poison Control", "AIIMS New Delhi", "2025-10"),
        EmergencyNumberEntry("IN", "India", "Highway & Road Accident Helpline", "Road Rescue & Trauma Support", "1073", "Transport", "Ministry of Road Transport", "2025-10"),
        EmergencyNumberEntry("IN", "India", "Childline India", "24/7 Child Emergency Helpline", "1098", "Crisis Helpline", "MWCD India", "2025-10"),
        EmergencyNumberEntry("IN", "India", "Women Helpline", "Emergency Support for Women", "1091", "Crisis Helpline", "Government of India", "2025-10"),

        // United States & Canada
        EmergencyNumberEntry("US", "United States", "US Public Safety Answering Point", "Police, Fire & Ambulance (Incl. Bomb Disposal Dispatch)", "911", "National Emergency", "FCC / US Gov", "2025-10"),
        EmergencyNumberEntry("US", "United States", "FBI Weapons / Bomb Squad Dispatch", "Federal Threat & Explosive Ordnance Tip Line", "18002255324", "Bomb Squad", "FBI / Local Bomb Squad", "2025-10"),
        EmergencyNumberEntry("US", "United States", "Poison Control National Center", "24/7 Poison & Chemical Exposure", "18002221222", "Poison Control", "America's Poison Centers", "2025-10"),
        EmergencyNumberEntry("US", "United States", "FEMA Disaster Assistance", "Federal Disaster Relief & Shelter Info", "18006213362", "Disaster Service", "FEMA US Gov", "2025-10"),
        EmergencyNumberEntry("US", "United States", "988 Lifeline", "Suicide & Crisis Lifeline", "988", "Crisis Helpline", "SAMHSA US Gov", "2025-10"),
        EmergencyNumberEntry("US", "United States", "511 Traffic & Weather Roadline", "Highway & Storm Travel Info", "511", "Transport", "US DOT", "2025-10"),
        EmergencyNumberEntry("CA", "Canada", "Canada 9-1-1", "Police, Fire & Ambulance", "911", "National Emergency", "CRTC Canada", "2025-10"),
        EmergencyNumberEntry("CA", "Canada", "811 HealthLink / Info-Santé", "Non-Emergency Medical Nurse Line", "811", "Medical", "Provincial Health Canada", "2025-10"),
        EmergencyNumberEntry("CA", "Canada", "988 Suicide Crisis Helpline", "24/7 Mental Health Crisis Support", "988", "Crisis Helpline", "Government of Canada", "2025-10"),

        // United Kingdom
        EmergencyNumberEntry("GB", "United Kingdom", "UK Emergency Services", "Police, Fire, Ambulance & Coastguard", "999", "National Emergency", "GOV.UK", "2025-10"),
        EmergencyNumberEntry("GB", "United Kingdom", "EU / Mobile Emergency Line", "Unified UK Emergency Access (Incl. EOD Bomb Disposal)", "112", "Bomb Squad", "GOV.UK / UK Police EOD", "2025-10"),
        EmergencyNumberEntry("GB", "United Kingdom", "NHS 111", "Urgent Medical Advice", "111", "Medical", "NHS UK", "2025-10"),
        EmergencyNumberEntry("GB", "United Kingdom", "UK Power Networks / ENA", "National Power Cut Emergency", "105", "Utilities", "Energy Networks Assoc. UK", "2025-10"),
        EmergencyNumberEntry("GB", "United Kingdom", "National Gas Emergency", "Gas Leak Emergency Helpline", "0800111999", "Utilities", "National Gas UK", "2025-10"),
        EmergencyNumberEntry("GB", "United Kingdom", "Environment Agency Floodline", "Flood Warnings & Advice", "03459881188", "Disaster Service", "GOV.UK Floodline", "2025-10"),

        // Japan & South Korea & China & Taiwan
        EmergencyNumberEntry("JP", "Japan", "National Police Agency", "Police Emergency & EOD Dispatch", "110", "Police", "Government of Japan", "2025-10"),
        EmergencyNumberEntry("JP", "Japan", "Fire & Disaster Management Agency", "Fire, Ambulance & Rescue", "119", "Fire & Rescue", "FDMA Japan", "2025-10"),
        EmergencyNumberEntry("JP", "Japan", "Japan Coast Guard", "Maritime & Coastal Emergency", "118", "Coast Guard", "Japan Coast Guard", "2025-10"),
        EmergencyNumberEntry("JP", "Japan", "NTT Disaster Voice Messaging", "Disaster Emergency Message Dial", "171", "Disaster Service", "NTT / Cabinet Office JP", "2025-10"),
        EmergencyNumberEntry("JP", "Japan", "Emergency Medical Consultation", "Tokyo & Major Prefectures Triage", "#7119", "Medical", "FDMA Japan", "2025-10"),
        EmergencyNumberEntry("KR", "South Korea", "Fire, Rescue & Ambulance", "119 Emergency Dispatch", "119", "Fire & Rescue", "MOIS Korea", "2025-10"),
        EmergencyNumberEntry("KR", "South Korea", "Korea National Police", "Police & Counter-Explosive Dispatch", "112", "Police", "KNPA Korea", "2025-10"),
        EmergencyNumberEntry("KR", "South Korea", "Korea Coast Guard", "Maritime Distress & Rescue", "122", "Coast Guard", "KCG Korea", "2025-10"),
        EmergencyNumberEntry("CN", "China", "China Police Emergency", "Public Security Police", "110", "Police", "MPS China", "2025-10"),
        EmergencyNumberEntry("CN", "China", "China Fire & Rescue", "Fire & Disaster Rescue", "119", "Fire & Rescue", "MEM China", "2025-10"),
        EmergencyNumberEntry("CN", "China", "China Medical Ambulance", "Emergency Medical Dispatch", "120", "Medical", "NHC China", "2025-10"),
        EmergencyNumberEntry("CN", "China", "China Maritime Search & Rescue", "Sea Distress & Vessel Rescue", "12395", "Coast Guard", "MSA China", "2025-10"),
        EmergencyNumberEntry("TW", "Taiwan", "Taiwan Police", "Police Emergency", "110", "Police", "NPA Taiwan", "2025-10"),
        EmergencyNumberEntry("TW", "Taiwan", "Taiwan Fire & Ambulance", "Fire, Rescue & EMS", "119", "Fire & Rescue", "NFA Taiwan", "2025-10"),
        EmergencyNumberEntry("TW", "Taiwan", "Taiwan Coast Guard", "Maritime Emergency", "118", "Coast Guard", "CGA Taiwan", "2025-10"),

        // South & Southeast Asia
        EmergencyNumberEntry("NP", "Nepal", "Nepal Police", "Police Emergency", "100", "Police", "Nepal Government", "2025-10"),
        EmergencyNumberEntry("NP", "Nepal", "Nepal Fire & Ambulance", "Fire Service (101) / Ambulance (102)", "101", "Fire & Rescue", "Nepal Government", "2025-10"),
        EmergencyNumberEntry("NP", "Nepal", "Nepal Emergency Medical", "Ambulance Service", "102", "Medical", "Nepal Red Cross / Gov", "2025-10"),
        EmergencyNumberEntry("PK", "Pakistan", "Rescue 1122", "Emergency Rescue, Fire & Medical", "1122", "National Emergency", "Rescue 1122 Pakistan", "2025-10"),
        EmergencyNumberEntry("PK", "Pakistan", "Pakistan Police & Bomb Disposal Dispatch", "Police & BDS Dispatch (15)", "15", "Bomb Squad", "Pakistan Police / BDS", "2025-10"),
        EmergencyNumberEntry("LK", "Sri Lanka", "Sri Lanka Police", "Police Emergency", "119", "Police", "Sri Lanka Police", "2025-10"),
        EmergencyNumberEntry("LK", "Sri Lanka", "Suwa Seriya Ambulance", "24/7 Free Pre-Hospital Ambulance", "1990", "Medical", "1990 Suwa Seriya Foundation", "2025-10"),
        EmergencyNumberEntry("LK", "Sri Lanka", "Disaster Management Centre", "DMC Disaster Call Center", "117", "Disaster Service", "DMC Sri Lanka", "2025-10"),
        EmergencyNumberEntry("MV", "Maldives", "Maldives Police Service", "Police Emergency", "119", "Police", "Maldives Gov", "2025-10"),
        EmergencyNumberEntry("MV", "Maldives", "MNDF Fire & Coast Guard", "Fire (118) / Maritime Rescue (191)", "118", "Fire & Rescue", "MNDF Maldives", "2025-10"),
        EmergencyNumberEntry("MV", "Maldives", "Maldives Ambulance", "Emergency Medical Rescue", "102", "Medical", "HPA Maldives", "2025-10"),
        EmergencyNumberEntry("MM", "Myanmar", "Myanmar Emergency Police", "Police (199) / Fire (191) / EMS (192)", "199", "Police", "Myanmar Gov", "2025-10"),
        EmergencyNumberEntry("TH", "Thailand", "Thailand Police", "Police Emergency", "191", "Police", "Royal Thai Police", "2025-10"),
        EmergencyNumberEntry("TH", "Thailand", "Thailand Medical EMS", "National Emergency Medical Institute", "1669", "Medical", "NIEMS Thailand", "2025-10"),
        EmergencyNumberEntry("TH", "Thailand", "Thailand Fire & Rescue", "Fire Emergency", "199", "Fire & Rescue", "DDPM Thailand", "2025-10"),
        EmergencyNumberEntry("TH", "Thailand", "Thailand Disaster Hotline", "Dept. of Disaster Prevention & Mitigation", "1784", "Disaster Service", "DDPM Thailand", "2025-10"),
        EmergencyNumberEntry("MY", "Malaysia", "MERS 999", "Police, Fire, Ambulance & Civil Defence", "999", "National Emergency", "Malaysia Gov", "2025-10"),
        EmergencyNumberEntry("MY", "Malaysia", "APMM Maritime Rescue", "Coast Guard Distress Line", "999", "Coast Guard", "MMEA Malaysia", "2025-10"),
        EmergencyNumberEntry("SG", "Singapore", "Singapore Police Force", "Police Emergency", "999", "Police", "Gov.sg", "2025-10"),
        EmergencyNumberEntry("SG", "Singapore", "SCDF", "Fire & Emergency Ambulance", "995", "Fire & Rescue", "SCDF Singapore", "2025-10"),
        EmergencyNumberEntry("ID", "Indonesia", "Layanan Darurat 112", "National Emergency Call", "112", "National Emergency", "Kominfo Indonesia", "2025-10"),
        EmergencyNumberEntry("ID", "Indonesia", "BASARNAS Search & Rescue", "National Disaster & SAR Agency", "115", "Disaster Service", "BASARNAS Indonesia", "2025-10"),
        EmergencyNumberEntry("ID", "Indonesia", "Indonesia Ambulance", "Emergency Medical Service", "118", "Medical", "Ministry of Health ID", "2025-10"),
        EmergencyNumberEntry("PH", "Philippines", "Philippines Unified 911", "Police, Fire & Medical Rescue", "911", "National Emergency", "DILG Philippines", "2025-10"),
        EmergencyNumberEntry("PH", "Philippines", "Philippine Red Cross", "Disaster Relief, Blood & Ambulance", "143", "Disaster Service", "Philippine Red Cross", "2025-10"),
        EmergencyNumberEntry("VN", "Vietnam", "Vietnam Police", "Police Emergency", "113", "Police", "MPS Vietnam", "2025-10"),
        EmergencyNumberEntry("VN", "Vietnam", "Vietnam Fire / Ambulance", "Fire (114) / Medical EMS (115)", "114", "Fire & Rescue", "Vietnam Gov", "2025-10"),

        // Middle East
        EmergencyNumberEntry("AE", "United Arab Emirates", "UAE Police", "Police Emergency", "999", "Police", "UAE Government", "2025-10"),
        EmergencyNumberEntry("AE", "United Arab Emirates", "UAE Ambulance / Civil Defence", "Ambulance (998) / Fire (997)", "998", "Medical", "UAE Government", "2025-10"),
        EmergencyNumberEntry("SA", "Saudi Arabia", "Saudi Unified Emergency", "Security, Fire & Medical", "911", "National Emergency", "MOI Saudi Arabia", "2025-10"),
        EmergencyNumberEntry("SA", "Saudi Arabia", "Saudi Red Crescent", "Emergency Ambulance Dispatch", "997", "Medical", "SRCA Saudi Arabia", "2025-10"),
        EmergencyNumberEntry("QA", "Qatar", "Qatar National Emergency", "Police, Fire & Ambulance", "999", "National Emergency", "MOI Qatar", "2025-10"),
        EmergencyNumberEntry("KW", "Kuwait", "Kuwait Emergency", "Police, Fire & Ambulance", "112", "National Emergency", "MOI Kuwait", "2025-10"),
        EmergencyNumberEntry("OM", "Oman", "Royal Oman Police Emergency", "Police, Fire, Rescue & Medical", "9999", "National Emergency", "ROP Oman", "2025-10"),
        EmergencyNumberEntry("TR", "Turkey", "112 Unified Emergency / AFAD", "Police, Fire, Medical & Disaster", "112", "National Emergency", "Ministry of Interior TR", "2025-10"),
        EmergencyNumberEntry("TR", "Turkey", "Turkish Coast Guard", "Maritime Search & Rescue", "158", "Coast Guard", "Turkish Coast Guard", "2025-10"),

        // Europe
        EmergencyNumberEntry("DE", "Germany", "Notruf Deutschland", "Fire, Medical & EU Emergency (Police 110)", "112", "National Emergency", "BBK Germany", "2025-10"),
        EmergencyNumberEntry("DE", "Germany", "Polizei Notruf", "German Police Emergency", "110", "Police", "Polizei Germany", "2025-10"),
        EmergencyNumberEntry("FR", "France", "EU Emergency / Sécurité Civile", "Unified Emergency (SAMU 15 / Fire 18)", "112", "National Emergency", "Gouvernement.fr", "2025-10"),
        EmergencyNumberEntry("FR", "France", "SAMU Medical France", "Medical Emergency", "15", "Medical", "Ministère de la Santé FR", "2025-10"),
        EmergencyNumberEntry("ES", "Spain", "112 Emergencias", "Police, Fire & Medical", "112", "National Emergency", "Gobierno de España", "2025-10"),
        EmergencyNumberEntry("IT", "Italy", "Numero Unico Emergenze", "Police, Fire & Medical", "112", "National Emergency", "Ministero dell'Interno IT", "2025-10"),
        EmergencyNumberEntry("IT", "Italy", "Guardia Costiera Italy", "Maritime & Sea Rescue", "1530", "Coast Guard", "Guardia Costiera IT", "2025-10"),
        EmergencyNumberEntry("NL", "Netherlands", "Alarmnummer Nederland", "Police, Fire & Ambulance", "112", "National Emergency", "Rijksoverheid NL", "2025-10"),
        EmergencyNumberEntry("CH", "Switzerland", "Swiss Emergency Medical / Air Rescue", "Ambulance (144) / REGA Alpine Rescue (1414)", "144", "Medical", "Swiss Confederation", "2025-10"),
        EmergencyNumberEntry("PL", "Poland", "Numer Alarmowy 112", "Unified Police, Fire & Medical", "112", "National Emergency", "Gov.pl", "2025-10"),

        // Bangladesh Divisional, Highway, Disaster, Burn, Poison & Hospital Hotlines
        EmergencyNumberEntry("BD", "Bangladesh", "Bangladesh Highway Police Control", "Highway Police Crash & Rescue Dispatch", "+8801320182598", "Police", "Bangladesh Highway Police", "2025-11"),
        EmergencyNumberEntry("BD", "Bangladesh", "Bangladesh Tourist Police", "24/7 Traveler Safety & Rescue", "+8801320158585", "Police", "Tourist Police BD", "2025-11"),
        EmergencyNumberEntry("BD", "Bangladesh", "Bangladesh River Police", "Inland Waterway & Ferry Accident Rescue", "+8801320165555", "Coast Guard", "River Police BD", "2025-11"),
        EmergencyNumberEntry("BD", "Bangladesh", "Flood Forecasting & Warning Centre (FFWC)", "Flood Forecasting, BWDB River Basin & Flood Monitoring", "+8802222230070", "Disaster Service", "BWDB Bangladesh", "2025-11"),
        EmergencyNumberEntry("BD", "Bangladesh", "Cyclone Preparedness Programme (CPP)", "Coastal Cyclone Evacuation & Shelter Coordination", "+880248310675", "Disaster Service", "CPP / MoDMR BD", "2025-11"),
        EmergencyNumberEntry("BD", "Bangladesh", "Bangladesh Red Crescent Society (BDRCS)", "Disaster Relief, Blood Bank & First Aid", "+880248310188", "Disaster Service", "BDRCS", "2025-11"),
        EmergencyNumberEntry("BD", "Bangladesh", "DMP Central Control Room", "Dhaka Metropolitan Police Emergency", "+8802223355500", "Police", "Dhaka Metropolitan Police", "2025-11"),
        EmergencyNumberEntry("BD", "Bangladesh", "RAB Emergency Control Room", "Rapid Action Battalion Emergency Line", "+8801777720099", "Police", "RAB Bangladesh", "2025-11"),
        EmergencyNumberEntry("BD", "Bangladesh", "BSMMU Poison & Toxicology Hotline", "Medical Toxicology & Poisoning Support", "+88029661051", "Poison Control", "BSMMU Dhaka", "2025-11"),
        EmergencyNumberEntry("BD", "Bangladesh", "Chattogram Medical College Hospital", "Regional Trauma, Burn & Coastal Emergency", "+88031619400", "Medical", "CMCH Chattogram", "2025-11"),
        EmergencyNumberEntry("BD", "Bangladesh", "Sylhet MAG Osmani Medical College", "Sylhet Division Trauma & Flood Medical Desk", "+880821713667", "Medical", "SOMCH Sylhet", "2025-11"),
        EmergencyNumberEntry("BD", "Bangladesh", "Rajshahi Medical College Hospital", "Rajshahi Division 24/7 Emergency", "+880721776001", "Medical", "RMCH Rajshahi", "2025-11"),
        EmergencyNumberEntry("BD", "Bangladesh", "Khulna Medical College Hospital", "Khulna Sundarbans Coastal Medical Emergency", "+88041761509", "Medical", "KMCH Khulna", "2025-11"),
        EmergencyNumberEntry("BD", "Bangladesh", "National Cyber Security / Helpline", "Cyber Incident & Digital Fraud Support", "106", "Crisis Helpline", "Bangladesh Gov", "2025-11"),

        // India Expanded
        EmergencyNumberEntry("IN", "India", "NDRF Flood & Collapse Control Room", "National Disaster Response Force 24/7", "+919711077372", "Disaster Service", "NDRF India", "2025-11"),
        EmergencyNumberEntry("IN", "India", "Indian Coast Guard Maritime SAR", "Sea Search & Rescue Toll-Free", "1554", "Coast Guard", "Indian Coast Guard", "2025-11"),
        EmergencyNumberEntry("IN", "India", "LPG Gas Leak Emergency", "Cooking Gas Hazard & Cylinder Leak", "1906", "Utilities", "Ministry of Petroleum IN", "2025-11"),
        EmergencyNumberEntry("IN", "India", "Indian Railways Emergency Helpline", "Rail Accident & Onboard Security", "139", "Transport", "Indian Railways", "2025-11"),
        EmergencyNumberEntry("IN", "India", "Tele-MANAS Mental Health Crisis", "24/7 Mental Health & Crisis Support", "14416", "Crisis Helpline", "MOHFW India", "2025-11"),
        EmergencyNumberEntry("IN", "India", "National Cyber Crime Helpline", "Financial Fraud & Cyber Emergency", "1930", "Crisis Helpline", "I4C / MHA India", "2025-11"),

        // US / Canada Expanded
        EmergencyNumberEntry("US", "United States", "US Coast Guard Maritime SAR", "National Maritime & Flood Boat Rescue", "18003685647", "Coast Guard", "USCG", "2025-11"),
        EmergencyNumberEntry("US", "United States", "American Red Cross Disaster Relief", "Emergency Shelter & Disaster Recovery", "18007332767", "Disaster Service", "American Red Cross", "2025-11"),
        EmergencyNumberEntry("US", "United States", "Call Before You Dig / Utility Line Hazard", "Underground Gas & Electric Hazard", "811", "Utilities", "CGA US", "2025-11"),
        EmergencyNumberEntry("CA", "Canada", "Canadian Coast Guard SAR", "Maritime Search & Rescue", "18002677270", "Coast Guard", "CCG Canada", "2025-11"),
        EmergencyNumberEntry("CA", "Canada", "Canadian Poison Control Centres", "Toll-Free 24/7 Poisons & Antidote Desk", "18447647669", "Poison Control", "Canadian Association of Poison Control", "2025-11"),

        // UK & Europe Expanded
        EmergencyNumberEntry("GB", "United Kingdom", "Anti-Terrorist & Bomb Threat Hotline", "Suspicious Activity & Explosive Threat Tip", "0800789321", "Bomb Squad", "Counter Terrorism Policing UK", "2025-11"),
        EmergencyNumberEntry("GB", "United Kingdom", "Crimestoppers Anonymous UK", "Anonymous Crime & Safety Reporting", "0800555111", "Police", "Crimestoppers UK", "2025-11"),
        EmergencyNumberEntry("DE", "Germany", "Giftnotruf Berlin Poison Control", "24/7 Poisons, Chemical & Bite Advice", "+493019240", "Poison Control", "Charité Berlin", "2025-11"),
        EmergencyNumberEntry("DE", "Germany", "Katastrophenschutz / THW Civil Protection", "Flood & Technical Disaster Rescue", "112", "Disaster Service", "BBK / THW Germany", "2025-11"),
        EmergencyNumberEntry("FR", "France", "Sapeurs-Pompiers Fire & Rescue", "Direct French Fire & Rescue Service", "18", "Fire & Rescue", "Sécurité Civile FR", "2025-11"),
        EmergencyNumberEntry("FR", "France", "Centre Antipoison Paris", "24/7 Poison Control Medical Desk", "+33140054848", "Poison Control", "AP-HP Paris", "2025-11"),
        EmergencyNumberEntry("IT", "Italy", "Vigili del Fuoco Italy", "Fire, Earthquake & Rescue Dispatch", "115", "Fire & Rescue", "Vigili del Fuoco IT", "2025-11"),
        EmergencyNumberEntry("IT", "Italy", "Emergenza Sanitaria 118", "Medical Ambulance Service", "118", "Medical", "Ministero della Salute IT", "2025-11"),
        EmergencyNumberEntry("ES", "Spain", "Guardia Civil / Bomberos", "Civil Guard (062) / Fire Rescue (080)", "062", "Police", "Guardia Civil ES", "2025-11"),

        // Middle East & Asia-Pacific Expanded
        EmergencyNumberEntry("AE", "United Arab Emirates", "UAE Civil Defence Fire & Rescue", "Fire, Hazmat & Building Rescue", "997", "Fire & Rescue", "UAE Civil Defence", "2025-11"),
        EmergencyNumberEntry("SA", "Saudi Arabia", "Saudi Civil Defense", "Fire, Flood & Disaster Rescue", "998", "Fire & Rescue", "Saudi Civil Defense", "2025-11"),
        EmergencyNumberEntry("SA", "Saudi Arabia", "Saudi Ministry of Health Poison & Triage", "937 Medical Consultation & Poison Guidance", "937", "Poison Control", "MOH Saudi Arabia", "2025-11"),
        EmergencyNumberEntry("QA", "Qatar", "Qatar Coast & Border Rescue", "Maritime Distress Operations", "+97444293333", "Coast Guard", "MOI Qatar", "2025-11"),
        EmergencyNumberEntry("SG", "Singapore", "Drug & Poison Information Centre", "24/7 Poisons & Toxic Exposure Support", "+6564239119", "Poison Control", "MOH / SGH Singapore", "2025-11"),
        EmergencyNumberEntry("MY", "Malaysia", "Bomba Fire & Rescue Department", "Direct Fire, Flood & Hazmat Dispatch", "994", "Fire & Rescue", "JBPM Malaysia", "2025-11"),
        EmergencyNumberEntry("TH", "Thailand", "Thailand Tourist Police", "24/7 Multilingual Traveler Rescue", "1155", "Police", "Tourist Police Bureau TH", "2025-11"),
        EmergencyNumberEntry("ID", "Indonesia", "Indonesia Fire Department (Damkar)", "Fire, Animal Rescue & Urban Hazard", "113", "Fire & Rescue", "Kemendagri Indonesia", "2025-11"),
        EmergencyNumberEntry("JP", "Japan", "JNTO 24/7 Disaster & Medical Visitor Hotline", "Multilingual Earthquake, Typhoon & Hospital Help", "05038162787", "Disaster Service", "Japan National Tourism Org", "2025-11"),

        // Oceania, Americas & Africa
        EmergencyNumberEntry("AU", "Australia", "Triple Zero", "Police, Fire & Ambulance", "000", "National Emergency", "Australian Government", "2025-10"),
        EmergencyNumberEntry("AU", "Australia", "State Emergency Service (SES)", "Storm, Cyclone & Flood Assistance", "132500", "Disaster Service", "Australian SES", "2025-10"),
        EmergencyNumberEntry("AU", "Australia", "Poisons Information Centre", "24/7 Poisons & Bites Advice", "131126", "Poison Control", "Australian Health Dept", "2025-10"),
        EmergencyNumberEntry("AU", "Australia", "Healthdirect 24/7 Medical Advice", "Nurse Triage & After-Hours GP", "1800022222", "Medical", "Healthdirect Australia", "2025-11"),
        EmergencyNumberEntry("NZ", "New Zealand", "New Zealand Emergency 111", "Police, Fire & Ambulance", "111", "National Emergency", "NZ Government", "2025-10"),
        EmergencyNumberEntry("NZ", "New Zealand", "NZ National Poisons Centre", "24/7 Poisons Advice", "0800764766", "Poison Control", "Health NZ", "2025-10"),
        EmergencyNumberEntry("BR", "Brazil", "Polícia Militar / SAMU / Defesa Civil", "Civil Defense Disaster (199) / Police (190)", "199", "Disaster Service", "Defesa Civil Brasil", "2025-10"),
        EmergencyNumberEntry("BR", "Brazil", "SAMU 192 Ambulance", "Mobile Emergency Medical Service", "192", "Medical", "Ministério da Saúde BR", "2025-10"),
        EmergencyNumberEntry("BR", "Brazil", "Corpo de Bombeiros", "Fire & Rescue", "193", "Fire & Rescue", "Gov.br", "2025-10"),
        EmergencyNumberEntry("MX", "Mexico", "911 Emergencias México", "Police, Fire & Medical", "911", "National Emergency", "Gobierno de México", "2025-10"),
        EmergencyNumberEntry("MX", "Mexico", "Cruz Roja Mexicana", "Ambulance & Disaster Rescue", "065", "Medical", "Cruz Roja México", "2025-10"),
        EmergencyNumberEntry("EG", "Egypt", "Egypt Emergency Ambulance / Police", "Ambulance (123) / Police (122) / Fire (180)", "123", "Medical", "Ministry of Health Egypt", "2025-10"),
        EmergencyNumberEntry("NG", "Nigeria", "Nigeria National Emergency 112", "Police, Fire, Medical & Rescue", "112", "National Emergency", "NCC Nigeria", "2025-10"),
        EmergencyNumberEntry("ZA", "South Africa", "SAPS Police / Mobile 112", "Police (10111) / Mobile Emergency (112)", "10111", "Police", "SAPS South Africa", "2025-10"),
        EmergencyNumberEntry("ZA", "South Africa", "South Africa Ambulance & Fire", "Medical & Fire Rescue", "10177", "Medical", "South Africa Gov", "2025-10"),
        EmergencyNumberEntry("BT", "Bhutan", "Royal Bhutan Police / Fire / Ambulance", "Police (113) · Fire (110) · Medical EMS (112)", "112", "Medical", "Royal Government of Bhutan", "2025-11"),
        EmergencyNumberEntry("LK", "Sri Lanka", "NBRO Landslide & Flood Hazard Desk", "Landslide Early Warning & Soil Stability", "117", "Disaster Service", "NBRO Sri Lanka", "2025-11"),
        EmergencyNumberEntry("PK", "Pakistan", "Edhi Ambulance & Disaster Relief", "24/7 National Emergency Ambulance", "115", "Medical", "Edhi Foundation Pakistan", "2025-11"),
        EmergencyNumberEntry("PK", "Pakistan", "NDMA Pakistan Disaster Control", "National Flood & Earthquake Helpline", "0519087844", "Disaster Service", "NDMA Pakistan", "2025-11"),
        EmergencyNumberEntry("SE", "Sweden", "SOS Alarm 112 Sweden", "Police, Fire, Ambulance & Sea Rescue", "112", "National Emergency", "SOS Alarm Sweden", "2025-11"),
        EmergencyNumberEntry("NO", "Norway", "Norway Medical / Fire / Police", "Medical (113) · Fire (110) · Police (112)", "113", "Medical", "Helsenorge Norway", "2025-11"),
        EmergencyNumberEntry("IE", "Ireland", "Ireland Emergency 999 / 112", "Garda, Fire, Ambulance & Irish Coast Guard", "999", "National Emergency", "Gov.ie Ireland", "2025-11"),
        EmergencyNumberEntry("BE", "Belgium", "Antigifcentrum / Centre Antipoisons", "24/7 National Poison Control", "070245245", "Poison Control", "Belgian Poison Centre", "2025-11"),
        EmergencyNumberEntry("GR", "Greece", "112 Civil Protection Greece", "Wildfire, Earthquake Evacuation & Emergency", "112", "Disaster Service", "Civil Protection Greece", "2025-11"),
        EmergencyNumberEntry("TR", "Turkey", "National Poison Solidarity Line (UZEM)", "24/7 Poisoning & Chemical Exposure Advice", "114", "Poison Control", "Ministry of Health Turkey", "2025-11"),
        EmergencyNumberEntry("KE", "Kenya", "Kenya National Emergency & Red Cross", "Police/EMS (999) · Kenya Red Cross Disaster (1199)", "1199", "Disaster Service", "Kenya Red Cross", "2025-11"),
        EmergencyNumberEntry("MA", "Morocco", "Protection Civile Morocco", "Fire, Flood & Ambulance Rescue", "15", "Fire & Rescue", "Protection Civile MA", "2025-11"),
        EmergencyNumberEntry("PH", "Philippines", "NDRRMC / PAGASA Weather & Typhoon Desk", "National Disaster Risk Reduction & Flood Monitoring", "0289115061", "Disaster Service", "NDRRMC Philippines", "2025-11"),
        EmergencyNumberEntry("BD", "Bangladesh", "Bangladesh Power Development Board (BPDB)", "Regional Power Line Hazard & Cyclone Grid Fault", "16200", "Utilities", "BPDB Bangladesh", "2025-11")
    )

    val categories: List<String> = listOf(
        "All",
        "Saved",
        "National Emergency",
        "Disaster Service",
        "Weather Service",
        "Medical",
        "Fire & Rescue",
        "Police",
        "Bomb Squad",
        "Poison Control",
        "Coast Guard",
        "Utilities",
        "Transport",
        "Crisis Helpline"
    )

    fun entryKey(entry: EmergencyNumberEntry): String =
        "${entry.countryCode}|${entry.number}|${entry.service}"

    fun findByKey(key: String): EmergencyNumberEntry? =
        allEntries.firstOrNull { entryKey(it) == key }

    fun countries(): List<Pair<String, String>> =
        allEntries.map { it.countryCode to it.countryName }.distinct().sortedBy { it.second }

    fun forCountry(countryCode: String?): List<EmergencyNumberEntry> {
        val code = countryCode?.uppercase()?.takeIf { it.length == 2 } ?: return allEntries.filter { it.countryCode == "BD" }
        val exact = allEntries.filter { it.countryCode == code }
        return if (exact.isNotEmpty()) exact else allEntries.filter { it.countryCode in setOf("BD", "GB", "US") }
    }

    fun search(
        query: String,
        countryCode: String? = null,
        category: String = "All",
        savedKeys: Set<String> = emptySet(),
        preferredCountryCode: String? = null
    ): List<EmergencyNumberEntry> {
        val q = query.trim().lowercase()
        val qDigits = q.filter { it.isDigit() }
        val qDigitsNoZero = qDigits.trimStart('0')
        val isSavedFilter = category.equals("Saved", ignoreCase = true)

        val base = when {
            isSavedFilter && q.isBlank() -> allEntries.filter { entryKey(it) in savedKeys }
            q.isBlank() && countryCode != null -> forCountry(countryCode)
            q.isBlank() -> allEntries
            else -> {
                val pool = if (isSavedFilter) allEntries.filter { entryKey(it) in savedKeys } else allEntries
                pool.filter { e ->
                    val numberDigits = e.number.filter { it.isDigit() }
                    val textMatch = e.countryName.lowercase().contains(q) ||
                        e.countryCode.lowercase() == q ||
                        e.service.lowercase().contains(q) ||
                        e.organization.lowercase().contains(q) ||
                        e.category.lowercase().contains(q) ||
                        e.number.lowercase().contains(q) ||
                        e.source.lowercase().contains(q)
                    val digitMatch = (qDigits.isNotEmpty() && numberDigits.contains(qDigits)) ||
                        (qDigitsNoZero.length >= 4 && numberDigits.contains(qDigitsNoZero))
                    textMatch || digitMatch
                }.sortedWith(
                    compareByDescending<EmergencyNumberEntry> { e ->
                        val numberDigits = e.number.filter { it.isDigit() }
                        when {
                            qDigits.isNotEmpty() && numberDigits == qDigits -> 4
                            qDigitsNoZero.length >= 4 && numberDigits.endsWith(qDigitsNoZero) -> 3
                            qDigits.isNotEmpty() && numberDigits.startsWith(qDigits) -> 3
                            preferredCountryCode != null && e.countryCode.equals(preferredCountryCode, ignoreCase = true) -> 2
                            e.countryCode.lowercase() == q || e.countryName.lowercase().startsWith(q) -> 1
                            else -> 0
                        }
                    }.thenBy { it.countryName }.thenBy { it.service }
                )
            }
        }
        return if (category == "All" || isSavedFilter) base else base.filter { it.category.equals(category, ignoreCase = true) }
    }
}
