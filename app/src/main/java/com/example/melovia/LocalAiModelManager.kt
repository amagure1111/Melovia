package xyz.amayadori.melovia

import android.content.Context
import android.net.Uri
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.Executors
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.SamplerConfig

object LocalAiModelManager {

    const val MODEL_FILE_NAME =
        "gemma3-1b-it-int4.litertlm"

    // AIエンジン専用の単一スレッド
    private val aiDispatcher =
        Executors.newSingleThreadExecutor()
            .asCoroutineDispatcher()

    private var engine: Engine? = null

    private var conversation: Conversation? = null

    // 選択したモデルをアプリ専用領域へコピー
    suspend fun copyModelToInternalStorage(
        context: Context,
        sourceUri: Uri
    ): File = withContext(Dispatchers.IO) {

        val destinationFile = File(
            context.filesDir,
            MODEL_FILE_NAME
        )

        val inputStream = context.contentResolver
            .openInputStream(sourceUri)
            ?: throw IllegalStateException(
                "モデルファイルを開けませんでした"
            )

        inputStream.use { input ->
            destinationFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }

        if (!destinationFile.exists() ||
            destinationFile.length() == 0L
        ) {
            throw IllegalStateException(
                "モデルファイルのコピーに失敗しました"
            )
        }

        destinationFile
    }

    // モデルファイルがコピー済みか確認
    fun hasCopiedModel(context: Context): Boolean {
        val file = File(
            context.filesDir,
            MODEL_FILE_NAME
        )

        return file.exists() && file.length() > 0L
    }

    // ローカルAIエンジンを初期化
    suspend fun initializeEngine(
        context: Context
    ) = withContext(aiDispatcher) {

        // 初期化済みなら再初期化しない
        if (engine != null) {
            return@withContext
        }

        val modelFile = File(
            context.filesDir,
            MODEL_FILE_NAME
        )

        if (!modelFile.exists() ||
            modelFile.length() == 0L
        ) {
            throw IllegalStateException(
                "モデルファイルがありません。先にモデルを選択してください"
            )
        }

        val config = EngineConfig(
            modelPath = modelFile.absolutePath,
            backend = Backend.CPU(),
            cacheDir = context.cacheDir.absolutePath
        )

        val newEngine = Engine(config)

        // 初期化に成功してから保持する
        // 初期化に失敗したエンジンはここでcloseしない
        newEngine.initialize()

        engine = newEngine
    }

    // 日本語の指示をAIに送り、返答を受け取る
    suspend fun askAi(prompt: String): String =
        withContext(aiDispatcher) {
            val activeEngine = engine
                ?: throw IllegalStateException(
                    "先にAIエンジンを初期化してください"
                )

            // 前回の会話を終了する
            conversation?.close()
            conversation = null

            // AIの役割と文章生成の設定を指定する
            val activeConversation =
                activeEngine.createConversation(
                    com.google.ai.edge.litertlm.ConversationConfig(
                        systemInstruction = Contents.of(
                            """
    あなたは、ユーザーの希望を理解し、
    その希望に合う音楽を提案する日本語アシスタントです。

    次のルールに従ってください。

    1. 最初に、ユーザーの希望に直接答えてください。
       長い挨拶や、依頼内容の言い直しは不要です。

    2. 音楽の特徴は、重要なものを最大3点まで説明してください。
       似ている特徴はまとめ、同じ内容を繰り返さないでください。

    3. 説明には自然で分かりやすい日本語を使ってください。
       音楽と関係のない言葉を混ぜないでください。
       意味が曖昧な表現や、不自然な言い換えは避けてください。

    4. 楽曲例を挙げる場合は、希望に合う実在の曲を
       最大2曲まで紹介してください。
       曲名やアーティスト名に確信がない場合は、
       推測で作らず、音楽の特徴だけを説明してください。

    5. 一つの特徴について説明したら、次の特徴に進んでください。
       同じジャンルや理由を別の表現で繰り返さないでください。

    6. 回答は短く、内容がまとまったところで終了してください。
       最後に新しい話題を追加したり、
       説明を引き延ばしたりしないでください。
    """.trimIndent()
                        ),
                        samplerConfig = SamplerConfig(
                            topK = 10,
                            topP = 0.95,
                            temperature = 0.4
                        ),
                        maxOutputToken = 256
                    )
                )

            conversation = activeConversation

            try {
                buildString {
                    activeConversation
                        .sendMessageAsync(prompt)
                        .collect { message ->
                            append(message.toString())
                        }
                }
            } finally {
                // 今回の会話を終了する
                activeConversation.close()
                conversation = null
            }
        }

