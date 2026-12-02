# Android article reader setup

## Build and install

Use JDK 17 and Android SDK Platform 36. Clone `davuses/read-to-me` and check out `article-reader`. On Windows, run `gradlew.bat :app:assembleDebug` from the repository root. On macOS or Linux, use `./gradlew :app:assembleDebug`. Set `JAVA_HOME` and `ANDROID_HOME` to those installations if needed.

The build produces `app/build/outputs/apk/debug/app-debug.apk`. Install it with `adb install -r app/build/outputs/apk/debug/app-debug.apk`. Android requires an existing copy of ReadToMe to have the same signing key for an in-place update. Enable the ReadToMe service in Android's Accessibility settings to display the floating button. No root is required for installation or operation.

## Voice and playback

- **Kokoro.** On the OnePlus 13, start with the official unquantized `kokoro-multi-lang-v1_1.tar.bz2` package. It rendered the tested Wikinews opening faster than the INT8 package on this phone. The unquantized download is about 365 MB. On Windows, run `tar -xjf kokoro-multi-lang-v1_1.tar.bz2` and copy the extracted folder into **Documents** on the phone. In **Voice & Audio**, choose **Kokoro**, then **Import model folder**. In Android’s folder picker, choose the phone’s internal storage, open **Documents**, and select the folder containing `model.onnx`, `voices.bin`, `tokens.txt` and the lexicons. This route passed on the OnePlus when the separate **Download** location did not expose a valid package. The smaller INT8 package uses `model.int8.onnx` and follows the same import steps. Choose a numeric speaker ID for the package. Kokoro 1.1 includes English voices at IDs 0, 1, and 2. [Kokoro model files and voice lists](https://k2-fsa.github.io/sherpa/onnx/tts/pretrained_models/kokoro.html)
- **ElevenLabs.** Save your key and select ElevenLabs in **Voice & Audio**. The settings accept an API base URL, custom voice ID, model ID, stability, and similarity. The default base is `https://api.elevenlabs.io/v1`. For a compatible HTTPS proxy, enter its base through the API version path. ReadToMe sends your key and selected article text to that endpoint.
- **OpenAI-compatible speech.** Enter the endpoint's API base URL, model ID, voice ID, and key if required. The app adds `/audio/speech` when you supply a base URL. It expects an MP3 response. HTTPS is required for remote endpoints and for requests with credentials. Keyless HTTP is available on `127.0.0.1` or `localhost` for a local server. For a server on your computer, `adb reverse tcp:PORT tcp:PORT` forwards the device's loopback port during a USB session.
- **Upcoming audio buffers.** Set this to 0–3 under **Voice & Audio**. For local Kokoro on the OnePlus 13, three buffers reduced later pauses in the tested Wikinews opening. A larger value lets the player request more audio ahead of time and can increase hosted provider usage when you skip ahead. Speech provider settings are captured at the start of playback.

Kokoro uses the selected package's pronunciation lexicon. It spells unfamiliar Latin-script words and acronyms aloud. For an unrecognized character without a usable spelling, it reads the Unicode code point. The captured article text stays intact.

### Self-hosted Kokoro

Kokoro-FastAPI exposes the speech route ReadToMe uses. In **OpenAI-compatible speech**, set the API base to your server's HTTPS URL ending in `/v1`, use model `kokoro`, select a voice such as `af_heart`, and save the server's bearer key. Leave voice instructions blank. Enable bearer authentication on the service and keep its raw HTTP port private behind HTTPS. Selected article text is sent to your server for synthesis. [Kokoro-FastAPI OpenAI integration](https://github.com/remsky/Kokoro-FastAPI/blob/master/docs/integrations/openai.md) · [Kokoro-FastAPI configuration](https://github.com/remsky/Kokoro-FastAPI#readme)

## Read an article

1. Open the article and tap the floating button, then choose **Extract article**.
2. Review the coverage label. In Chrome, an incomplete capture can offer **Fetch** for the visible public address. The fetch reads the publisher's public response directly. Pages that need the browser's login or rendered session can require a different extraction route.
3. Tap **Read article aloud** for a Complete preview or **Read available text aloud** to accept a Partial preview. The player floats above the source app. Use pause/resume, the speed control, or close to stop. Kokoro, ElevenLabs and OpenAI-compatible playback also support previous and next sentence.

Tested modes and known limitations are recorded in the project benchmark report. The OCR path currently covers Latin text on tested layouts and reports Partial. If text stays Partial on a public page, sharing its link to ReadToMe gives you the separate public URL preview route.

### OnePlus compatibility

| Source | Verified with the ordinary APK |
|---|---|
| Chrome | The floating preview’s explicit public Fetch recovered all 139 Wikinews reference paragraphs and verified the ending. Local Kokoro and all floating playback controls passed with Chrome in front. |
| Firefox | The floating preview recovered all 14 NASA reference paragraphs exactly and in order, including the ending, in 1.7 seconds in the latest test. Surrounding text and unverified scroll boundaries remain limitations of the Partial capture. The opt-in local Kokoro action passed in a separate run. The public link Share route achieved Complete on the NASA article in earlier testing. |
| Feeder | The native Reader’s NASA feed item yielded all 14 reference paragraphs with the final paragraph. The capture showed Partial because the app could not verify viewport continuity. Opt-in local playback and close kept Feeder in front. |
