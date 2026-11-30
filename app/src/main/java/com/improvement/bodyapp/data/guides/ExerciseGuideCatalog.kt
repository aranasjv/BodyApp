package com.improvement.bodyapp.data.guides

import java.net.URLEncoder

data class FormVideo(
    val youtubeId: String,
    val title: String,
    val channel: String
)

data class ExerciseGuide(
    val id: String,
    val title: String,
    val assetFolder: String?,
    val video: FormVideo?,
    val primaryMuscles: List<String>,
    val secondaryMuscles: List<String>,
    val loadNote: String?,
    val setup: String,
    val cues: List<String>,
    val watchOut: String,
    val swap: String,
    val femaleAssetPath: String? = null
)

object ExerciseGuideCatalog {

    private val guides: Map<String, ExerciseGuide> = linkedMapOf(
        "Dumbbell_Bench_Press" to ExerciseGuide(
            id = "Dumbbell_Bench_Press",
            title = "Dumbbell Bench Press",
            assetFolder = "Dumbbell_Bench_Press",
            femaleAssetPath = "exercises_female/female_kb_floor_press.jpg",
            video = FormVideo(
                youtubeId = "pKZMNVbfUzQ",
                title = "Dumbbell Bench Press (proper form and variations)",
                channel = "Zack Henderson"
            ),
            primaryMuscles = listOf("Chest"),
            secondaryMuscles = listOf("Shoulders", "Triceps"),
            loadNote = "One dumbbell in each hand. Enter the weight of a single dumbbell.",
            setup = "Lie flat with a dumbbell resting on each thigh. Kick them up one at a time and finish with the bells beside your chest, elbows at roughly 90°.",
            cues = listOf(
                "Plant your feet, squeeze the glutes and pin the shoulder blades back and down into the bench.",
                "Lower until the upper arms are level with your torso — about 90° at the elbow, no deeper.",
                "Press up and slightly inward, finishing over your sternum rather than your face.",
                "Take 2 seconds to lower and 1 second to press. Do not clang the dumbbells together at the top."
            ),
            watchOut = "Flaring the elbows out to 90° from the body. Tuck them to about 45–60° to keep the shoulder joint happy.",
            swap = "Barbell bench press or push-ups."
        ),
        "Incline_Dumbbell_Press" to ExerciseGuide(
            id = "Incline_Dumbbell_Press",
            title = "Incline Dumbbell Press",
            assetFolder = "Incline_Dumbbell_Press",
            video = FormVideo(
                youtubeId = "SN8iSy0mdFw",
                title = "Incline Dumbbell Press — Proper Form, Setup & Technique",
                channel = "Utsav Kotecha"
            ),
            primaryMuscles = listOf("Upper Chest"),
            secondaryMuscles = listOf("Shoulders", "Triceps"),
            loadNote = "One dumbbell in each hand. Enter the weight of a single dumbbell.",
            setup = "Set the bench to about 30°. Sit back with the bells on your thighs, then kick them up one at a time.",
            cues = listOf(
                "Start with the dumbbells just outside the upper chest and the elbows stacked under the wrists.",
                "Press up and slightly back so the bells finish above your collarbone.",
                "Keep the shoulder blades pinned — do not let the shoulders roll forward at the top.",
                "Control the descent for 2 seconds. Stop when the upper arms reach torso level."
            ),
            watchOut = "Setting the bench too steep. Past 45° the front delts take over and the upper chest barely works.",
            swap = "Low-to-high dumbbell fly or flat dumbbell press."
        ),
        "Seated_Dumbbell_Press" to ExerciseGuide(
            id = "Seated_Dumbbell_Press",
            title = "Dumbbell Shoulder Press",
            assetFolder = "Seated_Dumbbell_Press",
            femaleAssetPath = "exercises_female/female_kb_overhead_press.jpg",
            video = FormVideo(
                youtubeId = "fjQdQNjqS1A",
                title = "Dumbbell Shoulder Press Seated | How To | Proper Form & Technique",
                channel = "FITTR"
            ),
            primaryMuscles = listOf("Shoulders"),
            secondaryMuscles = listOf("Triceps"),
            loadNote = "One dumbbell in each hand. Enter the weight of a single dumbbell.",
            setup = "Set the back pad near vertical (or stand tall with core braced). Hold dumbbells at shoulder height with wrists stacked over elbows.",
            cues = listOf(
                "Brace the core and keep the lower back stable — do not over-arch to press.",
                "Press until the bells are almost touching overhead, stopping just short of a hard lockout.",
                "Lower until the elbows are level with the shoulders. Going deeper adds risk without extra benefit.",
                "Keep the ribs down. If the chest flares up, reduce the weight."
            ),
            watchOut = "Over-arching the lower back to grind out reps — that is your spine bracing, not your delts working.",
            swap = "Arnold press or pike push-ups."
        ),
        "Side_Lateral_Raise" to ExerciseGuide(
            id = "Side_Lateral_Raise",
            title = "Dumbbell Lateral Raise",
            assetFolder = "Side_Lateral_Raise",
            video = FormVideo(
                youtubeId = "6a-sO62TN5E",
                title = "Dumbbell Lateral Raise: Proper Form, Common Mistakes & How to Do It Correctly",
                channel = "Shelley Darlington"
            ),
            primaryMuscles = listOf("Side Delts"),
            secondaryMuscles = emptyList(),
            loadNote = "One dumbbell in each hand. Use light controlled weight.",
            setup = "Stand tall with light dumbbells at your sides and a small bend in the elbows.",
            cues = listOf(
                "Lead with the elbows, not the hands — imagine pouring water out of a jug.",
                "Raise to shoulder height and stop there. Anything higher brings the traps in.",
                "Keep the torso completely still. If you are swinging, the weight is too heavy.",
                "Lower slowly over 2–3 seconds. The negative is where the growth is."
            ),
            watchOut = "Shrugging the traps and swinging the hips to throw the dumbbells up.",
            swap = "Seated lateral raise or single-arm leaning lateral raise."
        ),
        "Overhead_Triceps_Extension" to ExerciseGuide(
            id = "Overhead_Triceps_Extension",
            title = "Overhead Dumbbell Triceps Extension",
            assetFolder = "Standing_Dumbbell_Triceps_Extension",
            video = FormVideo(
                youtubeId = "O7e8j8K3cJo",
                title = "Overhead Dumbbell Tricep Extension | Proper Form & Triceps Exercise Demo",
                channel = "PrazeNation"
            ),
            primaryMuscles = listOf("Triceps"),
            secondaryMuscles = emptyList(),
            loadNote = "One dumbbell held with both hands. Enter its total weight.",
            setup = "Sit or stand tall holding one dumbbell overhead with both hands cupping the top end.",
            cues = listOf(
                "Keep the elbows pointing forward and close to your head.",
                "Lower the bell behind your head until you feel a strong triceps stretch.",
                "Extend back up until the arms are straight, then squeeze.",
                "Keep the ribs down — do not arch the back to lock out."
            ),
            watchOut = "Elbows flaring wide, which turns the movement into a shoulder press.",
            swap = "High-pulley triceps pushdown or dumbbell kickback."
        ),
        "Triceps_Pushdown" to ExerciseGuide(
            id = "Triceps_Pushdown",
            title = "High-Pulley Triceps Pushdown",
            assetFolder = "Triceps_Pushdown",
            video = FormVideo(
                youtubeId = "lS6ujK9IIHI",
                title = "Fix Your Triceps Pushdown Technique",
                channel = "Healthhackers"
            ),
            primaryMuscles = listOf("Triceps"),
            secondaryMuscles = emptyList(),
            loadNote = "Cable/pulldown stack. Enter the stack weight.",
            setup = "Set the pulley high and grab a rope or straight bar. Pin the elbows to your ribs.",
            cues = listOf(
                "Keep the elbows tucked at your sides and stop them drifting forward or back.",
                "Push down until the arms are straight, then squeeze the triceps for a beat.",
                "Only the forearms travel — the upper arms stay locked in place.",
                "Let the handle rise until the forearms are just above parallel to keep tension on."
            ),
            watchOut = "Leaning over the cable and turning it into a chest press so you can move more weight.",
            swap = "Overhead dumbbell triceps extension."
        ),
        "Wide_Grip_Lat_Pulldown" to ExerciseGuide(
            id = "Wide_Grip_Lat_Pulldown",
            title = "High Lat Pulldown (Wide Grip)",
            assetFolder = "Wide-Grip_Lat_Pulldown",
            video = FormVideo(
                youtubeId = "fEKlHWZbvSI",
                title = "Lat Pull Down Wide Grip - Proper Form & Technique [4K]",
                channel = "Steev"
            ),
            primaryMuscles = listOf("Lats"),
            secondaryMuscles = listOf("Middle Back", "Biceps", "Shoulders"),
            loadNote = "High pulldown stack. Enter the weight shown on the stack.",
            setup = "Take a wide overhand grip and lock the thighs under the pads. Lean back very slightly and hold that angle.",
            cues = listOf(
                "Start by pulling the shoulder blades down — depress before the elbows bend.",
                "Drive the elbows down toward your back pockets and bring the bar to your upper chest.",
                "Hold a small backward lean through the set. Do not rock your torso for momentum.",
                "Return slowly and let the lats stretch fully at the top of every rep."
            ),
            watchOut = "Pulling the bar behind your neck. It strains the shoulder and builds nothing extra.",
            swap = "Close underhand lat pulldown or assisted pull-up."
        ),
        "Neutral_Grip_Lat_Pulldown" to ExerciseGuide(
            id = "Neutral_Grip_Lat_Pulldown",
            title = "High Lat Pulldown (Close / Underhand Grip)",
            assetFolder = "Close-Grip_Front_Lat_Pulldown",
            video = FormVideo(
                youtubeId = "KgZqDuNx7rI",
                title = "The BEST way to Perform the Neutral Grip Lat Pulldown | Form Tutorial",
                channel = "Physique Development"
            ),
            primaryMuscles = listOf("Lats"),
            secondaryMuscles = listOf("Middle Back", "Biceps", "Shoulders"),
            loadNote = "High pulldown stack. Enter the weight shown on the stack.",
            setup = "Take a shoulder-width underhand or neutral grip and sit with the chest tall.",
            cues = listOf(
                "Let the lats stretch at the top, then pull the handle to your upper chest.",
                "Think about driving the elbows straight down toward the floor.",
                "Keep the torso more upright than a wide-grip pulldown — the close grip needs less lean.",
                "Pull the shoulder blades down and back, then squeeze at the bottom."
            ),
            watchOut = "Bending the wrists and pulling with the arms first instead of the lats.",
            swap = "Wide-grip high lat pulldown or single-arm dumbbell row."
        ),
        "One_Arm_Dumbbell_Row" to ExerciseGuide(
            id = "One_Arm_Dumbbell_Row",
            title = "Single-Arm Dumbbell Row",
            assetFolder = "One-Arm_Dumbbell_Row",
            femaleAssetPath = "exercises_female/female_kb_row.jpg",
            video = FormVideo(
                youtubeId = "i683AcFpOzw",
                title = "Single Arm Dumbbell Row Tutorial | Proper Form & Common Mistakes",
                channel = "Emily Matt"
            ),
            primaryMuscles = listOf("Middle Back"),
            secondaryMuscles = listOf("Lats", "Biceps", "Shoulders"),
            loadNote = "One dumbbell held in the working hand.",
            setup = "One hand and knee on a bench (or sturdy support), other foot flat on the floor. Back flat and roughly parallel to the ground.",
            cues = listOf(
                "Let the dumbbell hang, then row it to your hip with the elbow tight to the body.",
                "Keep the shoulders square — do not rotate the torso open to lift the weight.",
                "Pause at the top for a beat, then lower until the arm is fully extended.",
                "Finish all reps on one side, then match them exactly on the other."
            ),
            watchOut = "Twisting the torso to help the weight up. That is momentum, not lat work.",
            swap = "Chest-supported two-dumbbell row or high lat pulldown."
        ),
        "Bent_Over_Two_Dumbbell_Row" to ExerciseGuide(
            id = "Bent_Over_Two_Dumbbell_Row",
            title = "Bent-Over / Chest-Supported Row",
            assetFolder = "Bent_Over_Two-Dumbbell_Row",
            femaleAssetPath = "exercises_female/female_kb_row.jpg",
            video = FormVideo(
                youtubeId = "_b6ch2nIchk",
                title = "How To Do The Chest Supported Dumbbell Row Correctly - Proper Form, Sets & Reps Tutorial",
                channel = "Fit Father Project"
            ),
            primaryMuscles = listOf("Middle Back"),
            secondaryMuscles = listOf("Lats", "Biceps", "Shoulders"),
            loadNote = "One dumbbell in each hand. Enter the weight of one dumbbell.",
            setup = "Hinge at the hips with a flat back (or lie chest-down on a 30–45° incline bench) with dumbbells hanging straight down.",
            cues = listOf(
                "Let the arms hang long, then row the bells toward your hips rather than your shoulders.",
                "Squeeze the shoulder blades together at the top and pause for a beat.",
                "Keep your torso angle steady — do not heave upright to finish reps.",
                "Lower under control until the lats are fully stretched before the next rep."
            ),
            watchOut = "Yanking with the biceps and cutting the range of motion short.",
            swap = "Single-arm dumbbell row or high lat pulldown."
        ),
        "Dumbbell_Rear_Delt_Fly" to ExerciseGuide(
            id = "Dumbbell_Rear_Delt_Fly",
            title = "Dumbbell Rear Delt Fly",
            assetFolder = "Bent_Over_Dumbbell_Rear_Delt_Raise_With_Head_On_Bench",
            video = FormVideo(
                youtubeId = "d1QEddtoOq0",
                title = "How To Dumbbell Reverse Fly PROPERLY | MAXIMIZE REAR DELTS",
                channel = "Colossus Fitness"
            ),
            primaryMuscles = listOf("Rear Delts"),
            secondaryMuscles = listOf("Upper Back"),
            loadNote = "Light dumbbells in each hand. Prioritize control over weight.",
            setup = "Hinge forward with a flat back or rest your chest on an incline bench and let light dumbbells hang down.",
            cues = listOf(
                "With a slight elbow bend, sweep the bells out and back in a wide arc.",
                "Lead with the pinky side of the hand and stop at shoulder height.",
                "Keep the neck relaxed and avoid shrugging toward your ears.",
                "Use light weight — rear delts respond to control, not load."
            ),
            watchOut = "Bending the elbows and rowing the weight instead of flying it.",
            swap = "Band pull-aparts or face pulls on a high pulley."
        ),
        "Hammer_Curls" to ExerciseGuide(
            id = "Hammer_Curls",
            title = "Dumbbell Hammer Curl",
            assetFolder = "Hammer_Curls",
            video = FormVideo(
                youtubeId = "3nqezx8BEv0",
                title = "Dumbbell Hammer Curl - Proper Form & Technique [4K]",
                channel = "Steev"
            ),
            primaryMuscles = listOf("Biceps", "Brachialis"),
            secondaryMuscles = listOf("Forearms"),
            loadNote = "One dumbbell in each hand. Enter the weight of a single dumbbell.",
            setup = "Stand tall with the dumbbells at your sides and the palms facing each other.",
            cues = listOf(
                "Curl with the palms facing in the whole way — neutral wrists, like holding hammers.",
                "Keep the elbows pinned to your sides; only the forearms travel.",
                "Squeeze at the top, then lower for a slow 2–3 count.",
                "No swinging. If your body moves, the weight is too heavy."
            ),
            watchOut = "Letting the elbows drift forward so the front delts take over the curl.",
            swap = "Standard dumbbell curl."
        ),
        "Dumbbell_Bicep_Curl" to ExerciseGuide(
            id = "Dumbbell_Bicep_Curl",
            title = "Dumbbell Bicep Curl",
            assetFolder = "Dumbbell_Bicep_Curl",
            video = FormVideo(
                youtubeId = "mP3zvWmXWNI",
                title = "Dumbbell Biceps Curl - Proper Form & Technique [4K]",
                channel = "Steev"
            ),
            primaryMuscles = listOf("Biceps"),
            secondaryMuscles = listOf("Forearms"),
            loadNote = "One dumbbell in each hand. Enter the weight of a single dumbbell.",
            setup = "Stand with the palms facing forward and the arms hanging at your sides.",
            cues = listOf(
                "Curl up and supinate — turn the pinky slightly upward at the top.",
                "Keep the upper arms still and pressed against your torso.",
                "Lower all the way to a full stretch before starting the next rep.",
                "Alternate arms if that helps you stay strict."
            ),
            watchOut = "Rocking the torso backward to launch the weight up.",
            swap = "Dumbbell hammer curl."
        ),
        "Goblet_Squat" to ExerciseGuide(
            id = "Goblet_Squat",
            title = "Dumbbell Goblet Squat",
            assetFolder = "Goblet_Squat",
            femaleAssetPath = "exercises_female/female_kb_goblet_squat.jpg",
            video = FormVideo(
                youtubeId = "BR4tlEE_A98",
                title = "Goblet Squat | Proper Form Tutorial for Squat Technique",
                channel = "FIT.nl"
            ),
            primaryMuscles = listOf("Quads"),
            secondaryMuscles = listOf("Glutes", "Hamstrings", "Core"),
            loadNote = "One dumbbell held vertically at chest height.",
            setup = "Hold one dumbbell vertically against your chest with the elbows tucked underneath it.",
            cues = listOf(
                "Set the feet just outside shoulder width with the toes turned out slightly.",
                "Sit straight down between your hips and keep the chest tall.",
                "Go as deep as you can without the lower back rounding.",
                "Drive the floor away and squeeze the glutes at the top."
            ),
            watchOut = "Letting the chest collapse forward and the heels lift off the floor.",
            swap = "Dumbbell reverse lunges or Bulgarian split squat."
        ),
        "Romanian_Deadlift" to ExerciseGuide(
            id = "Romanian_Deadlift",
            title = "Dumbbell Romanian Deadlift",
            assetFolder = "Romanian_Deadlift",
            femaleAssetPath = "exercises_female/female_kb_rdl.jpg",
            video = FormVideo(
                youtubeId = "68DCrZYEtus",
                title = "Dumbbell Romanian Deadlift: Most People Do This Wrong",
                channel = "Shelley Darlington"
            ),
            primaryMuscles = listOf("Hamstrings"),
            secondaryMuscles = listOf("Glutes", "Lower Back"),
            loadNote = "One dumbbell in each hand. Enter the weight of one dumbbell.",
            setup = "Feet hip-width apart, dumbbells in front of your thighs, knees softly bent and unlocked.",
            cues = listOf(
                "Push the hips straight back and let the dumbbells slide down your legs — keep them close.",
                "Hold a flat back and stop when you feel a strong hamstring stretch, usually around mid-shin.",
                "Drive the hips forward to stand and squeeze the glutes at the top.",
                "Never round the lower back just to get deeper."
            ),
            watchOut = "Squatting the weight down by bending the knees instead of hinging at the hips.",
            swap = "Dumbbell glute bridge."
        ),
        "Dumbbell_Reverse_Lunge" to ExerciseGuide(
            id = "Dumbbell_Reverse_Lunge",
            title = "Dumbbell Reverse Lunge",
            assetFolder = "Dumbbell_Rear_Lunge",
            video = FormVideo(
                youtubeId = "GcYirgCLhnI",
                title = "The Only Reverse Lunge Tutorial You’ll Ever Need (Perfect Form!)",
                channel = "Idris"
            ),
            primaryMuscles = listOf("Quads", "Glutes"),
            secondaryMuscles = listOf("Hamstrings", "Calves"),
            loadNote = "One dumbbell in each hand. Enter the weight of one dumbbell.",
            setup = "Stand tall with dumbbells at your sides and the feet hip-width apart.",
            cues = listOf(
                "Step back and drop the back knee toward the floor.",
                "Keep the front shin roughly vertical and the weight in the front heel.",
                "Push through the front foot to stand — do not push off the back toe.",
                "Alternate legs each rep, or finish all reps on one side first."
            ),
            watchOut = "Taking too short a step back so the front knee shoots forward.",
            swap = "Goblet squat or Bulgarian split squat."
        ),
        "Bulgarian_Split_Squat" to ExerciseGuide(
            id = "Bulgarian_Split_Squat",
            title = "Bulgarian Split Squat",
            assetFolder = "Elevated_Back_Lunge",
            video = FormVideo(
                youtubeId = "hbw7hdyOpq0",
                title = "How to do a Bulgarian Split Squat | Proper Form & Technique | NASM",
                channel = "National Academy of Sports Medicine (NASM)"
            ),
            primaryMuscles = listOf("Quads", "Glutes"),
            secondaryMuscles = listOf("Hamstrings"),
            loadNote = "One dumbbell in each hand (or bodyweight to learn).",
            setup = "Rest the top of your rear foot on a bench. Place the front foot far enough forward that the knee tracks over mid-foot.",
            cues = listOf(
                "Drop straight down and let the back knee travel toward the floor.",
                "Keep about 80% of your weight on the front leg — the back leg is only a kickstand.",
                "Stay tall through the torso. A slight forward lean shifts more work to the glute.",
                "Lower over 2–3 seconds, then drive up through the whole front foot."
            ),
            watchOut = "Front foot placed too close to the bench, which jams the knee way past the toes.",
            swap = "Dumbbell reverse lunges."
        ),
        "Dumbbell_Calf_Raise" to ExerciseGuide(
            id = "Dumbbell_Calf_Raise",
            title = "Dumbbell Standing Calf Raise",
            assetFolder = "Standing_Dumbbell_Calf_Raise",
            video = FormVideo(
                youtubeId = "_JaurY7AAAw",
                title = "Dumbbell Standing Calf Raise - Proper Form & Technique [4K]",
                channel = "Steev"
            ),
            primaryMuscles = listOf("Calves"),
            secondaryMuscles = emptyList(),
            loadNote = "One or two dumbbells. Use a step or thick book for full stretch.",
            setup = "Stand with the balls of your feet on a step or plate, holding dumbbells, heels hanging off the edge.",
            cues = listOf(
                "Drop the heels for a deep stretch and hold it for 2 seconds.",
                "Rise as high as you can onto your toes and pause at the top.",
                "Keep the knees straight but not locked hard.",
                "Move slowly — calves reward a long range of motion, not fast reps."
            ),
            watchOut = "Bouncing quickly through a tiny range and counting it as a set.",
            swap = "Single-leg bodyweight calf raise on a stair."
        ),
        "Standing_Calf_Raise" to ExerciseGuide(
            id = "Standing_Calf_Raise",
            title = "Standing Calf Raise",
            assetFolder = "Standing_Calf_Raises",
            video = FormVideo(
                youtubeId = "ndQc4mz4mBU",
                title = "Standing Calf Raise - Proper Form & Technique [4K]",
                channel = "Steev"
            ),
            primaryMuscles = listOf("Calves"),
            secondaryMuscles = emptyList(),
            loadNote = "Use slow 2-second pauses at the bottom and top.",
            setup = "Balls of the feet on a platform with the heels hanging off the edge.",
            cues = listOf(
                "Let the heels sink for a full stretch before every single rep.",
                "Rise all the way onto your toes and pause at the top.",
                "Keep the knees soft and the core braced.",
                "Aim for a smooth 2 seconds up and 2 seconds down."
            ),
            watchOut = "Cutting the bottom stretch short — that is exactly where calves grow.",
            swap = "Dumbbell standing calf raise."
        ),
        "Bench_Leg_Curl" to ExerciseGuide(
            id = "Bench_Leg_Curl",
            title = "Lying Leg Curl",
            assetFolder = "Lying_Leg_Curls",
            video = FormVideo(
                youtubeId = "lUH80pneL5w",
                title = "How to do a Lying Leg Curl | Proper Form & Technique | NASM",
                channel = "National Academy of Sports Medicine (NASM)"
            ),
            primaryMuscles = listOf("Hamstrings"),
            secondaryMuscles = emptyList(),
            loadNote = "Machine stack weight.",
            setup = "Lie face down on the leg curl bench with the pad sitting just above the heels.",
            cues = listOf(
                "Keep the hips pressed into the bench — do not let them lift to help the curl.",
                "Curl the heels toward your glutes as far as the machine allows.",
                "Squeeze the hamstrings hard at the top of the movement.",
                "Lower slowly and do not let the weight stack slam down."
            ),
            watchOut = "Hips popping up off the pad to cheat extra range.",
            swap = "Dumbbell Romanian deadlift."
        ),
        "Dumbbell_Flyes" to ExerciseGuide(
            id = "Dumbbell_Flyes",
            title = "Dumbbell Fly",
            assetFolder = "Dumbbell_Flyes",
            video = FormVideo(
                youtubeId = "ZhazpklaBCE",
                title = "Dumbbell Fly (Flat Bench) - Proper Form & Technique [4K]",
                channel = "Steev"
            ),
            primaryMuscles = listOf("Chest"),
            secondaryMuscles = listOf("Shoulders"),
            loadNote = "One dumbbell in each hand. Keep elbow bend fixed.",
            setup = "Lie flat with a dumbbell over your chest in each hand, palms facing each other and a slight, fixed bend in the elbows.",
            cues = listOf(
                "Lock the elbow bend in place — the arms keep that shape for the whole set.",
                "Open the arms in a wide arc until you feel a stretch across the chest.",
                "Think about hugging a barrel. The movement happens at the shoulder, not the elbow.",
                "Squeeze the chest to bring the bells back together and stop just short of touching."
            ),
            watchOut = "Turning it into a press by bending the elbows further and pushing.",
            swap = "Flat or incline dumbbell press."
        ),
        "Dumbbell_Glute_Bridge" to ExerciseGuide(
            id = "Dumbbell_Glute_Bridge",
            title = "Dumbbell Glute Bridge",
            assetFolder = "Barbell_Glute_Bridge",
            femaleAssetPath = "exercises_female/female_kb_glute_bridge.jpg",
            video = FormVideo(
                youtubeId = "7q1wYWSYU_g",
                title = "Dumbbell Glute Bridge - Proper Form & Technique [4K]",
                channel = "Steev"
            ),
            primaryMuscles = listOf("Glutes"),
            secondaryMuscles = listOf("Hamstrings", "Calves"),
            loadNote = "One dumbbell resting across your hips.",
            setup = "Lie on your back with knees bent and feet flat, hip-width apart. Rest a dumbbell across your hips.",
            cues = listOf(
                "Tuck the ribs down and flatten the lower back before you lift.",
                "Drive through the heels and lift the hips until the body forms one straight line.",
                "Squeeze the glutes hard at the top and hold for 2 seconds.",
                "Lower until the hips hover just off the floor, then go again."
            ),
            watchOut = "Arching the lower back to get higher instead of finishing with the glutes.",
            swap = "Dumbbell Romanian deadlift."
        ),
        "Standing_Rope_Crunch" to ExerciseGuide(
            id = "Standing_Rope_Crunch",
            title = "High-Pulley / Cable Crunch",
            assetFolder = "Standing_Rope_Crunch",
            video = FormVideo(
                youtubeId = "wBzU6_YJPEU",
                title = "Standing Cable Crunch",
                channel = "Testosterone Nation"
            ),
            primaryMuscles = listOf("Abs"),
            secondaryMuscles = emptyList(),
            loadNote = "High pulley stack weight.",
            setup = "Rope on a high pulley. Stand or kneel facing away/toward the pulley holding the rope beside your head.",
            cues = listOf(
                "Shorten the gap between your pelvis and your sternum — flex the spine.",
                "Crunch the ribs down toward your hips and drive elbows toward thighs.",
                "Return under control and keep tension at the top.",
                "Move through your abs rather than just hinging at the hips."
            ),
            watchOut = "Hinging at the hips with a stiff back so it turns into a hip bow.",
            swap = "Forearm plank or dumbbell Russian twist."
        ),
        "Treadmill_Cardio" to ExerciseGuide(
            id = "Treadmill_Cardio",
            title = "Treadmill Walk / Jog / Intervals",
            assetFolder = null,
            video = FormVideo(
                youtubeId = "7HkQrFoufhc",
                title = "Treadmill: 99% of People Run WRONG!",
                channel = "Training Tall"
            ),
            femaleAssetPath = "exercises_female/female_treadmill_incline.jpg",
            primaryMuscles = listOf("Cardio", "Heart Health"),
            secondaryMuscles = listOf("Calves", "Glutes", "Quads"),
            loadNote = "Use incline (3–8%) to raise heart rate without joint impact.",
            setup = "Step onto the side rails first, clip the safety key, start at a slow pace (3–4 km/h), then build to your target speed and incline.",
            cues = listOf(
                "Stand tall with shoulders relaxed and eyes forward — avoid holding the handrails.",
                "Keep a conversational Zone 2 pace for steady sessions (nose-breathing / short sentences).",
                "For intervals, alternate 1 minute brisk jog with 2 minutes steady recovery walk.",
                "Always include a 3–5 minute cool-down walk at 0–1% incline before stopping."
            ),
            watchOut = "Hanging onto the front console while walking on steep incline — it cuts calorie burn and strains your posture.",
            swap = "Brisk outdoor walk or shadowboxing."
        ),
        "Forearm_Plank" to ExerciseGuide(
            id = "Forearm_Plank",
            title = "Forearm Plank",
            assetFolder = null,
            video = FormVideo(
                youtubeId = "UQ78pw0WNZI",
                title = "How to do a Forearm Plank (Proper Form)",
                channel = "Active Annie"
            ),
            primaryMuscles = listOf("Core"),
            secondaryMuscles = listOf("Shoulders", "Glutes"),
            loadNote = "Bodyweight isometric hold.",
            setup = "Place forearms on the floor with elbows directly under shoulders and feet hip-width apart.",
            cues = listOf(
                "Squeeze your glutes and brace your abs like you are about to take a light punch.",
                "Keep a straight line from ears through shoulders, hips, and ankles.",
                "Breathe steadily — do not hold your breath.",
                "Stop the set as soon as your lower back begins to sag."
            ),
            watchOut = "Letting the hips drop or hiking them high into a pike.",
            swap = "High-pulley crunch or dead bug."
        ),
        "Russian_Twist" to ExerciseGuide(
            id = "Russian_Twist",
            title = "Dumbbell Russian Twist",
            assetFolder = null,
            video = FormVideo(
                youtubeId = "iFQV6q4xRXM",
                title = "How to Train the Obliques on Russian Twists",
                channel = "TylerPath"
            ),
            femaleAssetPath = "exercises_female/female_kb_russian_twist.jpg",
            primaryMuscles = listOf("Obliques", "Core"),
            secondaryMuscles = emptyList(),
            loadNote = "Hold one light dumbbell (or bodyweight) with both hands.",
            setup = "Sit tall with knees bent and heels on the floor (or slightly lifted), leaning back ~30–40° with a flat spine.",
            cues = listOf(
                "Rotate your entire ribcage side to side — do not just swing your arms.",
                "Keep your chest proud so your lower back stays neutral.",
                "Pause briefly on each side for control.",
                "Exhale lightly with every twist."
            ),
            watchOut = "Rounding the upper back and rapidly flinging the dumbbell with your hands.",
            swap = "Forearm plank or standing cable crunch."
        ),
        "Mobility_Flow" to ExerciseGuide(
            id = "Mobility_Flow",
            title = "Mobility & Stretch Flow",
            assetFolder = null,
            video = FormVideo(
                youtubeId = "Bpsoqk8v_bE",
                title = "5 Minute Daily Mobility Workout - Full Body",
                channel = "Lucy Wyndham-Read"
            ),
            primaryMuscles = listOf("Recovery", "Joint Mobility"),
            secondaryMuscles = emptyList(),
            loadNote = "No weight needed. Move slowly through comfortable end ranges.",
            setup = "Clear space on a mat after your treadmill session while your muscles are warm.",
            cues = listOf(
                "Spend 30–60s each on doorway chest stretch, child's pose lat stretch, and hip flexor lunge stretch.",
                "Add slow thoracic rotations and cat-cow spinal waves.",
                "Take slow nasal breaths (4s in, 6s out) to down-regulate after training."
            ),
            watchOut = "Forcing painful stretches or bouncing into tight joints.",
            swap = "10-minute gentle walk."
        ),
        "Treadmill_Incline_Walk" to ExerciseGuide(
            id = "Treadmill_Incline_Walk",
            title = "Treadmill Incline Walk (12-3-30 Style)",
            assetFolder = null,
            video = FormVideo(
                youtubeId = "JxcasAgwv50",
                title = "12-3-30 Treadmill Incline Walk Guide",
                channel = "A Healthier Michigan"
            ),
            femaleAssetPath = "exercises_female/female_treadmill_incline.jpg",
            primaryMuscles = listOf("Glutes", "Hamstrings", "Cardio"),
            secondaryMuscles = listOf("Calves", "Core"),
            loadNote = "No equipment besides treadmill. Beginners: start at 6–8% incline, 4.2–4.8 km/h (2.5–3.0 mph), and build up gradually.",
            setup = "Clip the safety key, start on a flat belt for a 3-minute warm-up walk, then raise incline to 6–12% at a brisk, sustainable pace.",
            cues = listOf(
                "Keep your posture tall with a gentle natural arm swing — avoid holding the side or front rails.",
                "Push through your full foot and feel your glutes and hamstrings drive each step uphill.",
                "Breathe steadily; lower incline slightly if your lower back tightens up.",
                "Finish with 3 minutes at 0–1% incline to cool down smoothly."
            ),
            watchOut = "Leaning forward and gripping the handrails — it takes the work off your glutes and strains your wrists.",
            swap = "Flat brisk treadmill walk or alternating walk/jog intervals."
        ),
        "Donkey_Kicks" to ExerciseGuide(
            id = "Donkey_Kicks",
            title = "Donkey Kicks (Yoga Mat)",
            assetFolder = null,
            video = FormVideo(
                youtubeId = "YoOlLusFMYU",
                title = "How To Do Donkey Kicks",
                channel = "Hinge Health"
            ),
            femaleAssetPath = "exercises_female/female_donkey_kicks.jpg",
            primaryMuscles = listOf("Glutes"),
            secondaryMuscles = listOf("Core", "Hamstrings"),
            loadNote = "Bodyweight on yoga mat (no kettlebell or barbell needed).",
            setup = "Start on all fours on your yoga mat: wrists directly under shoulders, knees under hips, spine neutral.",
            cues = listOf(
                "Brace your abs so your lower back stays completely flat.",
                "Keep your knee bent at 90° and press the sole of your foot straight up toward the ceiling.",
                "Squeeze the glute hard at the top for 1 full second without flaring your ribs.",
                "Lower with control and finish all reps on one leg before switching."
            ),
            watchOut = "Arching your lower back to kick higher — stop as soon as your hip reaches full extension.",
            swap = "Bodyweight glute bridge."
        ),
        "Fire_Hydrants" to ExerciseGuide(
            id = "Fire_Hydrants",
            title = "Fire Hydrants (Yoga Mat)",
            assetFolder = null,
            video = FormVideo(
                youtubeId = "KOMtxRvGACA",
                title = "Master the Fire Hydrant Exercise: Proper Technique",
                channel = "Mobility Doc"
            ),
            femaleAssetPath = "exercises_female/female_donkey_kicks.jpg",
            primaryMuscles = listOf("Glute Medius", "Outer Hips"),
            secondaryMuscles = listOf("Core"),
            loadNote = "Bodyweight on yoga mat.",
            setup = "Start in a tabletop position on your yoga mat with knees hip-width apart and hands stacked under shoulders.",
            cues = listOf(
                "Keep your knee bent at 90° and lift your leg out to the side until the thigh is near parallel to the mat.",
                "Keep your torso square to the floor — press evenly through both hands.",
                "Pause for 1 second at the top, feeling the side of your glute engage.",
                "Lower slowly without touching the knee all the way down until the set ends."
            ),
            watchOut = "Leaning sharply onto the opposite hip to swing the leg higher.",
            swap = "Side-lying leg lifts."
        ),
        "Dead_Bug" to ExerciseGuide(
            id = "Dead_Bug",
            title = "Dead Bug (Yoga Mat)",
            assetFolder = null,
            video = FormVideo(
                youtubeId = "GbSC02oU3To",
                title = "How to Do a Dead Bug: Physical Therapist Guide",
                channel = "Hinge Health"
            ),
            femaleAssetPath = "exercises_female/female_dead_bug.jpg",
            primaryMuscles = listOf("Deep Core", "Abs"),
            secondaryMuscles = listOf("Hip Flexors"),
            loadNote = "Bodyweight on yoga mat — low-back friendly core staple.",
            setup = "Lie face up on your yoga mat with arms pointing straight to the ceiling and knees bent 90° over your hips.",
            cues = listOf(
                "Gently press your lower back flat into the yoga mat before moving.",
                "Slowly extend your right arm overhead and left leg toward the floor without touching down.",
                "Exhale as you bring them back to center, keeping your lower back glued to the mat.",
                "Alternate sides smoothly for controlled reps."
            ),
            watchOut = "Letting your lower back arch off the mat as the leg lowers — bend the knee slightly if needed.",
            swap = "Forearm plank or glute bridge march."
        ),
        "Bird_Dog" to ExerciseGuide(
            id = "Bird_Dog",
            title = "Bird-Dog (Yoga Mat)",
            assetFolder = null,
            video = FormVideo(
                youtubeId = "QABW99qPiNM",
                title = "Bird Dog Exercise | Improve Your Core and Balance",
                channel = "Muscle & Motion"
            ),
            primaryMuscles = listOf("Core", "Lower Back"),
            secondaryMuscles = listOf("Glutes", "Shoulders"),
            loadNote = "Bodyweight on yoga mat.",
            setup = "Start on all fours on your yoga mat with hands under shoulders, knees under hips, and neck neutral.",
            cues = listOf(
                "Reach your right arm straight forward and extend your left leg straight back at the same time.",
                "Keep your hips and shoulders level like a tabletop — imagine balancing a cup of water on your low back.",
                "Hold the full extension for 1–2 seconds, squeezing your glute and core.",
                "Return smoothly and switch sides."
            ),
            watchOut = "Kicking the back leg too high and dipping the lower back.",
            swap = "Dead bug."
        ),
        "Knee_Push_Ups" to ExerciseGuide(
            id = "Knee_Push_Ups",
            title = "Knee / Incline Push-Ups",
            assetFolder = null,
            video = FormVideo(
                youtubeId = "rrVwNeIpy-k",
                title = "How To Correctly Do Knee Push Ups (3 Steps)",
                channel = "Stozfit"
            ),
            primaryMuscles = listOf("Chest", "Arms"),
            secondaryMuscles = listOf("Shoulders", "Core"),
            loadNote = "Bodyweight on yoga mat (or hands elevated on a sturdy sofa/wall).",
            setup = "Place hands slightly wider than shoulder-width on the mat, knees resting comfortably on the pad, body straight from head to knees.",
            cues = listOf(
                "Tuck your elbows at about a 45° angle from your ribs rather than straight out to the sides.",
                "Brace your core and glutes so your hips move down together with your chest.",
                "Lower your chest toward the mat for 2 seconds, then press firmly back up.",
                "Progress to full toe push-ups as you get stronger."
            ),
            watchOut = "Letting your hips sag or sticking your glutes up so only your head bobs down.",
            swap = "Wall push-ups or sofa incline push-ups."
        ),
        "Bodyweight_Squat" to ExerciseGuide(
            id = "Bodyweight_Squat",
            title = "Bodyweight / Sumo Squat (Mat)",
            assetFolder = null,
            video = FormVideo(
                youtubeId = "n_xLyzPEX7A",
                title = "How To Bodyweight Squat With Perfect Form",
                channel = "Chris Gates Fitness"
            ),
            femaleAssetPath = "exercises_female/female_kb_goblet_squat.jpg",
            primaryMuscles = listOf("Quads", "Glutes"),
            secondaryMuscles = listOf("Inner Thighs", "Core"),
            loadNote = "Bodyweight only — no dumbbell, kettlebell, or barbell required.",
            setup = "Stand with feet shoulder-width (or wider with toes out 30–45° for Sumo Squats) on or beside your yoga mat.",
            cues = listOf(
                "Keep your chest proud and clasp your hands in front for balance.",
                "Sit your hips back and down until thighs are at or near parallel to the floor.",
                "Keep knees tracking in line with your toes — don't let them cave inward.",
                "Drive through your whole foot and squeeze your glutes at the top."
            ),
            watchOut = "Heels lifting off the floor or knees collapsing inward.",
            swap = "Sit-to-stand squat onto a chair."
        ),
        "Side_Lying_Leg_Lifts" to ExerciseGuide(
            id = "Side_Lying_Leg_Lifts",
            title = "Side-Lying Leg Lifts (Yoga Mat)",
            assetFolder = null,
            video = FormVideo(
                youtubeId = "TdfRsUbODlM",
                title = "Side Lying Leg Lift — Proper Form",
                channel = "Claire DeFitt"
            ),
            primaryMuscles = listOf("Outer Thighs", "Glute Medius"),
            secondaryMuscles = listOf("Core"),
            loadNote = "Bodyweight on yoga mat.",
            setup = "Lie on your side on the yoga mat with hips stacked vertically, bottom knee slightly bent for balance, and top leg straight.",
            cues = listOf(
                "Keep your top foot parallel or slightly toes-down so the outer glute does the lifting.",
                "Lift the top leg 30–45° with smooth control — no swinging.",
                "Pause briefly at the top, then lower slowly without resting completely between reps.",
                "Keep your waist lifted slightly off the mat to stay aligned."
            ),
            watchOut = "Rolling your top hip backward and turning it into a front-thigh leg swing.",
            swap = "Fire hydrants."
        ),
        "Bicycle_Crunches" to ExerciseGuide(
            id = "Bicycle_Crunches",
            title = "Bicycle Crunches (Yoga Mat)",
            assetFolder = null,
            video = FormVideo(
                youtubeId = "cFDS2S6Vqis",
                title = "Bicycle Crunches: Rotate Your Core the Right Way",
                channel = "Go with JO FITNESS"
            ),
            primaryMuscles = listOf("Abs", "Obliques"),
            secondaryMuscles = listOf("Hip Flexors"),
            loadNote = "Bodyweight on yoga mat.",
            setup = "Lie on your back with fingertips lightly behind your ears (don't pull on your neck) and legs lifted in tabletop.",
            cues = listOf(
                "Curl your shoulder blades slightly off the mat and bring your right shoulder toward your left knee while extending the right leg.",
                "Rotate through your ribcage — lead with the shoulder, not just the elbow.",
                "Move slowly (2 seconds per side) so your abs control every rep.",
                "Keep your lower back pressed down as the opposite leg extends."
            ),
            watchOut = "Yanking your neck forward and rushing through frantic kicks.",
            swap = "Dead bug."
        ),
        "Superman_Extension" to ExerciseGuide(
            id = "Superman_Extension",
            title = "Superman Back Extensions (Mat)",
            assetFolder = null,
            video = FormVideo(
                youtubeId = "jTNpZIl1qU0",
                title = "Proper Back Extension and Superman Form",
                channel = "MoveU"
            ),
            primaryMuscles = listOf("Lower & Upper Back", "Posture"),
            secondaryMuscles = listOf("Glutes", "Rear Shoulders"),
            loadNote = "Bodyweight face-down on yoga mat.",
            setup = "Lie face down on your yoga mat with arms extended forward (or in a 'W' cactus shape) and eyes looking down at the mat.",
            cues = listOf(
                "Squeeze your glutes and gently lift your chest, arms, and thighs a few inches off the mat.",
                "Pull your shoulder blades down away from your ears to strengthen upper-back posture.",
                "Hold at the top for 2 seconds while breathing steadily.",
                "Lower smoothly without dropping abruptly."
            ),
            watchOut = "Cranking your head up to look forward, which pinches the neck.",
            swap = "Bird-dog."
        ),
        "Side_Plank" to ExerciseGuide(
            id = "Side_Plank",
            title = "Modified Side Plank (Yoga Mat)",
            assetFolder = null,
            video = FormVideo(
                youtubeId = "8imTmxwFgRg",
                title = "How to Do Modified Side Planks (Beginner Guide)",
                channel = "VIGEO"
            ),
            primaryMuscles = listOf("Obliques", "Core"),
            secondaryMuscles = listOf("Glute Medius", "Shoulders"),
            loadNote = "Bodyweight on yoga mat (bend bottom knee for modified version).",
            setup = "Lie on your side with your elbow directly under your shoulder and knees bent 90° (or legs straight for full side plank).",
            cues = listOf(
                "Lift your hips until your body forms a straight diagonal line from head to knees/feet.",
                "Push the floor away with your bottom forearm so your shoulder stays strong and packed.",
                "Keep your top hip stacked right over the bottom hip — don't roll forward.",
                "Hold steadily while breathing calmly, then match the time on the other side."
            ),
            watchOut = "Letting the bottom hip sag toward the mat or collapsing into the shoulder.",
            swap = "Forearm plank."
        ),
        "Cat_Cow_Stretch" to ExerciseGuide(
            id = "Cat_Cow_Stretch",
            title = "Cat-Cow, Child's Pose & Hip Stretch",
            assetFolder = null,
            video = FormVideo(
                youtubeId = "2of247Kt0tU",
                title = "Cat-Cow Pose (Marjaryasana-Bitilasana)",
                channel = "Muscle & Motion"
            ),
            primaryMuscles = listOf("Spine Mobility", "Hips"),
            secondaryMuscles = listOf("Hamstrings", "Lower Back"),
            loadNote = "Bodyweight yoga mat recovery flow.",
            setup = "Start on all fours on your yoga mat with knees padded comfortably.",
            cues = listOf(
                "Inhale to gently arch your back and lift your chest (Cow); exhale to round your spine toward the ceiling (Cat) for 6–8 slow reps.",
                "Sit your hips back onto your heels with arms reaching forward into Child's Pose for 45 seconds.",
                "Step one foot forward into a kneeling lunge to gently open each hip flexor for 30–45 seconds per side.",
                "Move within a comfortable stretch — never force sharp joint pain."
            ),
            watchOut = "Rushing through stretches while holding your breath.",
            swap = "Gentle 10-minute flat treadmill walk."
        ),
        "Kettlebell_Swing" to ExerciseGuide(
            id = "Kettlebell_Swing",
            title = "Two-Hand Kettlebell Swing",
            assetFolder = null,
            video = FormVideo(
                youtubeId = "aSYap2yhW8s",
                title = "The BEST Kettlebell Swing Tutorial",
                channel = "Squat University"
            ),
            primaryMuscles = listOf("Glutes", "Hamstrings"),
            secondaryMuscles = listOf("Core", "Conditioning", "Lower Back"),
            loadNote = "One kettlebell held with both hands. Power comes from the hips, not the arms.",
            setup = "Stand just behind the kettlebell with feet slightly wider than shoulder-width, hinge hips back, and grip the handle with both hands.",
            cues = listOf(
                "Hike the bell back between your upper thighs like a football snap, keeping shins mostly vertical.",
                "Snap your hips forward forcefully and squeeze glutes + abs tall at the top — the bell floats to chest height.",
                "Let your arms act like relaxed ropes holding the bell; do not lift with your shoulders.",
                "Wait until your forearms touch your inner thighs on the way down before hinging hips back."
            ),
            watchOut = "Squatting up and down or leaning back at the top — stay tall like a standing plank at lockout.",
            swap = "Kettlebell Romanian deadlift or glute bridge."
        ),
        "Kettlebell_Halo" to ExerciseGuide(
            id = "Kettlebell_Halo",
            title = "Kettlebell Halo (Yoga Mat)",
            assetFolder = null,
            video = FormVideo(
                youtubeId = "13SFATc-mJ4",
                title = "How to Perform the Kettlebell Halo",
                channel = "Coach Gabe West"
            ),
            femaleAssetPath = "exercises_female/female_kb_halo.jpg",
            primaryMuscles = listOf("Shoulders", "Core"),
            secondaryMuscles = listOf("Upper Back", "Triceps"),
            loadNote = "One light-to-moderate kettlebell held upside-down by the side horns.",
            setup = "Stand or half-kneel on your yoga mat holding the kettlebell upside-down by the horns at chest height.",
            cues = listOf(
                "Brace your ribs down and glutes tight so your torso stays completely still.",
                "Slowly orbit the kettlebell close around the back of your head to the opposite shoulder.",
                "Keep elbows tucked relatively close rather than flaring wide.",
                "Reverse direction cleanly on each rep (or alternate clockwise / counter-clockwise)."
            ),
            watchOut = "Tilting your head forward or arching your lower back to clear the bell.",
            swap = "Kettlebell overhead press."
        ),
        "Kettlebell_Floor_Press" to ExerciseGuide(
            id = "Kettlebell_Floor_Press",
            title = "Kettlebell Floor Press (Yoga Mat)",
            assetFolder = null,
            video = FormVideo(
                youtubeId = "4ULa6AJcjr8",
                title = "The Kettlebell Floor Press",
                channel = "Zack Henderson"
            ),
            femaleAssetPath = "exercises_female/female_kb_floor_press.jpg",
            primaryMuscles = listOf("Chest", "Triceps"),
            secondaryMuscles = listOf("Front Shoulders"),
            loadNote = "One kettlebell pressed single-arm (or two bells) lying on a yoga mat.",
            setup = "Lie on your back on the yoga mat with knees bent and feet flat. Hold the kettlebell handle cleanly with wrist straight and bell resting against the back of your forearm.",
            cues = listOf(
                "Keep your elbow tucked ~45° from your torso — not flared straight out at 90°.",
                "Lower slowly until the back of your upper arm gently taps the yoga mat; pause 1 second.",
                "Press straight up over your mid-chest and squeeze your chest and triceps at the top.",
                "Brace your free arm out to the side on the mat for balance during single-arm sets."
            ),
            watchOut = "Bending the wrist backward under the kettlebell or bouncing your elbow off the floor.",
            swap = "Knee / incline push-ups."
        ),
        "Kettlebell_Deadlift" to ExerciseGuide(
            id = "Kettlebell_Deadlift",
            title = "Kettlebell Deadlift (Yoga Mat)",
            assetFolder = null,
            video = FormVideo(
                youtubeId = "hinonqqzatk",
                title = "How To Do a Kettlebell Deadlift | The Right Way",
                channel = "Well+Good"
            ),
            femaleAssetPath = "exercises_female/female_kb_rdl.jpg",
            primaryMuscles = listOf("Glutes", "Hamstrings"),
            secondaryMuscles = listOf("Lower Back", "Core"),
            loadNote = "One kettlebell placed directly between your ankles on the floor/mat.",
            setup = "Stand with feet shoulder-width apart and the kettlebell handle lined up between your ankles.",
            cues = listOf(
                "Push your hips back and bend your knees slightly until you grip the handle with a flat spine.",
                "Pull your shoulders down away from your ears ('crush oranges in your armpits') before lifting.",
                "Drive the floor away through your whole foot and stand tall, squeezing your glutes at the top.",
                "Set the bell down under control between your feet by pushing your hips back first."
            ),
            watchOut = "Rounding the lower back or reaching forward with the bell far in front of your toes.",
            swap = "Kettlebell Romanian deadlift."
        )
    )

