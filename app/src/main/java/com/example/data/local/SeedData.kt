package com.example.data.local

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

object SeedData {

    fun defaultProfile(): UserProfileEntity = UserProfileEntity()

    fun defaultWeightLogs(today: LocalDate = LocalDate.now()): List<WeightLogEntity> = listOf(
        WeightLogEntity(dateIso = today.toString(), weightLbs = 115.0, note = "Starting baseline")
    )

    val defaultExercises: List<ExerciseEntity> = listOf(
        // Session A · Push & Legs
        ExerciseEntity(
            id = "pushup",
            name = "Standard Push-Up",
            muscleGroup = "Chest · Front Shoulders · Triceps",
            formCue = "Elbows at ~45°, squeeze glutes so your lower back stays straight. Lower chest to the floor under control.",
            progressionTip = "Start on knees if needed, or elevate feet on a chair once you hit 15 clean reps.",
            animationKey = "pushup",
            sessionTag = "A",
            sortOrder = 1
        ),
        ExerciseEntity(
            id = "diamond",
            name = "Diamond Push-Up",
            muscleGroup = "Triceps · Inner Chest",
            formCue = "Place thumbs and index fingers together under your chest. Lower smoothly until your chest taps your hands.",
            progressionTip = "Widen hands slightly if wrists feel tight; slow down the lowering phase.",
            animationKey = "diamond",
            sessionTag = "A",
            sortOrder = 2
        ),
        ExerciseEntity(
            id = "nordic",
            name = "Reverse Nordic Curl",
            muscleGroup = "Quads (Floor Squat Alternative)",
            formCue = "Kneel tall on a folded towel or mat, lock hips straight with glutes tight, lean backward slowly, then pull up.",
            progressionTip = "Start with a small lean and gradually increase depth over the coming weeks.",
            animationKey = "nordic",
            sessionTag = "A",
            sortOrder = 3
        ),
        ExerciseEntity(
            id = "superman_a",
            name = "Superman Hold & Pull",
            muscleGroup = "Upper/Lower Back · Rear Shoulders",
            formCue = "Lie face down, lift chest and thighs slightly, pull elbows back toward your ribs, and squeeze 2 seconds.",
            progressionTip = "Pause 3 seconds at peak squeeze on every rep for extra upper-back tension.",
            animationKey = "superman",
            sessionTag = "A",
            sortOrder = 4
        ),
        ExerciseEntity(
            id = "walkout_a",
            name = "Glute Bridge Walkout",
            muscleGroup = "Hamstrings · Glutes",
            formCue = "Hold hips high in a bridge and walk your heels out in tiny steps until legs are nearly straight, then walk back.",
            progressionTip = "Keep hips from dropping as you extend out. Aim for 6–10 slow walkouts per set.",
            animationKey = "walkout",
            sessionTag = "A",
            sortOrder = 5
        ),
        ExerciseEntity(
            id = "hollow_a",
            name = "Hollow Body Hold",
            muscleGroup = "Abs · Deep Core",
            formCue = "Press lower back firmly into the floor and hover shoulders and straight legs a few inches up.",
            progressionTip = "Hold 20–45 seconds per set. Bend knees toward your chest to make it easier while building control.",
            animationKey = "hollow",
            sessionTag = "A",
            defaultHoldSeconds = 30,
            sortOrder = 6
        ),
        // Session B · Shoulders & Hinge
        ExerciseEntity(
            id = "pike",
            name = "Pike Push-Up",
            muscleGroup = "Shoulders · Upper Chest · Triceps",
            formCue = "Push hips up into an inverted V. Bend elbows so the top of your head moves slightly forward toward the floor.",
            progressionTip = "Walk feet closer to your hands or elevate feet on a low step to load shoulders heavier.",
            animationKey = "pike",
            sessionTag = "B",
            sortOrder = 1
        ),
        ExerciseEntity(
            id = "sl_bridge",
            name = "Single-Leg Glute Bridge",
            muscleGroup = "Glutes · Hamstrings",
            formCue = "One knee bent, opposite leg raised straight. Drive through your planted heel and hold 2 seconds at the top.",
            progressionTip = "Perform the target reps on EACH leg. Keep pelvis level from side to side.",
            animationKey = "sl_bridge",
            sessionTag = "B",
            sortOrder = 2
        ),
        ExerciseEntity(
            id = "superman_b",
            name = "Superman Hold & Pull",
            muscleGroup = "Upper/Lower Back · Rear Shoulders",
            formCue = "Lift chest and legs off the mat, drive elbows down toward ribs as if squeezing a pencil between shoulder blades.",
            progressionTip = "Pause 2–3 seconds per rep. Keep your gaze down at the mat so your neck stays neutral.",
            animationKey = "superman",
            sessionTag = "B",
            sortOrder = 3
        ),
        ExerciseEntity(
            id = "walkout_b",
            name = "Glute Bridge Walkout",
            muscleGroup = "Hamstrings · Glutes",
            formCue = "Start in a two-leg bridge, walk heels out step-by-step until legs are nearly straight, then pull back in.",
            progressionTip = "Wear socks on hardwood/tile to turn this into even tougher hamstring slides.",
            animationKey = "walkout",
            sessionTag = "B",
            sortOrder = 4
        ),
        ExerciseEntity(
            id = "hollow_b",
            name = "Hollow Body Hold",
            muscleGroup = "Abs · Deep Core",
            formCue = "Flatten lower back against the mat with arms overhead and legs extended just off the floor.",
            progressionTip = "Hold 20–45 seconds per set. Stop the set if your lower back arches off the floor.",
            animationKey = "hollow",
            sessionTag = "B",
            defaultHoldSeconds = 30,
            sortOrder = 5
        )
    )