    suspend fun askAiStructured(prompt: String): String =
        withContext(aiDispatcher) {
            val activeEngine = engine
                ?: throw IllegalStateException(
                    "先にAIエンジンを初期化してください"
                )

            // 前回の会話を終了する
            conversation?.close()
            conversation = null

            // JSON形式の回答を有効にした会話を作成する
            val activeConversation =
                activeEngine.createConversation(
                    com.google.ai.edge.litertlm.ConversationConfig(
                        enableResponseFormat = true,
                        maxOutputToken = 1024
                    )
                )

            conversation = activeConversation

            // AIの回答に必要な項目と形式を定義する
            val schema = """
{
  "type": "object",
  "properties": {
    "activity": {
      "type": "string",
      "enum": ["活動的", "落ち着いた", "指定なし"]
    },
    "tempo": {
      "type": "string",
      "enum": ["速め", "遅め", "指定なし"]
    },
    "purpose": {
      "type": "string",
      "enum": [
        "読書・集中",
        "ランニング・運動",
        "リラックス・休息",
        "気分を高める",
        "作業・勉強",
        "指定なし"
      ]
    }
  },
  "required": [
    "activity",
    "tempo",
    "purpose"
  ],
  "additionalProperties": false
}
""".trimIndent()

            buildString {
                activeConversation
                    .sendMessageAsync(
                        prompt,
                        responseFormat =
                            com.google.ai.edge.litertlm.ResponseFormat.json(
                                schema
                            )
                    )
                    .collect { message ->
                        append(message.toString())
                    }
            }
        }
    // ライブラリ選曲専用のAI処理
    suspend fun askAiSongSelection(
        prompt: String
    ): String = withContext(aiDispatcher) {
        val activeEngine = engine
            ?: throw IllegalStateException(
                "先にAIエンジンを初期化してください"
            )

        // 前回の会話を終了する
        conversation?.close()
        conversation = null

        // 曲IDを最大3個まで返すための出力形式
        val schema = """
    {
      "type": "object",
      "properties": {
        "songEvaluations": {
          "type": "array",
          "items": {
            "type": "object",
            "properties": {
              "songId": {
                "type": "string"
              },
              "score": {
                "type": "integer",
                "minimum": 0,
                "maximum": 100
              }
            },
            "required": ["songId", "score"],
            "additionalProperties": false
          },
          "maxItems": 20
        }
      },
      "required": ["songEvaluations"],
      "additionalProperties": false
    }
""".trimIndent()

        val activeConversation =
            activeEngine.createConversation(
                com.google.ai.edge.litertlm.ConversationConfig(
                    enableResponseFormat = true,
                    maxOutputToken = 100
                )
            )

        conversation = activeConversation

        try {
            buildString {
                activeConversation
                    .sendMessageAsync(
                        prompt,
                        responseFormat =
                            com.google.ai.edge.litertlm.ResponseFormat.json(
                                schema
                            )
                    )
                    .collect { message ->
                        append(message.toString())
                    }
            }
        } finally {
            // 今回の会話を終了する
            activeConversation.close()
            conversation = null
        }
    }

    // ユーザーの依頼からBPMの条件だけを判定する
    suspend fun askAiBpmCondition(
        request: String
    ): String = withContext(aiDispatcher) {
        val activeEngine = engine
            ?: throw IllegalStateException(
                "先にAIエンジンを初期化してください"
            )

        // 前回の会話を終了する
        conversation?.close()
        conversation = null

        // 回答を3種類に限定する
        val schema = """
            {
              "type": "object",
              "properties": {
                "bpmCondition": {
                  "type": "string",
                  "enum": ["速め", "遅め", "指定なし"]
                }
              },
              "required": ["bpmCondition"],
              "additionalProperties": false
            }
        """.trimIndent()

        val activeConversation =
            activeEngine.createConversation(
                com.google.ai.edge.litertlm.ConversationConfig(
                    enableResponseFormat = true,
                    maxOutputToken = 64
                )
            )

        conversation = activeConversation

        try {
            val prompt = """
                あなたは音楽選曲の条件を判定するAIです。

                ユーザーの依頼文から、
                希望する音楽のテンポだけを判定してください。

                判定ルール：
                - 速いテンポの曲が適している場合は「速め」
                - 遅いテンポの曲が適している場合は「遅め」
                - テンポの希望がない、または判断できない場合は「指定なし」
                - 活動性や音量など、テンポ以外の条件は判定しない
                - ランニングなど、速いテンポが適していると考えられる
                  状況では「速め」と判定する
                - 読書やリラックスなど、遅いテンポが適していると
                  考えられる状況では「遅め」と判定する
                - ユーザーがテンポを明確に指定している場合は、
                  その指定を優先する

                ユーザーの依頼：
                $request
            """.trimIndent()

            buildString {
                activeConversation
                    .sendMessageAsync(
                        prompt,
                        responseFormat =
                            com.google.ai.edge.litertlm.ResponseFormat.json(
                                schema
                            )
                    )
                    .collect { message ->
                        append(message.toString())
                    }
            }
        } finally {
            activeConversation.close()
            conversation = null
        }
    }