    fun findGuide(exerciseName: String): ExerciseGuide {
        val raw = exerciseName.trim()
        val norm = raw.lowercase()
            .replace("-", " ")
            .replace("_", " ")
            .replace(Regex("\\s+"), " ")

        val matchedKey = when {
            norm.contains("incline") && (norm.contains("press") || norm.contains("bench")) -> "Incline_Dumbbell_Press"
            norm.contains("kettlebell") && norm.contains("floor press") -> "Kettlebell_Floor_Press"
            norm.contains("halo") -> "Kettlebell_Halo"
            norm.contains("swing") -> "Kettlebell_Swing"
            norm.contains("fly") && norm.contains("rear") -> "Dumbbell_Rear_Delt_Fly"
            norm.contains("rear delt") || norm.contains("reverse fly") -> "Dumbbell_Rear_Delt_Fly"
            norm.contains("fly") || norm.contains("pec") -> "Dumbbell_Flyes"
            norm.contains("shoulder press") || norm.contains("overhead press") || norm.contains("arnold press") || norm.contains("military press") -> "Seated_Dumbbell_Press"
            norm.contains("bench press") || norm.contains("dumbbell press") || norm.contains("floor press") || norm.contains("chest press") -> "Dumbbell_Bench_Press"
            norm.contains("lateral raise") -> "Side_Lateral_Raise"
            norm.contains("overhead") && norm.contains("tricep") -> "Overhead_Triceps_Extension"
            norm.contains("tricep") && (norm.contains("pushdown") || norm.contains("pulldown") || norm.contains("rope")) -> "Triceps_Pushdown"
            norm.contains("pulldown") && (norm.contains("close") || norm.contains("underhand") || norm.contains("neutral") || norm.contains("chin")) -> "Neutral_Grip_Lat_Pulldown"
            norm.contains("pulldown") || norm.contains("pull down") || norm.contains("pull up") -> "Wide_Grip_Lat_Pulldown"
            norm.contains("single arm") || norm.contains("one arm") -> "One_Arm_Dumbbell_Row"
            norm.contains("row") -> "Bent_Over_Two_Dumbbell_Row"
            norm.contains("hammer curl") -> "Hammer_Curls"
            norm.contains("curl") && norm.contains("leg") -> "Bench_Leg_Curl"
            norm.contains("curl") -> "Dumbbell_Bicep_Curl"
            norm.contains("goblet") -> "Goblet_Squat"
            norm.contains("bulgarian") || norm.contains("split squat") -> "Bulgarian_Split_Squat"
            norm.contains("bodyweight squat") -> "Bodyweight_Squat"
            norm.contains("sumo squat") -> if (norm.contains("kettlebell")) "Goblet_Squat" else "Bodyweight_Squat"
            norm.contains("squat") -> "Goblet_Squat"
            norm.contains("lunge") -> "Dumbbell_Reverse_Lunge"
            norm.contains("romanian") || norm.contains("rdl") -> "Romanian_Deadlift"
            norm.contains("kettlebell") && norm.contains("deadlift") -> "Kettlebell_Deadlift"
            norm.contains("deadlift") -> "Romanian_Deadlift"
            norm.contains("calf") && norm.contains("dumbbell") -> "Dumbbell_Calf_Raise"
            norm.contains("calf") -> "Standing_Calf_Raise"
            norm.contains("glute bridge") || norm.contains("hip thrust") -> "Dumbbell_Glute_Bridge"
            norm.contains("donkey kick") -> "Donkey_Kicks"
            norm.contains("fire hydrant") -> "Fire_Hydrants"
            norm.contains("dead bug") -> "Dead_Bug"
            norm.contains("bird dog") -> "Bird_Dog"
            norm.contains("push up") || norm.contains("pushup") -> "Knee_Push_Ups"
            norm.contains("side lying") || norm.contains("leg lift") -> "Side_Lying_Leg_Lifts"
            norm.contains("bicycle") -> "Bicycle_Crunches"
            norm.contains("crunch") -> "Standing_Rope_Crunch"
            norm.contains("superman") -> "Superman_Extension"
            norm.contains("side plank") -> "Side_Plank"
            norm.contains("plank") -> "Forearm_Plank"
            norm.contains("russian twist") -> "Russian_Twist"
            norm.contains("cat cow") || norm.contains("child's pose") || norm.contains("hip flexor") -> "Cat_Cow_Stretch"
            norm.contains("12 3 30") || (norm.contains("treadmill") && norm.contains("incline")) -> "Treadmill_Incline_Walk"
            norm.contains("treadmill") || norm.contains("walk") || norm.contains("jog") || norm.contains("run") || norm.contains("cardio") -> "Treadmill_Cardio"
            norm.contains("mobility") || norm.contains("stretch") -> "Mobility_Flow"
            else -> null
        }

        return matchedKey?.let { guides[it] } ?: fallbackGuide(raw)
    }