    fun defaultMealsForDate(dateIso: String): List<FoodLogEntryEntity> = listOf(
        FoodLogEntryEntity(
            dateIso = dateIso,
            mealSlot = MealSlot.BREAKFAST.name,
            templateKey = "breakfast",
            name = "Breakfast · Eggs, Toast & Whole Milk",
            description = "3 whole eggs scrambled, 2 slices whole-grain toast w/ 1 tbsp butter, 1 cup whole milk",
            calories = 620.0,
            proteinG = 32.0,
            carbsG = 46.0,
            fatG = 34.0,
            fiberG = 5.0,
            sugarG = 14.0,
            sodiumMg = 620.0,
            calciumMg = 390.0,
            ironMg = 3.6,
            vitaminCMg = 0.0,
            vitaminDMcg = 5.8,
            potassiumMg = 630.0,
            magnesiumMg = 72.0,
            isCompleted = false,
            loggedAtMs = 1L
        ),
        FoodLogEntryEntity(
            dateIso = dateIso,
            mealSlot = MealSlot.LUNCH.name,
            templateKey = "lunch",
            name = "Lunch · Chicken Thigh & White Rice",
            description = "5 oz cooked chicken thigh, 1 cup cooked white rice, 1 tbsp olive oil, mixed veggies",
            calories = 620.0,
            proteinG = 35.0,
            carbsG = 56.0,
            fatG = 28.0,
            fiberG = 4.5,
            sugarG = 4.0,
            sodiumMg = 240.0,
            calciumMg = 60.0,
            ironMg = 3.0,
            vitaminCMg = 28.0,
            vitaminDMcg = 0.3,
            potassiumMg = 540.0,
            magnesiumMg = 64.0,
            isCompleted = false,
            loggedAtMs = 2L
        ),
        FoodLogEntryEntity(
            dateIso = dateIso,
            mealSlot = MealSlot.SHAKE.name,
            templateKey = "shake",
            name = "Afternoon Shake · Banana Oat PB",
            description = "1 cup whole milk, 1 banana, 1/2 cup rolled oats, 2 tbsp peanut butter (blended)",
            calories = 595.0,
            proteinG = 21.0,
            carbsG = 74.0,
            fatG = 25.0,
            fiberG = 9.0,
            sugarG = 29.0,
            sodiumMg = 250.0,
            calciumMg = 340.0,
            ironMg = 2.6,
            vitaminCMg = 10.0,
            vitaminDMcg = 2.9,
            potassiumMg = 990.0,
            magnesiumMg = 148.0,
            isCompleted = false,
            loggedAtMs = 3L
        ),
        FoodLogEntryEntity(
            dateIso = dateIso,
            mealSlot = MealSlot.DINNER.name,
            templateKey = "dinner",
            name = "Dinner · Ground Beef, Pasta & Broccoli",
            description = "4 oz cooked 85/15 ground beef (or salmon), 1 cup cooked pasta, 1/2 cup marinara, broccoli",
            calories = 625.0,
            proteinG = 40.0,
            carbsG = 58.0,
            fatG = 24.0,
            fiberG = 7.0,
            sugarG = 10.0,
            sodiumMg = 590.0,
            calciumMg = 95.0,
            ironMg = 4.9,
            vitaminCMg = 89.0,
            vitaminDMcg = 0.4,
            potassiumMg = 1080.0,
            magnesiumMg = 82.0,
            isCompleted = false,
            loggedAtMs = 4L
        )
    )