    // ユーザーの依頼から音量変化の条件だけを判定する
    suspend fun askAiVolumeVariationCondition(
        request: String
    ): String = withContext(aiDispatcher) {
        // 音量変化を指定しない表現はアプリ側で確定する
        val normalizedRequest = request
            .replace(" ", "")
            .replace("　", "")

        val noVolumeVariationPreferencePhrases = listOf(
            "音量変化にこだわらず",
            "音量変化にこだわらない",
            "音量変化は問わない",
            "音量の変化は問わない",
            "音量変化は気にしない",
            "音量変化は指定しない",
            "音量変化の希望はない",
            "音量変化はどちらでも",
            "音量変化は指定なし",
            "音の変化にこだわらない",
            "音量の変化にこだわらない"
        )

        if (noVolumeVariationPreferencePhrases.any { phrase ->
                normalizedRequest.contains(phrase)
            }
        ) {
            return@withContext org.json.JSONObject()
                .put(
                    "volumeVariationCondition",
                    "指定なし"
                )
                .toString()
        }
        val activeEngine = engine
            ?: throw IllegalStateException(
                "先にAIエンジンを初期化してください"
            )

        // 前回の会話を終了する
        conversation?.close()
        conversation = null

        // 回答を3種類に限定する
        val schema = """
            {
              "type": "object",
              "properties": {
                "volumeVariationCondition": {
                  "type": "string",
                  "enum": ["大きめ", "小さめ", "指定なし"]
                }
              },
              "required": ["volumeVariationCondition"],
              "additionalProperties": false
            }
        """.trimIndent()

        val activeConversation =
            activeEngine.createConversation(
                com.google.ai.edge.litertlm.ConversationConfig(
                    enableResponseFormat = true,
                    maxOutputToken = 64
                )
            )

        conversation = activeConversation

        try {
            val prompt = """
あなたは、ユーザーの希望や状況に合う音楽を選ぶために、
曲中の音量変化の程度を判断するアシスタントです。

ユーザーの依頼文から、次の3つのいずれかを選んでください。

「大きめ」：
曲の中で音量が大きくなったり小さくなったりする変化が
比較的大きい音楽が適している場合。
盛り上がりや強弱の変化がある音楽を選ぶことが自然な場合も含みます。

「小さめ」：
曲の中で音量が比較的一定している音楽が適している場合。
落ち着いて集中する、読書する、静かに過ごすなど、
音楽の変化が少ないほうが目的に合いやすい状況も含みます。

「指定なし」：
依頼文に音量変化についての希望がなく、
状況や目的からも大きめ・小さめのどちらが適切かを
十分に推測できない場合。

【判断手順】
1. 音量変化について明確な希望があれば、その希望を最優先する。
   例：「音量が一定した曲」なら「小さめ」。
   例：「曲の展開が激しい曲」なら「大きめ」。

2. 明確な希望がなくても、状況や目的から一般的に合う音楽の
   傾向を推測できる場合は、その傾向に基づいて判断する。
   例：「集中して作業したい」なら「小さめ」。
   例：「ランニング中に聴きたい」なら「大きめ」。
   例：「テンションを上げたい」なら「大きめ」。
   例：「迫力のある曲を聴きたい」なら「大きめ」。

3. 「気分転換したい」のように複数の解釈が自然な依頼では、
   必ずしも「小さめ」に限定しない。
   活動的な気分転換が自然なら「大きめ」を選び、
   音量変化について推測する根拠が乏しければ「指定なし」を選ぶ。

4. 「明るい」「軽やか」などの表現は、音の明るさや雰囲気を
   示すものであり、それだけで音量変化の大小を決めない。
   ほかに判断材料がなければ「指定なし」とする。

5. 平均音量の大小と、曲中の音量変化を混同しない。
   音が大きい曲だからといって、音量変化も大きいとは限らない。

6. ユーザーの依頼にない希望を勝手に付け加えない。
   ただし、状況から一般的な音楽の傾向を推測することは行う。

出力は次の形式のJSONだけにしてください。
{"volumeVariationCondition":"大きめ"}
{"volumeVariationCondition":"小さめ"}
{"volumeVariationCondition":"指定なし"}

ユーザーの依頼：
$request
""".trimIndent()

            buildString {
                activeConversation
                    .sendMessageAsync(
                        prompt,
                        responseFormat =
                            com.google.ai.edge.litertlm.ResponseFormat.json(
                                schema
                            )
                    )
                    .collect { message ->
                        append(message.toString())
                    }
            }
        } finally {
            activeConversation.close()
            conversation = null
        }
    }

