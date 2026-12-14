package com.example.data

import com.example.domain.model.KhoTeam
import com.example.domain.model.PlayerAttributes
import com.example.domain.model.PlayerRole
import com.example.domain.model.TeamPlayer

object TeamCatalog {

    private fun attrs(
        spd: Int, acc: Int, sta: Int, agi: Int, rea: Int,
        dod: Int, cha: Int, def: Int, tur: Int, tea: Int
    ) = PlayerAttributes(spd, acc, sta, agi, rea, dod, cha, def, tur, tea)

    private fun buildRoster(
        prefix: String,
        names: List<Pair<String, Boolean>>
    ): List<TeamPlayer> {
        val skinTones = listOf(0xFFD99B72L, 0xFFC6865CL, 0xFFE5B28AL, 0xFF9F6544L, 0xFFB87B56L)
        val presets = listOf(
            // Balanced 12-player archetypes (max overall ~82, min ~76 so teams stay fair)
            attrs(88, 86, 82, 84, 80, 74, 89, 72, 85, 80), // Pole Specialist Chaser
            attrs(85, 84, 86, 88, 82, 89, 74, 88, 78, 82), // Evasive Defender
            attrs(84, 82, 85, 82, 84, 80, 82, 80, 80, 86), // Captain All-Rounder
            attrs(90, 88, 78, 83, 81, 75, 87, 73, 84, 79), // Speedster Chaser
            attrs(81, 80, 89, 86, 84, 87, 76, 86, 77, 83), // Endurance Defender
            attrs(86, 85, 80, 84, 83, 76, 86, 75, 88, 84), // Quick Kho Relay
            attrs(83, 82, 84, 85, 82, 82, 81, 82, 81, 82), // Balanced All-Rounder
            attrs(87, 86, 81, 82, 79, 73, 88, 74, 86, 81), // Dive Finisher
            attrs(82, 83, 87, 89, 85, 90, 72, 87, 76, 80), // Dodge Specialist
            attrs(80, 79, 84, 81, 80, 79, 80, 80, 79, 82), // Sub 1
            attrs(83, 81, 80, 80, 78, 78, 82, 77, 80, 80), // Sub 2
            attrs(79, 80, 86, 83, 81, 84, 76, 83, 77, 81)  // Sub 3
        )
        val roles = listOf(
            PlayerRole.CHASER, PlayerRole.DEFENDER, PlayerRole.ALL_ROUNDER,
            PlayerRole.CHASER, PlayerRole.DEFENDER, PlayerRole.CHASER,
            PlayerRole.ALL_ROUNDER, PlayerRole.CHASER, PlayerRole.DEFENDER,
            PlayerRole.ALL_ROUNDER, PlayerRole.CHASER, PlayerRole.DEFENDER
        )
        val jerseys = listOf(7, 10, 1, 9, 5, 11, 8, 14, 3, 18, 21, 24)
        return names.mapIndexed { idx, (name, isFemale) ->
            TeamPlayer(
                id = "${prefix}_p$idx",
                name = name,
                jerseyNumber = jerseys[idx],
                role = roles[idx],
                isFemale = isFemale,
                skinToneHex = skinTones[idx % skinTones.size],
                attributes = presets[idx]
            )
        }
    }

