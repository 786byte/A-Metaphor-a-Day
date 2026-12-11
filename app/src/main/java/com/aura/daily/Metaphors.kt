package com.aura.daily

data class Metaphor(
    val title: String,
    val meaning: String,
    val bangla: String,
    val tip: String,
)

object Metaphors {
    val all: List<Metaphor> = listOf(
        Metaphor(
            "Be the lighthouse, not the storm",
            "Be the steady light students steer by, not the weather they have to survive.",
            "ঝড় নয়, বাতিঘর হও — অস্থির ঢেউয়ের মাঝে তুমিই স্থির আলো।",
            "When the room gets loud, lower your voice and slow down instead of raising it.",
        ),
        Metaphor(
            "A still lake reflects the mountain",
            "A calm mind sees students clearly. Agitation blurs everything you look at.",
            "স্থির জলেই পাহাড়ের ছবি স্পষ্ট দেখা যায়।",
            "Before answering a tough question, take one slow breath and repeat the question back.",
        ),
        Metaphor(
            "A tree doesn't chase birds",
            "Become worth coming to. Attention follows presence, not pursuit.",
            "গাছ পাখির পিছনে ছোটে না, পাখিরাই গাছের কাছে আসে।",
            "Don't chase a distracted student with words. Stand still, wait, and let them come back to you.",
        ),
        Metaphor(
            "Speak like a slow river",
            "Unhurried speech carries weight and gives ideas time to sink in.",
            "ধীর নদীর মতো কথা বলো — গভীর, শান্ত, অবিরাম।",
            "Give your single most important instruction today at half your normal speed.",
        ),
        Metaphor(
            "Your posture is your headline",
            "Students read your body before they hear a single word.",
            "তোমার দাঁড়ানোর ভঙ্গিই তোমার প্রথম শিরোনাম।",
            "Open the lesson standing tall, feet planted, shoulders open, and say nothing for the first five seconds.",
        ),
        Metaphor(
            "The lion doesn't explain itself",
            "Authority shows in calm consistency, not in long justifications.",
            "সিংহ নিজেকে ব্যাখ্যা করে না — তার উপস্থিতিই যথেষ্ট।",
            "Give one instruction once, clearly, then wait. Resist adding \"because…\".",
        ),
        Metaphor(
            "Your eyes are spotlights",
            "Where you look, attention follows. Let your gaze include everyone.",
            "তোমার চোখ আলোর মতো — যেখানে পড়ে, সেখানেই মনোযোগ জাগে।",
            "Make deliberate eye contact with every student at least once in the first five minutes.",
        ),
        Metaphor(
            "The pause is the drumroll",
            "A moment of silence before a key point builds anticipation.",
            "বিরতিই ঢাকের বাদ্য — জরুরি কথার আগে একটু থামো।",
            "Pause for three full seconds before you reveal an answer or the main idea.",
        ),
        Metaphor(
            "Be a thermostat, not a thermometer",
            "Set the temperature of the room; don't just report it.",
            "থার্মোমিটার নয়, থার্মোস্ট্যাট হও — ক্লাসের মেজাজ তুমিই ঠিক করো।",
            "If energy is low, lift yours first. If the room is frantic, lower yours first.",
        ),
        Metaphor(
            "A sharp knife needs few strokes",
            "Clear, prepared words do more than many words.",
            "ধারালো ছুরিতে অল্প টানেই কাজ হয়।",
            "Cut today's main explanation down to the three sentences that matter most.",
        ),
        Metaphor(
            "The captain stays calm in rough seas",
            "When things go wrong, your composure is the class's sense of safety.",
            "উত্তাল সাগরে নাবিক শান্ত থাকলে সবাই নিরাপদ বোধ করে।",
            "When something fails, narrate calmly: \"Okay. Here's what we'll do.\"",
        ),
        Metaphor(
            "Mountains don't rush",
            "Steady patience outlasts urgency. Real growth takes its own time.",
            "পাহাড় তাড়াহুড়ো করে না, তবু সে আকাশ ছোঁয়।",
            "After asking a question, silently count to five before calling on anyone.",
        ),
        Metaphor(
            "The gardener knows every plant",
            "Know each student as an individual; each one needs different care.",
            "মালী প্রতিটি গাছকে চেনে — কার কতটুকু জল লাগে।",
            "Greet three students by name today, each with one personal remark.",
        ),
        Metaphor(
            "The sun shares its light and loses none",
            "Generosity with praise and knowledge costs you nothing.",
            "সূর্য আলো বিলিয়ে কখনো নিঃস্ব হয় না।",
            "Give specific, sincere praise to a student who rarely receives any.",
        ),
        Metaphor(
            "Be the anchor, not the sail",
            "Stay grounded while circumstances blow around you.",
            "পাল নয়, নোঙর হও — বাতাস যেদিকেই বয়ে যাক, তুমি অটল।",
            "Choose one spot at the front as your home base and return to it for every important moment.",
        ),
        Metaphor(
            "Silence is a full room",
            "Silence isn't empty. It is full of thinking.",
            "নীরবতা শূন্য নয় — তা ভাবনায় ভরপুর।",
            "After your next question, let the silence last ten seconds. Don't rescue it.",
        ),
        Metaphor(
            "The bow is drawn before the arrow flies",
            "Preparation and stillness come before impact.",
            "তীর ছোড়ার আগে ধনুক টানতে হয়।",
            "Spend two minutes before class rehearsing your opening line out loud.",
        ),
        Metaphor(
            "Walk like the floor knows you",
            "Move through the room with ease and quiet ownership.",
            "এমনভাবে হাঁটো যেন মেঝে তোমাকে চেনে।",
            "Walk slowly to every corner of the room at least once during the lesson.",
        ),
        Metaphor(
            "One candle lights another",
            "Your enthusiasm kindles theirs, and your own flame loses nothing.",
            "এক প্রদীপ থেকে আরেক প্রদীপ জ্বলে, আলো কমে না।",
            "Tell the class one thing you genuinely love about today's topic.",
        ),
        Metaphor(
            "Water shapes stone by staying",
            "Consistency, not force, creates lasting change.",
            "জল পাথর ক্ষয় করে শক্তিতে নয়, লেগে থাকায়।",
            "Repeat yesterday's routines exactly: the same opening, the same signal for transitions.",
        ),
        Metaphor(
            "The quiet engine pulls the longest train",
            "Quiet, steady energy sustains the longest effort.",
            "নীরব ইঞ্জিনই সবচেয়ে লম্বা ট্রেন টানে।",
            "Run one whole activity using only gestures and a soft voice.",
        ),
        Metaphor(
            "The mirror smiles back",
            "Students mirror your mood. Give what you hope to get back.",
            "আয়নার সামনে হাসলে, আয়নাও হাসি ফেরত দেয়।",
            "Stand at the door and smile at every single student as they enter.",
        ),
        Metaphor(
            "Laughter is a door opening",
            "Shared laughter lowers defences and opens minds.",
            "হাসি একটি খোলা দরজা — মন সেই পথেই ঢোকে।",
            "Allow one moment of light humour today, even if it's laughing at your own small slip.",
        ),
        Metaphor(
            "The master says \"I don't know\"",
            "Admitting your limits builds trust and models real learning.",
            "সত্যিকারের গুরুই বলতে পারেন, \"আমি জানি না।\"",
            "If a question stumps you, say: \"Great question. Let's find out together.\"",
        ),
        Metaphor(
            "Your voice is a staircase",
            "Step your pitch and volume up and down to keep attention alive.",
            "কণ্ঠস্বর সিঁড়ির মতো — ওঠানামাতেই প্রাণ।",
            "Drop to a near-whisper for the single most important sentence of the lesson.",
        ),
        Metaphor(
            "Be a map, not a maze",
            "Show students where they are and where they are going.",
            "গোলকধাঁধা নয়, মানচিত্র হও — পথটা স্পষ্ট করে দাও।",
            "Write a three-step agenda on the board and tick each step off as you go.",
        ),
        Metaphor(
            "The eagle sees the whole field",
            "Scan the whole room. Awareness prevents most problems.",
            "ঈগল উপর থেকে পুরো মাঠটা দেখে।",
            "Every few minutes, pause and sweep your eyes across the whole room, back corners included.",
        ),
        Metaphor(
            "Iron sharpens iron",
            "Students sharpen each other. Design moments for peer learning.",
            "লোহা দিয়েই লোহায় শান দেওয়া হয়।",
            "Add one \"turn and talk\": pairs explain the idea to each other for sixty seconds.",
        ),
        Metaphor(
            "The last note stays in the ear",
            "How you end is what they remember.",
            "শেষ সুরটাই কানে বাজে অনেকক্ষণ।",
            "End class with one memorable sentence or question, not a rushed \"okay, that's it\".",
        ),
        Metaphor(
            "Roots grow before the tree is seen",
            "Invisible effort today becomes visible growth later.",
            "গাছ দেখা দেওয়ার আগেই শিকড় মাটির গভীরে যায়।",
            "Notice one small sign of progress in a struggling student, and tell them.",
        ),
    )

    val count: Int get() = all.size
}
