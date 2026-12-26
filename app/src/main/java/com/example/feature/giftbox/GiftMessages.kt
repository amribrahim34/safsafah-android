package com.example.feature.giftbox

import com.example.core.AppLanguage

/** Who the gift is for, with the website's ready card messages (locales boxes.json). */
enum class Recipient(private val ar: String, private val en: String, private val messagesAr: List<String>, private val messagesEn: List<String>) {
    Mom(
        "مامتك", "Your mum",
        listOf(
            "لأحلى أم في الدنيا، ربنا يخليكي لينا وميحرمناش منك أبدًا.",
            "تعبتي عشاننا كتير، والنهارده دورك تدلعي نفسك. بحبك يا أمي.",
            "كل سنة وإنتي طيبة يا ست الكل، وكل سنة وإنتي منورة بيتنا.",
            "مهما جبتلك مش هوفيكي حقك. دي حاجة بسيطة من قلبي."
        ),
        listOf(
            "To the best mum in the world. May we have you with us always.",
            "You have done so much for us. Today it is your turn to be spoiled. I love you, Mum.",
            "Many happy returns to the queen of the house. You light up our home.",
            "Nothing I buy could repay you. This is a little something from my heart."
        )
    ),
    Wife(
        "مراتك", "Your wife",
        listOf(
            "شكرًا على كل حاجة بتعمليها، حتى اللي باخد بالي منها متأخر. بحبك.",
            "كل سنة وإنتي معايا، وكل سنة وبيتنا منور بيكي.",
            "النهارده يومك إنتي. ارتاحي ودلعي نفسك، وسيبي الباقي عليا.",
            "لو رجع بيا الزمن، هختارك إنتي تاني."
        ),
        listOf(
            "Thank you for everything you do, even the things I notice late. I love you.",
            "Another year with you, and our home is brighter for it.",
            "Today is yours. Rest, treat yourself and leave the rest to me.",
            "If I could go back in time, I would choose you again."
        )
    ),
    Fiancee(
        "خطيبتك", "Your fiancée",
        listOf(
            "كل يوم بيعدي بيقربني من بيتنا سوا. بحبك.",
            "مستني اليوم اللي نبدأ فيه حياتنا مع بعض. لحد ما ييجي، دي حاجة بسيطة ليكي.",
            "كل سنة وإنتي طيبة، والسنة الجاية وإحنا في بيتنا إن شاء الله.",
            "أحلى قرار أخدته في حياتي هو إنتي."
        ),
        listOf(
            "Every day that passes brings me closer to our home together. I love you.",
            "I am waiting for the day we start our life together. Until then, a little something for you.",
            "Happy birthday. By the next one, we will be in our own home.",
            "The best decision I ever made is you."
        )
    ),
    Girlfriend(
        "حبيبتك", "Your girlfriend",
        listOf(
            "كل سنة وإنتي طيبة، وكل سنة وإنتي منورة حياتي.",
            "حاجة بسيطة عشان تفتكري إنك دايمًا على بالي.",
            "الأيام معاكي ليها طعم تاني. بحبك.",
            "إنتي حلوة من غير أي حاجة، دي بس عشان تدلعي نفسك."
        ),
        listOf(
            "Happy birthday, and thank you for lighting up my life.",
            "A little something so you know you are always on my mind.",
            "Days with you taste different. I love you.",
            "You are lovely without any of this. It is only so you can treat yourself."
        )
    ),
    Friend(
        "صاحبتك", "Your friend",
        listOf(
            "كل سنة وإنتي أحلى صاحبة في الدنيا.",
            "عشان وقفتي جنبي كتير، ودايمًا موجودة. تستاهلي كل خير.",
            "خدي بريك من الدنيا ودلعي نفسك شوية، تستاهلي.",
            "مبروك يا قمر! عقبال كل حاجة حلوة بتتمنيها."
        ),
        listOf(
            "Happy birthday to the best friend in the world.",
            "You have stood by me so often and you are always there. You deserve every good thing.",
            "Take a break from it all and treat yourself. You have earned it.",
            "Congratulations, lovely! Here is to every good thing you are wishing for."
        )
    );

    val label: String get() = AppLanguage.text(ar, en)
    val messages: List<String> get() = if (AppLanguage.isArabic) messagesAr else messagesEn
}