    val defaultGroceries: List<GroceryItemEntity> = listOf(
        GroceryItemEntity(aisle = "Produce", name = "Bananas", quantity = "1 bunch (7 bananas)", sortOrder = 1),
        GroceryItemEntity(aisle = "Produce", name = "Broccoli", quantity = "3–4 heads (or 3 frozen bags)", sortOrder = 2),
        GroceryItemEntity(aisle = "Produce", name = "Mixed vegetables", quantity = "3 bags (12–16 oz each)", sortOrder = 3),
        GroceryItemEntity(aisle = "Meat & Dairy", name = "Large eggs", quantity = "2 dozen (21 used/week)", sortOrder = 4),
        GroceryItemEntity(aisle = "Meat & Dairy", name = "Chicken thighs (boneless, skinless)", quantity = "3–3.5 lbs", sortOrder = 5),
        GroceryItemEntity(aisle = "Meat & Dairy", name = "85/15 ground beef (or salmon)", quantity = "2.5 lbs", sortOrder = 6),
        GroceryItemEntity(aisle = "Meat & Dairy", name = "Whole milk", quantity = "1 gallon", sortOrder = 7),
        GroceryItemEntity(aisle = "Meat & Dairy", name = "Butter", quantity = "1 pack (sticks)", sortOrder = 8),
        GroceryItemEntity(aisle = "Grains, Pasta & Bakery", name = "Whole-grain bread", quantity = "1 large loaf (14+ slices)", sortOrder = 9),
        GroceryItemEntity(aisle = "Grains, Pasta & Bakery", name = "White rice", quantity = "1 bag (2 lb)", sortOrder = 10),
        GroceryItemEntity(aisle = "Grains, Pasta & Bakery", name = "Old-fashioned rolled oats", quantity = "1 canister (18 oz+)", sortOrder = 11),
        GroceryItemEntity(aisle = "Grains, Pasta & Bakery", name = "Pasta", quantity = "1 box (16 oz)", sortOrder = 12),
        GroceryItemEntity(aisle = "Pantry & Condiments", name = "Peanut butter", quantity = "1 jar (16 oz)", sortOrder = 13),
        GroceryItemEntity(aisle = "Pantry & Condiments", name = "Marinara sauce", quantity = "1 large jar (32 oz)", sortOrder = 14),
        GroceryItemEntity(aisle = "Pantry & Condiments", name = "Extra-virgin olive oil", quantity = "1 bottle (16 oz)", sortOrder = 15)
    )

