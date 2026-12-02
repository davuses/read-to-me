# Browser article capture

The extension reads the active HTTP or HTTPS tab after you open it. Choose **Share to ReadToMe**, then choose **ReadToMe** in the browser's share sheet. If the popup cannot open the share sheet, it offers the same action from a button in the tab. The Android app opens a preview with the source, ordered blocks, and coverage. To listen, choose **Read article aloud**, or **Read available text aloud** to accept a Partial capture. The preview closes when playback starts so you can return to the article.

The extension uses `activeTab`, with no persistent site access. It shares plain text through the local share sheet and strips query strings and fragments from the reported URL. It reports Partial when it cannot verify the ending. Site-specific layouts and delayed content can prevent complete extraction.

Version 0.1.1 recognizes the archived article and terminal references on the tested English Wikinews layout. Its matching Android APK displays the archive ending in the preview. The frozen page and Android importer passed separate checks. The Firefox for Android share-sheet round trip still needs a live test.

For a public page in a browser without the extension, share the link to ReadToMe and choose **Preview extracted article**. This fetches the publisher's public HTML, so it cannot use your browser's signed-in session or execute the page's JavaScript.

## Test in Firefox for Android

1. Install the matching ReadToMe debug APK.
2. Use Mozilla's documented [temporary Android extension installation](https://www.extensionworkshop.com/documentation/develop/developing-extensions-for-firefox-for-android/) with `web-ext run --target firefox-android --firefox-apk org.mozilla.firefox` from this folder. The manifest requires Firefox for Android 142 or later.
3. Open a public article and run the extension. Check the text and coverage in ReadToMe before running another capture.

This source folder can be checked with `web-ext lint`. A signed, persistent extension installation follows Mozilla's distribution process.