    suspend fun askAiAverageVolumeCondition(
        request: String
    ): String = withContext(aiDispatcher) {

        // 平均音量を指定しない表現はアプリ側で確定する
        val normalizedRequest = request
            .replace(" ", "")
            .replace("　", "")

        val noVolumePreferencePhrases = listOf(
            "音量にこだわらず",
            "音量にこだわらない",
            "音量は問わない",
            "音量を問わない",
            "音量は気にしない",
            "音量の大小は問わない",
            "音量の大小にこだわらない",
            "音量は指定しない",
            "音量の希望はない",
            "音量に希望はない",
            "音量はどちらでも",
            "音量は指定なし",
            "平均音量にこだわらない",
            "平均音量は問わない",
            "平均音量は気にしない"
        )

        if (noVolumePreferencePhrases.any { phrase ->
                normalizedRequest.contains(phrase)
            }
        ) {
            return@withContext org.json.JSONObject()
                .put("averageVolumeCondition", "指定なし")
                .toString()
        }

        val activeEngine = engine
            ?: throw IllegalStateException(
                "先にAIエンジンを初期化してください"
            )

        // 前回の会話を終了する
        conversation?.close()
        conversation = null

        val activeConversation =
            activeEngine.createConversation(
                com.google.ai.edge.litertlm.ConversationConfig(
                    maxOutputToken = 32
                )
            )

        conversation = activeConversation

        try {
            val prompt = """
あなたは、ユーザーの希望や状況に合う音楽を選ぶアシスタントです。

依頼文から、曲全体の平均音量について
次の3つのいずれかを選んでください。

「大きめ」：
曲全体として音量が比較的大きい音楽が適している場合。

「小さめ」：
曲全体として音量が比較的小さい音楽が適している場合。

「指定なし」：
依頼文から平均音量の希望や状況に合う傾向を
十分に推測できない場合。

【判断ルール】
1. 平均音量について明確な希望があれば、最優先する。
   例：「音量が大きめの曲」なら「大きめ」。
   例：「小さな音量で静かに聴きたい」なら「小さめ」。

2. 明確な希望がなくても、状況や目的から
   一般的に合う傾向を推測できる場合は判断する。

3. 集中、読書、休息、静かに過ごす状況では
   「小さめ」を候補にする。

4. ランニングやトレーニングなど、活動的な状況では
   「大きめ」を候補にする。ただし、状況だけで判断する根拠が
   十分でなければ「指定なし」でもよい。

5. 「迫力のある曲」「テンションを上げたい」などの表現は、
   平均音量が大きいことと必ずしも同じではない。
   依頼全体から平均音量について推測できるか判断する。

6. 「明るい」「暗い」「音量変化が大きい」などの特徴を、
   平均音量と混同しない。

7. 音量の希望が書かれていないという理由だけで
   必ず「指定なし」にする必要はない。
   一方で、根拠が乏しい場合に無理に決める必要もない。

回答は説明や補足を付けず、次の形式のJSONだけにしてください。
{"averageVolumeCondition":"大きめ"}
または
{"averageVolumeCondition":"小さめ"}
または
{"averageVolumeCondition":"指定なし"}

ユーザーの依頼：
$request
""".trimIndent()

            val rawResult = buildString {
                activeConversation
                    .sendMessageAsync(prompt)
                    .collect { message ->
                        append(message.toString())
                    }
            }.trim()

            val condition = when {
                rawResult.contains("指定なし") -> "指定なし"
                rawResult.contains("大きめ") -> "大きめ"
                rawResult.contains("小さめ") -> "小さめ"
                else -> "指定なし"
            }

            org.json.JSONObject()
                .put("averageVolumeCondition", condition)
                .toString()

        } finally {
            activeConversation.close()
            conversation = null
        }
    }