    val bundledFoods: List<FoodItemEntity> = listOf(
        FoodItemEntity("f_egg", "000000000001", "Whole Large Egg", "Staple", "BUNDLED", "1 egg (50g)", 50.0, 72.0, 6.3, 0.4, 4.8, 0.0, 0.2, 71.0, 28.0, 0.9, 0.0, 1.1, 69.0, 6.0, true),
        FoodItemEntity("f_chicken_thigh", null, "Chicken Thigh (cooked)", "Staple", "BUNDLED", "5 oz (142g)", 142.0, 296.0, 34.0, 0.0, 17.0, 0.0, 0.0, 120.0, 16.0, 1.7, 0.0, 0.2, 340.0, 34.0, true),
        FoodItemEntity("f_white_rice", null, "White Rice (cooked)", "Staple", "BUNDLED", "1 cup (158g)", 158.0, 205.0, 4.3, 44.5, 0.4, 0.6, 0.1, 2.0, 16.0, 1.9, 0.0, 0.0, 55.0, 19.0, true),
        FoodItemEntity("f_oats", "003000001020", "Rolled Oats (dry)", "Staple", "BUNDLED", "1/2 cup (40g)", 40.0, 150.0, 5.0, 27.0, 2.5, 4.0, 1.0, 0.0, 20.0, 1.7, 0.0, 0.0, 145.0, 56.0, true),
        FoodItemEntity("f_banana", null, "Banana (medium)", "Produce", "BUNDLED", "1 medium (118g)", 118.0, 105.0, 1.3, 27.0, 0.4, 3.1, 14.4, 1.0, 6.0, 0.3, 10.3, 0.0, 422.0, 32.0, true),
        FoodItemEntity("f_whole_milk", null, "Whole Milk (Vitamin D)", "Dairy", "BUNDLED", "1 cup (244g)", 244.0, 149.0, 7.7, 11.7, 7.9, 0.0, 12.3, 105.0, 276.0, 0.1, 0.0, 2.9, 322.0, 24.0, true),
        FoodItemEntity("f_pb", null, "Peanut Butter (Creamy)", "Pantry", "BUNDLED", "2 tbsp (32g)", 32.0, 190.0, 7.0, 7.0, 16.0, 2.0, 3.0, 140.0, 17.0, 0.6, 0.0, 0.0, 189.0, 55.0, true),
        FoodItemEntity("f_beef_85", null, "Ground Beef 85/15 (cooked)", "Meat", "BUNDLED", "4 oz (113g)", 113.0, 283.0, 29.0, 0.0, 17.6, 0.0, 0.0, 82.0, 18.0, 2.9, 0.0, 0.1, 355.0, 24.0, true),
        FoodItemEntity("f_salmon", null, "Atlantic Salmon (cooked)", "Seafood", "BUNDLED", "4 oz (113g)", 113.0, 233.0, 25.0, 0.0, 14.0, 0.0, 0.0, 69.0, 17.0, 0.4, 4.0, 14.9, 434.0, 34.0, false),
        FoodItemEntity("f_pasta", null, "Pasta (cooked)", "Grains", "BUNDLED", "1 cup (140g)", 140.0, 221.0, 8.1, 43.2, 1.3, 2.5, 0.8, 1.0, 10.0, 1.8, 0.0, 0.0, 62.0, 25.0, true),
        FoodItemEntity("f_marinara", null, "Marinara Sauce", "Pantry", "BUNDLED", "1/2 cup (125g)", 125.0, 70.0, 2.0, 11.0, 2.0, 2.5, 7.0, 480.0, 25.0, 0.9, 12.0, 0.0, 390.0, 18.0, false),
        FoodItemEntity("f_broccoli", null, "Broccoli (steamed)", "Produce", "BUNDLED", "1 cup (156g)", 156.0, 55.0, 3.7, 11.2, 0.6, 5.1, 2.2, 64.0, 62.0, 1.0, 101.0, 0.0, 457.0, 33.0, false),
        FoodItemEntity("f_olive_oil", null, "Extra-Virgin Olive Oil", "Pantry", "BUNDLED", "1 tbsp (14g)", 14.0, 119.0, 0.0, 0.0, 13.5, 0.0, 0.0, 0.0, 0.0, 0.1, 0.0, 0.0, 0.0, 0.0, false),
        FoodItemEntity("f_butter", null, "Unsalted Butter", "Dairy", "BUNDLED", "1 tbsp (14g)", 14.0, 102.0, 0.1, 0.0, 11.5, 0.0, 0.0, 2.0, 3.0, 0.0, 0.0, 0.2, 3.0, 0.0, false),
        FoodItemEntity("f_wg_bread", null, "Whole-Grain Bread", "Bakery", "BUNDLED", "1 slice (34g)", 34.0, 90.0, 4.0, 16.0, 1.2, 2.5, 2.0, 150.0, 40.0, 1.0, 0.0, 0.0, 85.0, 28.0, false),
        FoodItemEntity("f_greek_yogurt", null, "Greek Yogurt (Plain Full Fat)", "Dairy", "BUNDLED", "1 cup (227g)", 227.0, 220.0, 20.0, 9.0, 11.0, 0.0, 7.0, 80.0, 230.0, 0.1, 0.0, 0.2, 320.0, 25.0, false),
        FoodItemEntity("f_cottage_cheese", null, "Cottage Cheese (4%)", "Dairy", "BUNDLED", "1 cup (225g)", 225.0, 220.0, 25.0, 8.0, 9.7, 0.0, 6.0, 740.0, 187.0, 0.2, 0.0, 0.1, 234.0, 18.0, false),
        FoodItemEntity("f_avocado", null, "Avocado (half)", "Produce", "BUNDLED", "1/2 fruit (100g)", 100.0, 160.0, 2.0, 8.5, 14.7, 6.7, 0.7, 7.0, 12.0, 0.6, 10.0, 0.0, 485.0, 29.0, false),
        FoodItemEntity("f_sweet_potato", null, "Sweet Potato (baked)", "Produce", "BUNDLED", "1 medium (150g)", 150.0, 135.0, 3.0, 31.0, 0.2, 5.0, 9.7, 54.0, 57.0, 1.0, 29.4, 0.0, 712.0, 40.0, false),
        FoodItemEntity("f_chicken_breast", null, "Chicken Breast (cooked)", "Meat", "BUNDLED", "5 oz (142g)", 142.0, 234.0, 44.0, 0.0, 5.1, 0.0, 0.0, 105.0, 21.0, 1.5, 0.0, 0.1, 363.0, 41.0, false),
        FoodItemEntity("f_tofu", null, "Extra-Firm Tofu", "Plant", "BUNDLED", "1/2 block (150g)", 150.0, 140.0, 15.0, 4.0, 7.5, 2.0, 1.0, 15.0, 350.0, 2.7, 0.0, 0.0, 220.0, 55.0, false),
        FoodItemEntity("f_almonds", null, "Almonds (raw)", "Snacks", "BUNDLED", "1 oz (28g)", 28.0, 164.0, 6.0, 6.1, 14.2, 3.5, 1.2, 0.0, 76.0, 1.1, 0.0, 0.0, 208.0, 76.0, false),
        FoodItemEntity("f_whey", null, "Whey Protein Isolate", "Supplement", "BUNDLED", "1 scoop (30g)", 30.0, 120.0, 25.0, 2.0, 1.0, 0.0, 1.0, 65.0, 120.0, 0.3, 0.0, 0.0, 160.0, 20.0, false),
        FoodItemEntity("f_spinach", null, "Fresh Spinach", "Produce", "BUNDLED", "2 cups (60g)", 60.0, 14.0, 1.7, 2.2, 0.2, 1.3, 0.3, 47.0, 59.0, 1.6, 16.9, 0.0, 335.0, 47.0, false),
        FoodItemEntity("f_blueberries", null, "Blueberries", "Produce", "BUNDLED", "1 cup (148g)", 148.0, 84.0, 1.1, 21.4, 0.5, 3.6, 14.7, 1.0, 9.0, 0.4, 14.4, 0.0, 114.0, 9.0, false),
        FoodItemEntity("f_soy_milk", null, "Unsweetened Soy Milk", "Dairy-Free", "BUNDLED", "1 cup (243g)", 243.0, 80.0, 7.0, 4.0, 4.0, 2.0, 1.0, 85.0, 300.0, 1.1, 0.0, 2.5, 300.0, 40.0, false),
        FoodItemEntity("f_sunbutter", null, "Sunflower Seed Butter", "Nut-Free", "BUNDLED", "2 tbsp (32g)", 32.0, 200.0, 7.0, 7.0, 16.0, 4.0, 3.0, 105.0, 25.0, 1.4, 0.0, 0.0, 220.0, 105.0, false)
    )

