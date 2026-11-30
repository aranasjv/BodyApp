package com.improvement.bodyapp

import com.improvement.bodyapp.data.guides.ExerciseGuideCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ExerciseGuideCatalogTest {

    @Test
    fun homeGymStrengthExercises_resolveToVerifiedVideosAndAssets() {
        val homeGymStrength = listOf(
            "Flat Dumbbell Press",
            "Incline Dumbbell Press",
            "Dumbbell Shoulder Press",
            "Dumbbell Lateral Raise",
            "Dumbbell Overhead Triceps Extension",
            "High Lat Pulldown (Wide Grip)",
            "High Lat Pulldown (Close Underhand)",
            "Single-Arm Dumbbell Row",
            "Dumbbell Rear Delt Fly",
            "Dumbbell Hammer Curl",
            "Dumbbell Goblet Squat",
            "Dumbbell Romanian Deadlift",
            "Dumbbell Reverse Lunges",
            "Dumbbell Standing Calf Raise",
            "Dumbbell Arnold Press",
            "Dumbbell Bicep Curl"
        )

        for (name in homeGymStrength) {
            val guide = ExerciseGuideCatalog.findGuide(name)
            assertNotNull("Expected video for $name", guide.video)
            assertTrue("Expected non-blank YouTube ID for $name", guide.video!!.youtubeId.isNotBlank())
            assertNotNull("Expected offline assetFolder for $name", guide.assetFolder)
            assertTrue("Expected setup instructions for $name", guide.setup.isNotBlank())
            assertTrue("Expected form cues for $name", guide.cues.isNotEmpty())
        }
    }

    @Test
    fun treadmillAndCoreExercises_resolveToSpecificCoachingGuides() {
        val inclineTreadmill = ExerciseGuideCatalog.findGuide("Treadmill Brisk Walk (Incline 5%)")
        assertEquals("Treadmill_Incline_Walk", inclineTreadmill.id)
        assertNotNull("Expected video for Treadmill_Incline_Walk", inclineTreadmill.video)
        assertEquals(11, inclineTreadmill.video!!.youtubeId.length)
        assertTrue(inclineTreadmill.cues.isNotEmpty())

        val cardioTreadmill = ExerciseGuideCatalog.findGuide("Treadmill Zone 2 Walk/Jog")
        assertEquals("Treadmill_Cardio", cardioTreadmill.id)
        assertNotNull("Expected video for Treadmill_Cardio", cardioTreadmill.video)
        assertEquals(11, cardioTreadmill.video!!.youtubeId.length)
        assertTrue(cardioTreadmill.cues.isNotEmpty())

        val plank = ExerciseGuideCatalog.findGuide("Forearm Plank")
        assertEquals("Forearm_Plank", plank.id)
        assertNotNull("Expected video for Forearm_Plank", plank.video)
        assertEquals(11, plank.video!!.youtubeId.length)

        val twist = ExerciseGuideCatalog.findGuide("Dumbbell Russian Twist")
        assertEquals("Russian_Twist", twist.id)
        assertNotNull("Expected video for Russian_Twist", twist.video)
        assertEquals(11, twist.video!!.youtubeId.length)
    }

    @Test
    fun womensTreadmillAndYogaMatExercises_resolveToSpecificGuides() {
        val womensPlanExercises = listOf(
            "Treadmill Incline Walk (12-3-30 Style)",
            "Kettlebell Goblet Squat",
            "Kettlebell Glute Bridge",
            "Kettlebell Romanian Deadlift (RDL)",
            "Dead Bug",
            "Kettlebell Floor Press",
            "Kettlebell Bent-Over Row",
            "Kettlebell Overhead Press",
            "Kettlebell Halo",
            "Forearm Plank",
            "Treadmill Walk / Light Jog Intervals",
            "Cat-Cow & Child's Pose Stretch",
            "Hip Flexor & Hamstring Stretch",
            "Kettlebell Sumo Squat",
            "Kettlebell Swing (Two-Hand)",
            "Kettlebell Reverse Lunges",
            "Side-Lying Leg Lifts",
            "Kettlebell Russian Twist",
            "Treadmill Brisk Incline Walk",
            "Kettlebell Deadlift",
            "Donkey Kicks",
            "Modified Side Plank",
            "Mobility & Stretch Flow"
        )

        for (name in womensPlanExercises) {
            val guide = ExerciseGuideCatalog.findGuide(name)
            assertTrue("Expected dedicated guide (not custom fallback) for $name", guide.id != "custom")
            assertNotNull("Expected embedded video for $name", guide.video)
            assertEquals("Expected 11-char YouTube ID for $name", 11, guide.video!!.youtubeId.length)
            assertTrue("Expected setup for $name", guide.setup.isNotBlank())
            assertTrue("Expected cues for $name", guide.cues.isNotEmpty())
            assertTrue("Expected watchOut for $name", guide.watchOut.isNotBlank())
            assertTrue(
                "Expected female photo mode active when preferFemalePhotos=true for $name",
                ExerciseGuideCatalog.shouldUseFemalePhoto(name, preferFemalePhotos = true)
            )
        }
    }

    @Test
    fun femaleAssetsExistOnDisk_andZeroMaleFallbackForWomensExercises() {
        val femaleAssets = ExerciseGuideCatalog.allFemaleAssetPaths()
        assertEquals(11, femaleAssets.size)
        for (relPath in femaleAssets) {
            assertTrue(relPath.startsWith("exercises_female/"))
            val inApp = File("src/main/assets/$relPath")
            val fromRoot = File("app/src/main/assets/$relPath")
            assertTrue(
                "Missing female exercise asset $relPath",
                (inApp.exists() && inApp.length() > 0L) || (fromRoot.exists() && fromRoot.length() > 0L)
            )
        }

        val femalePhotoCovered = listOf(
            "Treadmill Incline Walk (12-3-30 Style)",
            "Kettlebell Goblet Squat",
            "Kettlebell Glute Bridge",
            "Kettlebell Romanian Deadlift (RDL)",
            "Dead Bug",
            "Kettlebell Floor Press",
            "Kettlebell Bent-Over Row",
            "Kettlebell Overhead Press",
            "Kettlebell Halo",
            "Kettlebell Sumo Squat",
            "Kettlebell Russian Twist",
            "Treadmill Brisk Incline Walk",
            "Kettlebell Deadlift",
            "Donkey Kicks"
        )
        for (name in femalePhotoCovered) {
            val guide = ExerciseGuideCatalog.findGuide(name)
            assertNotNull("Expected femaleAssetPath for $name", guide.femaleAssetPath)
            assertTrue(
                "Expected shouldUseFemalePhoto=true even without flag for $name",
                ExerciseGuideCatalog.shouldUseFemalePhoto(name, preferFemalePhotos = false)
            )
        }

        assertFalse(ExerciseGuideCatalog.shouldUseFemalePhoto("Barbell Bench Press", preferFemalePhotos = false))
        assertTrue(ExerciseGuideCatalog.shouldUseFemalePhoto("Barbell Bench Press", preferFemalePhotos = true))
    }

    @Test
    fun customExercise_returnsSafeFallbackWithSearchUrl() {
        val custom = ExerciseGuideCatalog.findGuide("Kettlebell Turkish Get-Up")
        assertEquals("custom", custom.id)
        assertEquals("Kettlebell Turkish Get-Up", custom.title)
        assertNull(custom.video)
        assertNull(custom.assetFolder)
        assertTrue(custom.cues.isNotEmpty())

        val url = ExerciseGuideCatalog.youtubeSearchUrl("Kettlebell Turkish Get-Up")
        assertTrue(url.startsWith("https://www.youtube.com/results?search_query="))
        assertTrue(url.contains("Kettlebell"))
    }

    @Test
    fun youtubeEmbedHtml_setsStrictReferrerAndHttpsEmbed() {
        val html = ExerciseGuideCatalog.youtubeEmbedHtml("aSYap2yhW8s", "Two-Hand Kettlebell Swing")
        assertTrue(html.contains("strict-origin-when-cross-origin"))
        assertTrue(html.contains("https://www.youtube.com/embed/aSYap2yhW8s"))
        assertTrue(html.contains("playsinline=1"))
        assertTrue(ExerciseGuideCatalog.YOUTUBE_EMBED_BASE_URL.startsWith("https://"))
    }
}
