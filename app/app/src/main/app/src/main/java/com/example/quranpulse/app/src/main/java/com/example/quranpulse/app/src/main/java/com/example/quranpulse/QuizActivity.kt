package com.example.quranpulse

import android.os.Bundle
import android.widget.Button
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONArray

data class QuranQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int
)

class QuizActivity : AppCompatActivity() {

    private lateinit var questions: List<QuranQuestion>
    private var currentIndex = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_quiz)

        // منع الخروج بزر الرجوع قبل إجابة صحيحة
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // تجاهل الرجوع حتى يتم الحل الصحيح
            }
        })

        questions = loadQuestionsFromAssets("questions.json").shuffled()

        val questionTv = findViewById<TextView>(R.id.questionTv)
        val feedbackTv = findViewById<TextView>(R.id.feedbackTv)
        val radioGroup = findViewById<RadioGroup>(R.id.optionsGroup)
        val submitBtn = findViewById<Button>(R.id.submitBtn)
        val optionButtons = listOf(
            findViewById<RadioButton>(R.id.opt0),
            findViewById<RadioButton>(R.id.opt1),
            findViewById<RadioButton>(R.id.opt2),
            findViewById<RadioButton>(R.id.opt3)
        )

        if (questions.isEmpty()) {
            questionTv.text = "لم يتم العثور على أسئلة في ملف questions.json"
            submitBtn.isEnabled = false
            return
        }

        fun loadQuestion(q: QuranQuestion) {
            questionTv.text = q.question
            feedbackTv.text = ""
            radioGroup.clearCheck()
            optionButtons.forEachIndexed { idx, button ->
                button.text = q.options.getOrElse(idx) { "" }
                button.isEnabled = idx < q.options.size
            }
        }

        loadQuestion(questions[currentIndex])

        submitBtn.setOnClickListener {
            val selectedId = radioGroup.checkedRadioButtonId
            if (selectedId == -1) {
                feedbackTv.text = "اختر إجابة أولاً"
                return@setOnClickListener
            }

            val selectedIndex = when (selectedId) {
                R.id.opt0 -> 0
                R.id.opt1 -> 1
                R.id.opt2 -> 2
                else -> 3
            }

            if (selectedIndex == questions[currentIndex].correctIndex) {
                finish() // إغلاق الاختبار والاستمرار في استخدام الهاتف
            } else {
                feedbackTv.text = "إجابة خاطئة، حاول مرة أخرى مع سؤال جديد"
                currentIndex = (currentIndex + 1) % questions.size
                if (currentIndex == 0) {
                    questions = questions.shuffled()
                }
                loadQuestion(questions[currentIndex])
            }
        }
    }

    private fun loadQuestionsFromAssets(fileName: String): List<QuranQuestion> {
        return try {
            val jsonString = assets.open(fileName)
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }

            val jsonArray = JSONArray(jsonString)
            val result = mutableListOf<QuranQuestion>()

            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.optJSONObject(i) ?: continue
                val questionText = obj.optString("question", "").trim()
                val optionsArray = obj.optJSONArray("options") ?: continue
                val correctIndex = obj.optInt("correctIndex", -1)

                val optionsList = mutableListOf<String>()
                for (j in 0 until optionsArray.length()) {
                    optionsList.add(optionsArray.optString(j, ""))
                }

                if (questionText.isNotEmpty() && optionsList.size >= 2 && correctIndex in optionsList.indices) {
                    result.add(
                        QuranQuestion(
                            question = questionText,
                            options = optionsList,
                            correctIndex = correctIndex
                        )
                    )
                }
            }
            result
        } catch (e: Exception) {
            emptyList()
        }
    }
}