    // ユーザーの依頼から音の明るさの条件だけを判定する
    suspend fun askAiBrightnessCondition(
        request: String
    ): String = withContext(aiDispatcher) {

        // 明るさを指定しない表現は、AIに質問せずアプリ側で確定する
        val normalizedRequest = request
            .replace(" ", "")
            .replace("　", "")

        val noBrightnessPreferencePhrases = listOf(
            "明るさにこだわらず",
            "明るさにこだわらない",
            "明るさは問わない",
            "明るさを問わない",
            "明るさは指定しない",
            "明るさの希望はない",
            "明るさに希望はない",
            "明るさは気にしない",
            "明るさはどちらでも",
            "明るさは指定なし",
            "明るさの指定なし",
            "音の明るさにこだわらず",
            "音の明るさは問わない",
            "音の明るさは気にしない"
        )

        if (noBrightnessPreferencePhrases.any { phrase ->
                normalizedRequest.contains(phrase)
            }
        ) {
            return@withContext org.json.JSONObject()
                .put("brightnessCondition", "指定なし")
                .toString()
        }
        val activeEngine = engine
            ?: throw IllegalStateException(
                "先にAIエンジンを初期化してください"
            )

        // 前回の会話を終了する
        conversation?.close()
        conversation = null

        // JSON形式を強制せず、通常の文章生成で判定する
        val activeConversation =
            activeEngine.createConversation(
                com.google.ai.edge.litertlm.ConversationConfig(
                    maxOutputToken = 32
                )
            )

        conversation = activeConversation

        try {
            val prompt = """
あなたは、ユーザーの希望や状況に合う音楽を選ぶアシスタントです。

ユーザーの依頼文を読み、音楽の音響的な明るさについて
次の3つから最も適切なものを選んでください。

「明るめ」：
高音域の成分が比較的豊かで、音響的に明るい傾向の音楽が
適していると考えられる場合。

「暗め」：
高音域の成分が比較的控えめで、音響的に暗い傾向の音楽が
適していると考えられる場合。

「指定なし」：
依頼文から明るさの希望や状況に合う傾向を十分に推測できず、
どちらを選ぶ根拠も乏しい場合。

【判断ルール】
1. 明るさについて明確な希望があれば、その希望を最優先する。
   例：「明るい曲を聴きたい」なら「明るめ」。
   例：「暗く落ち着いた曲を聴きたい」なら「暗め」。

2. 明るさの希望が明示されていなくても、状況や目的から
   一般的に適した音楽の傾向を推測できる場合は判断する。
   例：「静かに読書したい」なら「暗め」を候補にする。
   例：「気分を明るくしたい」なら「明るめ」。

3. 「ランニング中に聴きたい」のように、活動的な状況では
   「明るめ」を候補にする。ただし、明るさと活動性は別の特徴なので、
   依頼文全体から判断する。

4. 「集中して作業したい」など、明るさの方向を十分に判断できない
   依頼では「指定なし」を選んでもよい。
   依頼文に明るさが書かれていないという理由だけで、
   必ず「指定なし」にする必要はない。

5. 「音量が大きい」「音量が一定している」などの希望から、
   明るさを直接決めない。
   平均音量や曲中の音量変化と、音の明るさを混同しない。

6. ユーザーが「明るさは問わない」「明るさにこだわらない」
   などと明示した場合は「指定なし」とする。

回答は説明や補足を付けず、次の形式のJSONだけにしてください。
{"brightnessCondition":"明るめ"}
または
{"brightnessCondition":"暗め"}
または
{"brightnessCondition":"指定なし"}

ユーザーの依頼：
$request
""".trimIndent()

            val rawResult = buildString {
                activeConversation
                    .sendMessageAsync(prompt)
                    .collect { message ->
                        append(message.toString())
                    }
            }.trim()

            // AIの回答を確認し、JSON形式に整える
            val condition = when {
                rawResult.contains("指定なし") -> "指定なし"
                rawResult.contains("明るめ") -> "明るめ"
                rawResult.contains("暗め") -> "暗め"
                else -> throw IllegalStateException(
                    "AIの回答を判定できませんでした：$rawResult"
                )
            }

            org.json.JSONObject()
                .put("brightnessCondition", condition)
                .toString()

        } finally {
            activeConversation.close()
            conversation = null
        }
    }