    val defaultTeams: List<KhoTeam> by lazy {
        val mumbaiRoster = buildRoster(
            "mum",
            listOf(
                "Aarav Deshmukh" to false, "Sneha Patil" to true, "Rohan Kulkarni" to false,
                "Pratiksha Jadhav" to true, "Vikram Sawant" to false, "Ananya Shinde" to true,
                "Siddharth Joshi" to false, "Komal Pawar" to true, "Omkar More" to false,
                "Nikhil Chavan" to false, "Pooja Salunkhe" to true, "Tejas Bhosale" to false
            )
        )
        val puneRoster = buildRoster(
            "pun",
            listOf(
                "Aditya Gokhale" to false, "Meera Phadke" to true, "Kiran Sathe" to false,
                "Rutuja Kale" to true, "Saurabh Marathe" to false, "Tanvi Patwardhan" to true,
                "Pranav Joshi" to false, "Gauri Chitale" to true, "Yashwant Thorat" to false,
                "Harshal Oak" to false, "Neha Bapat" to true, "Akshay Ranade" to false
            )
        )
        val kolhapurRoster = buildRoster(
            "kol",
            listOf(
                "Sangram Mane" to false, "Aishwarya Desai" to true, "Shivraj Patil" to false,
                "Mayuri Kadam" to true, "Ranjeet Gaikwad" to false, "Vaishnavi Naik" to true,
                "Dhananjay Shinde" to false, "Priya Ghatge" to true, "Suraj Yadav" to false,
                "Vishal Nikam" to false, "Shraddha Pol" to true, "Mahesh Sutar" to false
            )
        )
        val delhiRoster = buildRoster(
            "del",
            listOf(
                "Kabir Verma" to false, "Riya Sharma" to true, "Arjun Malhotra" to false,
                "Kavya Nair" to true, "Devansh Kapoor" to false, "Ishita Khanna" to true,
                "Manav Singh" to false, "Sanya Bhatia" to true, "Vivaan Mehta" to false,
                "Raghav Bansal" to false, "Tanya Sethi" to true, "Kunal Chauhan" to false
            )
        )
        val bengaluruRoster = buildRoster(
            "blr",
            listOf(
                "Karthik Rao" to false, "Divya Hegde" to true, "Nithin Gowda" to false,
                "Anjali Menon" to true, "Suhas Bhat" to false, "Shreya Kamath" to true,
                "Varun Shetty" to false, "Nandini Murthy" to true, "Harish Acharya" to false,
                "Pavan Kulkarni" to false, "Meghana Pai" to true, "Chetan Prasad" to false
            )
        )
        val chennaiRoster = buildRoster(
            "che",
            listOf(
                "Surya Narayanan" to false, "Keerthana Iyer" to true, "Vignesh Balaji" to false,
                "Harini Subramanian" to true, "Praveen Raj" to false, "Lakshmi Krishnan" to true,
                "Aravind Rajan" to false, "Janani Sundar" to true, "Deepak Velan" to false,
                "Bala Murugan" to false, "Swathi Natarajan" to true, "Senthil Kumar" to false
            )
        )

        listOf(
            KhoTeam(
                id = "mumbai_marathas",
                name = "Mumbai Marathas",
                city = "Mumbai",
                shortCode = "MUM",
                primaryColorHex = 0xFFFF8C00L,
                secondaryColorHex = 0xFF1E3A8AL,
                roster = mumbaiRoster,
                startingIds = mumbaiRoster.take(9).map { it.id },
                substituteIds = mumbaiRoster.drop(9).map { it.id },
                captainId = mumbaiRoster[2].id
            ),
            KhoTeam(
                id = "pune_panthers",
                name = "Pune Panthers",
                city = "Pune",
                shortCode = "PUN",
                primaryColorHex = 0xFF06B6D4L,
                secondaryColorHex = 0xFF0F172AL,
                roster = puneRoster,
                startingIds = puneRoster.take(9).map { it.id },
                substituteIds = puneRoster.drop(9).map { it.id },
                captainId = puneRoster[2].id
            ),
            KhoTeam(
                id = "kolhapur_challengers",
                name = "Kolhapur Challengers",
                city = "Kolhapur",
                shortCode = "KOL",
                primaryColorHex = 0xFFDC2626L,
                secondaryColorHex = 0xFFFACC15L,
                roster = kolhapurRoster,
                startingIds = kolhapurRoster.take(9).map { it.id },
                substituteIds = kolhapurRoster.drop(9).map { it.id },
                captainId = kolhapurRoster[2].id
            ),
            KhoTeam(
                id = "delhi_dynamos",
                name = "Delhi Dynamos",
                city = "New Delhi",
                shortCode = "DEL",
                primaryColorHex = 0xFF10B981L,
                secondaryColorHex = 0xFF064E3BL,
                roster = delhiRoster,
                startingIds = delhiRoster.take(9).map { it.id },
                substituteIds = delhiRoster.drop(9).map { it.id },
                captainId = delhiRoster[2].id
            ),
            KhoTeam(
                id = "bengaluru_blitz",
                name = "Bengaluru Blitz",
                city = "Bengaluru",
                shortCode = "BLR",
                primaryColorHex = 0xFFA855F7L,
                secondaryColorHex = 0xFFFEF08AL,
                roster = bengaluruRoster,
                startingIds = bengaluruRoster.take(9).map { it.id },
                substituteIds = bengaluruRoster.drop(9).map { it.id },
                captainId = bengaluruRoster[2].id
            ),
            KhoTeam(
                id = "chennai_cheetahs",
                name = "Chennai Cheetahs",
                city = "Chennai",
                shortCode = "CHE",
                primaryColorHex = 0xFFEAB308L,
                secondaryColorHex = 0xFF7C2D12L,
                roster = chennaiRoster,
                startingIds = chennaiRoster.take(9).map { it.id },
                substituteIds = chennaiRoster.drop(9).map { it.id },
                captainId = chennaiRoster[2].id
            )
        )
    }

    val jerseyPaletteOptions: List<Pair<Long, Long>> = listOf(
        0xFFFF8C00L to 0xFF1E3A8AL, // Saffron & Royal Navy
        0xFF06B6D4L to 0xFF0F172AL, // Electric Cyan & Midnight
        0xFFDC2626L to 0xFFFACC15L, // Crimson & Gold
        0xFF10B981L to 0xFF064E3BL, // Emerald & Forest
        0xFFA855F7L to 0xFFFEF08AL, // Violet & Cream
        0xFFEAB308L to 0xFF7C2D12L  // Amber & Maroon
    )
}