    fun shouldUseFemalePhoto(exerciseName: String, preferFemalePhotos: Boolean): Boolean {
        if (preferFemalePhotos) return true
        val norm = exerciseName.trim().lowercase()
            .replace("-", " ")
            .replace("_", " ")
        return norm.contains("kettlebell") ||
            norm.contains("treadmill") ||
            norm.contains("donkey") ||
            norm.contains("hydrant") ||
            norm.contains("dead bug") ||
            norm.contains("side lying") ||
            norm.contains("side plank") ||
            norm.contains("cat cow") ||
            norm.contains("hip flexor") ||
            norm.contains("mobility") ||
            norm.contains("russian twist") ||
            norm.contains("bodyweight") ||
            norm.contains("women") ||
            norm.contains("yoga")
    }

    fun allFemaleAssetPaths(): Set<String> {
        return guides.values.mapNotNull { it.femaleAssetPath }.toSet()
    }

    private fun fallbackGuide(exerciseName: String): ExerciseGuide {
        val display = exerciseName.ifBlank { "Exercise" }
        return ExerciseGuide(
            id = "custom",
            title = display,
            assetFolder = null,
            video = null,
            primaryMuscles = emptyList(),
            secondaryMuscles = emptyList(),
            loadNote = null,
            setup = "Set up a stable stance or bench position with the target muscle braced before starting your first rep.",
            cues = listOf(
                "Control the lowering phase for 2 seconds through a comfortable, full range of motion.",
                "Pause briefly in the stretched position without bouncing.",
                "Drive smoothly through the working muscle and exhale on exertion.",
                "Stop 1–2 reps before form breaks down."
            ),
            watchOut = "Using momentum or swinging your torso to move heavier weight.",
            swap = "Tap the YouTube form search button above to view tutorials for $display."
        )
    }