    // ユーザーの抽象的な依頼から、合いそうな曲の雰囲気を複数推定する
    suspend fun askAiMoodCandidates(
        request: String
    ): String = withContext(aiDispatcher) {

        val activeEngine = engine
            ?: throw IllegalStateException(
                "先にAIエンジンを初期化してください"
            )

        // 前回の会話を終了する
        conversation?.close()
        conversation = null

        // 返答できる雰囲気の候補を定義する
        val schema = """
            {
              "type": "object",
              "properties": {
                "moods": {
                  "type": "array",
                  "items": {
                    "type": "string",
                    "enum": [
                      "活動的",
                      "落ち着いた",
                      "軽快・爽やか",
                      "力強い・ダイナミック",
                      "穏やか・安定",
                      "深みのある・ダーク",
                      "ドラマチック",
                      "温かい・柔らかい",
                      "軽やか・遊び心がある",
                      "一定・淡々"
                    ]
                  },
                  "maxItems": 4
                }
              },
              "required": ["moods"],
              "additionalProperties": false
            }
        """.trimIndent()

        val activeConversation =
            activeEngine.createConversation(
                com.google.ai.edge.litertlm.ConversationConfig(
                    enableResponseFormat = true,
                    maxOutputToken = 128
                )
            )

        conversation = activeConversation

        try {
            val prompt = """
    あなたは、ユーザーの抽象的な希望や気分を理解し、
    その人が求めている音楽体験に合う雰囲気を推定するAIです。

    ユーザーの依頼文を読み、次の10種類から
    適切な雰囲気を選んでください。

    【選択できる雰囲気】
    - 活動的
    - 落ち着いた
    - 軽快・爽やか
    - 力強い・ダイナミック
    - 穏やか・安定
    - 深みのある・ダーク
    - ドラマチック
    - 温かい・柔らかい
    - 軽やか・遊び心がある
    - 一定・淡々

    【判断方針】

    1. 依頼文に書かれた単語を機械的に対応させるのではなく、
       依頼全体から、ユーザーがどのような気分になりたいのか、
       どのような時間を過ごしたいのか、
       音楽に何を期待しているのかを考えてください。

    2. 希望が抽象的・間接的に表現されている場合も、
       その背景にある目的や感情を推測してください。
       具体的な音楽の特徴が明記されていなくても構いません。

    3. 現在の気分と、音楽を聴くことで得たい気分が
       必ずしも同じとは限らないことに注意してください。
       気分を変えたいという依頼では、
       現状をそのまま表す雰囲気だけでなく、
       望んでいる気分の変化に合う雰囲気も考えてください。

    4. 行動や状況だけで判断を終えず、
       その状況で音楽に何を求めているのかを考えてください。
       同じ行動でも、求める音楽体験が異なる場合があります。

    5. 選ぶ雰囲気は、依頼との関連性が強いものを優先してください。
       何となく当てはまりそうという理由だけで、
       一般的な雰囲気を追加しないでください。
       特に「穏やか・安定」「一定・淡々」などは、
       依頼に合う根拠がある場合に選んでください。

    6. まず最も重要な雰囲気を選び、
       ほかにも明確に関連するものがあれば追加してください。
       1～3個を基本とし、4個目は本当に必要な場合だけ選んでください。
       無理に複数選ぶ必要はありません。
       適切なものがなければ空の配列を返してください。

    7. 似た意味の雰囲気を重複して選ばないでください。
       また、依頼文から判断できない感情や目的を
       勝手に作り出さないでください。

    8. 選択する雰囲気は、ユーザーが直接指定した特徴とは限りません。
       依頼の意図を解釈した結果として、
       選曲に役立つ雰囲気を選んでください。

    説明文は付けず、指定されたJSON形式だけで回答してください。

    ユーザーの依頼：
    $request
""".trimIndent()

            buildString {
                activeConversation
                    .sendMessageAsync(
                        prompt,
                        responseFormat =
                            com.google.ai.edge.litertlm.ResponseFormat.json(
                                schema
                            )
                    )
                    .collect { message ->
                        append(message.toString())
                    }
            }
        } finally {
            activeConversation.close()
            conversation = null
        }
    }
}