    fun defaultWeeklySchedule(today: LocalDate = LocalDate.now()): List<ScheduledActivityEntity> {
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        return listOf(
            ScheduledActivityEntity(
                dateIso = monday.toString(),
                title = "Full Body A · Push & Legs",
                type = ActivityType.FLOOR_A.name,
                durationMinutes = 40,
                metValue = 5.0,
                estimatedCaloriesBurned = 183,
                notes = "FloorGain 155 · Week 1 (3×8–10)"
            ),
            ScheduledActivityEntity(
                dateIso = monday.plusDays(1).toString(),
                title = "Active Recovery Walk",
                type = ActivityType.WALK.name,
                durationMinutes = 25,
                distanceMiles = 1.2,
                metValue = 3.5,
                estimatedCaloriesBurned = 80,
                notes = "Light appetite boost & mobility"
            ),
            ScheduledActivityEntity(
                dateIso = monday.plusDays(2).toString(),
                title = "Full Body B · Shoulders & Hinge",
                type = ActivityType.FLOOR_B.name,
                durationMinutes = 40,
                metValue = 5.0,
                estimatedCaloriesBurned = 183,
                notes = "FloorGain 155 · Week 1 (3×8–10)"
            ),
            ScheduledActivityEntity(
                dateIso = monday.plusDays(3).toString(),
                title = "Rest & Meal Prep Day",
                type = ActivityType.REST.name,
                durationMinutes = 0,
                metValue = 0.0,
                estimatedCaloriesBurned = 0,
                notes = "Cook rice + chicken thighs batch"
            ),
            ScheduledActivityEntity(
                dateIso = monday.plusDays(4).toString(),
                title = "Full Body A · Push & Legs",
                type = ActivityType.FLOOR_A.name,
                durationMinutes = 45,
                metValue = 5.0,
                estimatedCaloriesBurned = 205,
                notes = "Push 1–2 reps shy of failure"
            )
        )
    }
}