    const val YOUTUBE_EMBED_BASE_URL = "https://com.improvement.bodyapp"

    fun youtubeWatchUrl(videoId: String): String =
        "https://www.youtube.com/watch?v=$videoId"

    fun youtubeThumbnailUrl(videoId: String): String =
        "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

    fun youtubeEmbedHtml(videoId: String, exerciseName: String): String {
        val safeTitle = exerciseName.replace("\"", "")
        return """
            <!DOCTYPE html>
            <html>
            <head>
              <meta name="viewport" content="width=device-width, initial-scale=1.0">
              <meta name="referrer" content="strict-origin-when-cross-origin">
              <style>
                html, body { margin: 0; padding: 0; width: 100%; height: 100%; background: #000; overflow: hidden; }
                iframe { width: 100%; height: 100%; border: 0; display: block; }
              </style>
            </head>
            <body>
              <iframe
                src="https://www.youtube.com/embed/$videoId?playsinline=1&rel=0&modestbranding=1&fs=1"
                title="$safeTitle form video"
                referrerpolicy="strict-origin-when-cross-origin"
                allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share"
                allowfullscreen>
              </iframe>
            </body>
            </html>
        """.trimIndent()
    }

    fun youtubeSearchUrl(exerciseName: String): String {
        val query = URLEncoder.encode("$exerciseName proper form", "UTF-8")
        return "https://www.youtube.com/results?search_query=$query"
    }
}
