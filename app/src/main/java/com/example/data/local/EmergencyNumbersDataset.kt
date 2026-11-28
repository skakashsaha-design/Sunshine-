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

        // India
        EmergencyNumberEntry("IN", "India", "ERSS India", "Single Emergency Number (Police / Fire / Medical)", "112", "National Emergency", "MHA Government of India", "2025-10"),
        EmergencyNumberEntry("IN", "India", "National Disaster Management Authority", "NDMA Disaster Helpline", "1078", "Disaster Service", "NDMA India", "2025-10"),
        EmergencyNumberEntry("IN", "India", "State Disaster Relief Control", "State Disaster Management Helpline", "1070", "Disaster Service", "NDMA / SDMA India", "2025-10"),
        EmergencyNumberEntry("IN", "India", "India Police", "Police Emergency", "100", "Police", "Government of India", "2025-10"),
        EmergencyNumberEntry("IN", "India", "Fire & Rescue India", "Fire Service", "101", "Fire & Rescue", "Government of India", "2025-10"),
        EmergencyNumberEntry("IN", "India", "Ambulance Service (EMRI)", "Medical Emergency Ambulance", "108", "Medical", "NHM India", "2025-10"),
        EmergencyNumberEntry("IN", "India", "Maternal & Patient Ambulance", "Medical Transport Helpline", "102", "Medical", "NHM India", "2025-10"),
        EmergencyNumberEntry("IN", "India", "Highway & Road Accident Helpline", "Road Rescue & Trauma Support", "1073", "Transport", "Ministry of Road Transport", "2025-10"),
        EmergencyNumberEntry("IN", "India", "Childline India", "24/7 Child Emergency Helpline", "1098", "Crisis Helpline", "MWCD India", "2025-10"),
        EmergencyNumberEntry("IN", "India", "Women Helpline", "Emergency Support for Women", "1091", "Crisis Helpline", "Government of India", "2025-10"),

        // United States & Canada
        EmergencyNumberEntry("US", "United States", "US Public Safety Answering Point", "Police, Fire & Ambulance", "911", "National Emergency", "FCC / US Gov", "2025-10"),
        EmergencyNumberEntry("US", "United States", "Poison Control National Center", "24/7 Poison & Chemical Exposure", "18002221222", "Medical", "America's Poison Centers", "2025-10"),
        EmergencyNumberEntry("US", "United States", "FEMA Disaster Assistance", "Federal Disaster Relief & Shelter Info", "18006213362", "Disaster Service", "FEMA US Gov", "2025-10"),
        EmergencyNumberEntry("US", "United States", "988 Lifeline", "Suicide & Crisis Lifeline", "988", "Crisis Helpline", "SAMHSA US Gov", "2025-10"),
        EmergencyNumberEntry("US", "United States", "511 Traffic & Weather Roadline", "Highway & Storm Travel Info", "511", "Transport", "US DOT", "2025-10"),
        EmergencyNumberEntry("CA", "Canada", "Canada 9-1-1", "Police, Fire & Ambulance", "911", "National Emergency", "CRTC Canada", "2025-10"),
        EmergencyNumberEntry("CA", "Canada", "811 HealthLink / Info-Santé", "Non-Emergency Medical Nurse Line", "811", "Medical", "Provincial Health Canada", "2025-10"),
        EmergencyNumberEntry("CA", "Canada", "988 Suicide Crisis Helpline", "24/7 Mental Health Crisis Support", "988", "Crisis Helpline", "Government of Canada", "2025-10"),

        // United Kingdom
        EmergencyNumberEntry("GB", "United Kingdom", "UK Emergency Services", "Police, Fire, Ambulance & Coastguard", "999", "National Emergency", "GOV.UK", "2025-10"),
        EmergencyNumberEntry("GB", "United Kingdom", "EU / Mobile Emergency Line", "Unified UK Emergency Access", "112", "National Emergency", "GOV.UK", "2025-10"),
        EmergencyNumberEntry("GB", "United Kingdom", "NHS 111", "Urgent Medical Advice", "111", "Medical", "NHS UK", "2025-10"),
        EmergencyNumberEntry("GB", "United Kingdom", "UK Power Networks / ENA", "National Power Cut Emergency", "105", "Utilities", "Energy Networks Assoc. UK", "2025-10"),
        EmergencyNumberEntry("GB", "United Kingdom", "National Gas Emergency", "Gas Leak Emergency Helpline", "0800111999", "Utilities", "National Gas UK", "2025-10"),
        EmergencyNumberEntry("GB", "United Kingdom", "Environment Agency Floodline", "Flood Warnings & Advice", "03459881188", "Disaster Service", "GOV.UK Floodline", "2025-10"),

        // Japan & South Korea & China & Taiwan
        EmergencyNumberEntry("JP", "Japan", "National Police Agency", "Police Emergency", "110", "Police", "Government of Japan", "2025-10"),
        EmergencyNumberEntry("JP", "Japan", "Fire & Disaster Management Agency", "Fire, Ambulance & Rescue", "119", "Fire & Rescue", "FDMA Japan", "2025-10"),
        EmergencyNumberEntry("JP", "Japan", "Japan Coast Guard", "Maritime & Coastal Emergency", "118", "Coast Guard", "Japan Coast Guard", "2025-10"),
        EmergencyNumberEntry("JP", "Japan", "NTT Disaster Voice Messaging", "Disaster Emergency Message Dial", "171", "Disaster Service", "NTT / Cabinet Office JP", "2025-10"),
        EmergencyNumberEntry("JP", "Japan", "Emergency Medical Consultation", "Tokyo & Major Prefectures Triage", "#7119", "Medical", "FDMA Japan", "2025-10"),
        EmergencyNumberEntry("KR", "South Korea", "Fire, Rescue & Ambulance", "119 Emergency Dispatch", "119", "Fire & Rescue", "MOIS Korea", "2025-10"),
        EmergencyNumberEntry("KR", "South Korea", "Korea National Police", "Police Emergency", "112", "Police", "KNPA Korea", "2025-10"),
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
        EmergencyNumberEntry("PK", "Pakistan", "NDMA Pakistan Helpline", "National Disaster Helpline", "15", "Police", "Pakistan Police / NDMA", "2025-10"),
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

        // Oceania, Americas & Africa
        EmergencyNumberEntry("AU", "Australia", "Triple Zero", "Police, Fire & Ambulance", "000", "National Emergency", "Australian Government", "2025-10"),
        EmergencyNumberEntry("AU", "Australia", "State Emergency Service (SES)", "Storm, Cyclone & Flood Assistance", "132500", "Disaster Service", "Australian SES", "2025-10"),
        EmergencyNumberEntry("AU", "Australia", "Poisons Information Centre", "24/7 Poisons & Bites Advice", "131126", "Medical", "Australian Health Dept", "2025-10"),
        EmergencyNumberEntry("NZ", "New Zealand", "New Zealand Emergency 111", "Police, Fire & Ambulance", "111", "National Emergency", "NZ Government", "2025-10"),
        EmergencyNumberEntry("NZ", "New Zealand", "NZ National Poisons Centre", "24/7 Poisons Advice", "0800764766", "Medical", "Health NZ", "2025-10"),
        EmergencyNumberEntry("BR", "Brazil", "Polícia Militar / SAMU / Defesa Civil", "Civil Defense Disaster (199) / Police (190)", "199", "Disaster Service", "Defesa Civil Brasil", "2025-10"),
        EmergencyNumberEntry("BR", "Brazil", "SAMU 192 Ambulance", "Mobile Emergency Medical Service", "192", "Medical", "Ministério da Saúde BR", "2025-10"),
        EmergencyNumberEntry("BR", "Brazil", "Corpo de Bombeiros", "Fire & Rescue", "193", "Fire & Rescue", "Gov.br", "2025-10"),
        EmergencyNumberEntry("MX", "Mexico", "911 Emergencias México", "Police, Fire & Medical", "911", "National Emergency", "Gobierno de México", "2025-10"),
        EmergencyNumberEntry("MX", "Mexico", "Cruz Roja Mexicana", "Ambulance & Disaster Rescue", "065", "Medical", "Cruz Roja México", "2025-10"),
        EmergencyNumberEntry("EG", "Egypt", "Egypt Emergency Ambulance / Police", "Ambulance (123) / Police (122) / Fire (180)", "123", "Medical", "Ministry of Health Egypt", "2025-10"),
        EmergencyNumberEntry("NG", "Nigeria", "Nigeria National Emergency 112", "Police, Fire, Medical & Rescue", "112", "National Emergency", "NCC Nigeria", "2025-10"),
        EmergencyNumberEntry("ZA", "South Africa", "SAPS Police / Mobile 112", "Police (10111) / Mobile Emergency (112)", "10111", "Police", "SAPS South Africa", "2025-10"),
        EmergencyNumberEntry("ZA", "South Africa", "South Africa Ambulance & Fire", "Medical & Fire Rescue", "10177", "Medical", "South Africa Gov", "2025-10")
    )

    val categories: List<String> = listOf(
        "All",
        "National Emergency",
        "Disaster Service",
        "Weather Service",
        "Medical",
        "Fire & Rescue",
        "Police",
        "Coast Guard",
        "Utilities",
        "Crisis Helpline"
    )

    fun countries(): List<Pair<String, String>> =
        allEntries.map { it.countryCode to it.countryName }.distinct().sortedBy { it.second }

    fun forCountry(countryCode: String?): List<EmergencyNumberEntry> {
        val code = countryCode?.uppercase()?.takeIf { it.length == 2 } ?: return allEntries.filter { it.countryCode == "BD" }
        val exact = allEntries.filter { it.countryCode == code }
        return if (exact.isNotEmpty()) exact else allEntries.filter { it.countryCode in setOf("BD", "GB", "US") }
    }

    fun search(query: String, countryCode: String? = null, category: String = "All"): List<EmergencyNumberEntry> {
        val q = query.trim().lowercase()
        val base = if (q.isBlank() && countryCode != null) {
            forCountry(countryCode)
        } else if (q.isBlank()) {
            allEntries
        } else {
            allEntries.filter { e ->
                e.countryName.lowercase().contains(q) ||
                    e.countryCode.lowercase() == q ||
                    e.service.lowercase().contains(q) ||
                    e.organization.lowercase().contains(q) ||
                    e.category.lowercase().contains(q) ||
                    e.number.lowercase().contains(q)
            }
        }
        return if (category == "All") base else base.filter { it.category.equals(category, ignoreCase = true) }
    }
}
