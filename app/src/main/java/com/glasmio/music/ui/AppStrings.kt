package com.glasmio.music.ui

import androidx.compose.runtime.staticCompositionLocalOf
import com.glasmio.music.data.AppLanguage
import com.glasmio.music.data.AppSettings
import com.glasmio.music.data.LayoutOverride
import java.util.Locale

/** All user-facing copy. Arabic and English share one typed contract. */
class AppStrings(val arabic: Boolean, private val overrides: Map<String, String> = emptyMap()) {

    private fun t(ar: String, en: String): String = if (arabic) ar else en

    val appName = "Glasmio Music"
    val home = t("الرئيسية", "Home")
    val library = t("المكتبة", "Library")
    val playlists = t("القوائم", "Playlists")
    val playlistsTitle = t("قوائم التشغيل", "Playlists")
    val favorites = t("المفضلة", "Favorites")
    val settings = t("الإعدادات", "Settings")
    val search = t("بحث", "Search")
    val nowPlaying = t("قيد التشغيل", "Now Playing")
    val close = t("إغلاق", "Close")
    val back = t("رجوع", "Back")
    val cancel = t("إلغاء", "Cancel")
    val done = t("تم", "Done")
    val save = t("حفظ", "Save")
    val delete = t("حذف", "Delete")
    val rename = t("إعادة تسمية", "Rename")
    val create = t("إنشاء", "Create")
    val play = t("تشغيل", "Play")
    val pause = t("إيقاف مؤقت", "Pause")
    val next = t("التالي", "Next")
    val previous = t("السابق", "Previous")
    val shuffle = t("عشوائي", "Shuffle")
    val repeat = t("تكرار", "Repeat")
    val repeatAll = t("تكرار الكل", "Repeat all")
    val repeatOne = t("تكرار أغنية واحدة", "Repeat one")
    val repeatOff = t("إيقاف التكرار", "Repeat off")
    val favorite = t("إضافة إلى المفضلة", "Add to favorites")
    val unfavorite = t("إزالة من المفضلة", "Remove from favorites")
    val more = t("خيارات", "More")
    val queue = t("قائمة الانتظار", "Queue")
    val upNext = t("التالي", "Up next")
    val queueEmpty = t("قائمة الانتظار فارغة", "Queue is empty")
    val queueEmptyHint = t("شغّل أغنية أو أضف أغاني إلى قائمة الانتظار.", "Play a song or add songs to the queue.")
    val remove = t("إزالة", "Remove")
    val unknownArtist = t("فنان غير معروف", "Unknown Artist")
    val unknownAlbum = t("ألبوم غير معروف", "Unknown Album")
    val unknownGenre = t("نوع غير معروف", "Unknown Genre")
    val rootFolder = t("المجلد الرئيسي", "Root folder")

    fun songs(count: Int): String = when {
        !arabic -> if (count == 1) "1 song" else "$count songs"
        count == 1 -> "أغنية واحدة"
        count == 2 -> "أغنيتان"
        count in 3..10 -> "$count أغانٍ"
        else -> "$count أغنية"
    }

    fun playlistsCount(count: Int): String = if (arabic) {
        if (count == 1) "قائمة واحدة" else "$count قوائم"
    } else {
        if (count == 1) "1 playlist" else "$count playlists"
    }

    // Home
    val greetingMorning = t("صباح الخير", "Good morning")
    val greetingAfternoon = t("مساء الخير", "Good afternoon")
    val greetingEvening = t("مساء الخير", "Good evening")
    val homeTagline = overrides[if (arabic) "home_tagline_ar" else "home_tagline"]
        ?: t("موسيقاك المحلية، بتصميم زجاجي سائل.", "Your local music, in Liquid Glass.")
    val recentlyPlayed = t("شُغّلت مؤخراً", "Recently Played")
    val recentlyAdded = t("أُضيفت مؤخراً", "Recently Added")
    val mostPlayed = t("الأكثر تشغيلاً", "Most Played")
    val albums = t("الألبومات", "Albums")
    val artists = t("الفنانون", "Artists")
    val madeForYou = t("مقترحة لك", "Suggested for You")
    val madeForYouHint = t("من مكتبتك المحلية", "From your local library")
    val nothingPlayedYet = t("لم تُشغّل أي أغنية بعد.", "No songs played yet.")
    val nothingPlayedHint = t("ابدأ التشغيل لتظهر هنا.", "Start playing to see them here.")
    val noMoreSongs = t("لا توجد أغاني أخرى.", "No more songs.")
    val noSuggestions = t("ستظهر الاقتراحات بعد إضافة أغانٍ أكثر.", "Suggestions appear when more songs are available.")

    // Library
    val allSongs = t("كل الأغاني", "All Songs")
    val folders = t("المجلدات", "Folders")
    val genres = t("الأنواع", "Genres")
    val sortBy = t("الترتيب", "Sort")
    val sortName = t("الاسم", "Name")
    val sortArtist = t("الفنان", "Artist")
    val sortDuration = t("المدة", "Duration")
    val sortDateAdded = t("تاريخ الإضافة", "Date added")
    val ascending = t("تصاعدي", "Ascending")
    val descending = t("تنازلي", "Descending")
    val gridView = t("عرض شبكي", "Grid view")
    val listView = t("عرض قائمة", "List view")
    val clearFilter = t("مسح التصفية", "Clear filter")
    val albumFilter = t("ألبوم", "Album")
    val artistFilter = t("فنان", "Artist")
    val folderFilter = t("مجلد", "Folder")
    val genreFilter = t("نوع", "Genre")
    val searchLibrary = t("ابحث في المكتبة", "Search library")
    val noResultsInFilter = t("لا توجد نتائج", "No results")

    // Search
    val searchPlaceholder = t("الأغاني والفنانون والألبومات والمجلدات", "Songs, artists, albums, playlists and folders")
    val searchStartTitle = t("ابحث في مكتبتك", "Search your library")
    val searchStartHint = t("اكتب اسم أغنية أو فنان أو ألبوم أو قائمة تشغيل أو مجلد.", "Type a song, artist, album, playlist or folder name.")
    val searchNoResults = t("لا توجد نتائج", "No Results")
    val searchNoResultsHint = t("جرّب كلمة بحث أخرى.", "Try another search.")
    val searchSongs = t("الأغاني", "Songs")
    val searchArtists = t("الفنانون", "Artists")
    val searchAlbums = t("الألبومات", "Albums")
    val searchPlaylists = t("قوائم التشغيل", "Playlists")
    val searchFolders = t("المجلدات", "Folders")

    // Playlists
    val newPlaylist = t("قائمة تشغيل جديدة", "New Playlist")
    val playlistName = t("اسم قائمة التشغيل", "Playlist name")
    val renamePlaylist = t("إعادة تسمية قائمة التشغيل", "Rename Playlist")
    val deletePlaylist = t("حذف قائمة التشغيل", "Delete Playlist")
    val deletePlaylistQuestion = t("هل تريد حذف قائمة التشغيل هذه؟", "Delete this playlist?")
    val deletePlaylistBody = t("لا يمكن التراجع عن هذا الإجراء. ستبقى الأغاني في مكتبتك.", "This cannot be undone. Your songs stay in your library.")
    val noPlaylists = t("لا توجد قوائم تشغيل", "No Playlists")
    val noPlaylistsHint = t("أنشئ قائمة تشغيل واجمع أغانيك المفضلة.", "Create a playlist and collect your favorite songs.")
    val playlistEmpty = t("قائمة التشغيل فارغة", "Playlist is Empty")
    val playlistEmptyHint = t("أضف أغاني من المكتبة باستخدام زر الخيارات.", "Add songs from your library with the options button.")
    val playAll = t("تشغيل الكل", "Play All")
    val addToPlaylist = t("إضافة إلى قائمة تشغيل", "Add to Playlist")
    val addedToPlaylist = t("أُضيفت إلى قائمة التشغيل", "Added to playlist")
    val alreadyInPlaylist = t("الأغنية موجودة في قائمة التشغيل", "Already in this playlist")
    val playNext = t("تشغيل التالي", "Play Next")
    val addToQueue = t("إضافة إلى قائمة الانتظار", "Add to Queue")
    val addedToQueue = t("أُضيفت إلى قائمة الانتظار", "Added to queue")
    val removeFromPlaylist = t("إزالة من قائمة التشغيل", "Remove from Playlist")
    val removeFromFavorites = t("إزالة من المفضلة", "Remove from Favorites")
    val reorder = t("إعادة الترتيب", "Reorder")
    val finishReorder = t("إنهاء الترتيب", "Finish reordering")
    val dragToReorder = t("اسحب المقبض لإعادة ترتيب الأغاني.", "Drag the handle to reorder songs.")
    val playlistCover = t("غلاف قائمة التشغيل", "Playlist cover")

    // Favorites
    val noFavorites = t("لا توجد أغاني مفضلة", "No Favorites")
    val noFavoritesHint = t("اضغط على القلب بجانب أي أغنية لإضافتها هنا.", "Tap the heart next to a song to add it here.")
    val favoritesPlayAll = t("تشغيل المفضلة", "Play Favorites")

    // Empty library and permission
    val noSongs = t("لم يتم العثور على موسيقى", "No Music Found")
    val noSongsHint = t("أضف ملفات صوتية إلى جهازك ثم أعد فحص المكتبة.", "Add audio files to your device, then scan your library again.")
    val permissionTitle = t("الوصول إلى الموسيقى", "Access Your Music")
    val permissionBody = t("يحتاج التطبيق إلى إذن قراءة الملفات الصوتية لعرض أغانيك المحلية وتشغيلها. لا يتم إرسال أي بيانات خارج الجهاز.", "The app needs permission to read audio files so it can show and play your local music. No data leaves your device.")
    val grantPermission = t("السماح بالوصول", "Allow Access")
    val rescan = t("إعادة فحص المكتبة", "Rescan Library")

    // Settings
    val appearance = t("المظهر", "Appearance")
    val theme = t("النمط", "Theme")
    val themeSystem = t("النظام", "System")
    val themeLight = t("فاتح", "Light")
    val themeDark = t("داكن", "Dark")
    val liquidGlass = t("تأثير الزجاج السائل", "Liquid Glass")
    val liquidGlassDesc = t("انكسار وشفافية زجاجية حقيقية. عند الإيقاف يبقى التمويه فقط.", "Optical refraction and glass transparency. Off keeps blur only.")
    val reduceTransparency = t("تقليل الشفافية", "Reduce Transparency")
    val reduceTransparencyDesc = t("خلفيات أكثر وضوحاً وأقل شفافية عند الحاجة.", "More opaque, readable surfaces when needed.")
    val adaptiveColor = t("ألوان متكيفة مع الخلفية", "Adaptive Appearance")
    val adaptiveColorDesc = t("تختار كل لوحة زجاجية نمطها الفاتح أو الداكن حسب الخلفية.", "Each glass surface resolves light or dark from its backdrop.")
    val glassDiffusion = t("كثافة الزجاج", "Glass Diffusion")
    val glassDiffusionDesc = t("من الصافي إلى الملوّن (قيمة المكتبة الأصلية 50%).", "From Clear to Tinted (library default is 50%).")
    val songDisplaySize = t("حجم عرض الأغاني", "Song Display Size")
    val songDisplaySizeDesc = t("يُطبَّق على قوائم الأغاني في الرئيسية والمكتبة.", "Applies to song lists on Home and Library.")
    val songDisplayStyle = t("نمط عرض الأغاني", "Song Display Style")
    val songDisplayStyleDesc = t("يُطبَّق على جميع قوائم الأغاني. اختر «تلقائي» لاتباع الإعداد عن بُعد.", "Applies to every song list. Pick Auto to follow Remote Config.")
    val styleAuto = t("تلقائي (حسب الإعداد عن بُعد)", "Auto (follow Remote Config)")
    val styleCompactList = t("قائمة مدمجة — بدون بطاقات", "Compact List — no cards")
    val styleCardList = t("قائمة بطاقات زجاجية", "Card List — glass cards")
    val styleGrid = t("شبكة", "Grid")
    val styleLargeList = t("قائمة واسعة", "Large List")
    val sizeSmall = t("صغير", "Small")
    val sizeMedium = t("متوسط", "Medium")
    val sizeLarge = t("كبير", "Large")
    val sizeSmallDesc = t("قائمة مدمجة", "Compact list")
    val sizeMediumDesc = t("قائمة مريحة", "Comfortable list")
    val sizeLargeDesc = t("شبكة بعمودين", "Two-column grid")
    val layout = t("التخطيط", "Layout")
    val separateNavItem = t("زر بحث منفصل", "Separate Search Button")
    val separateNavItemDesc = t("يعرض زر البحث كزر زجاجي مستقل عن شريط التنقل.", "Show Search as its own glass button beside the navigation bar.")
    val alwaysExpandNav = t("إبقاء شريط التنقل موسعاً", "Always Expand Navigation Bar")
    val alwaysExpandNavDesc = t("يمنع تصغير شريط التنقل أثناء التمرير.", "Keep the navigation bar expanded while scrolling.")
    val rightToLeft = t("اتجاه من اليمين إلى اليسار", "Right to Left")
    val rightToLeftDesc = t("يعكس تخطيط الواجهة والعناصر المنطقية.", "Mirror the interface layout and logical controls.")
    val language = t("اللغة", "Language")
    val languageSystem = t("لغة النظام", "System")
    val languageArabic = t("العربية", "العربية")
    val languageEnglish = t("English", "English")
    val playback = t("التشغيل", "Playback")
    val autoplayOnOpen = t("التشغيل التلقائي عند الفتح", "Autoplay on App Open")
    val autoplayOnOpenDesc = t("يستأنف آخر جلسة ويبدأ التشغيل عند فتح التطبيق.", "Resume the last session and start playing when the app opens.")
    val shuffleDefault = t("التشغيل العشوائي افتراضياً", "Shuffle by Default")
    val shuffleDefaultDesc = t("يبدأ كل تشغيل جديد لقائمة أغانٍ بترتيب عشوائي.", "Start each new queue in shuffle mode.")
    val repeatDefault = t("تكرار الكل افتراضياً", "Repeat All by Default")
    val repeatDefaultDesc = t("يكرر قائمة التشغيل تلقائياً عند بدء تشغيل جديدة.", "Repeat new queues when they reach the end.")
    val playbackSpeed = t("سرعة التشغيل", "Playback Speed")
    val playbackSpeedDesc = t("تُطبّق مباشرة على المشغل الحالي وتُحفظ للجلسات القادمة.", "Applies to the current player and is saved for future sessions.")
    val audio = t("الصوت", "Audio")
    val equalizer = t("موازن الصوت", "Equalizer")
    val equalizerDesc = t("مؤثر صوتي من النظام مرتبط بجلسة تشغيل المشغل.", "System audio effect bound to the player's audio session.")
    val preset = t("الإعداد المسبق", "Preset")
    val presetDefault = t("افتراضي الجهاز", "Device default")
    val bassBoost = t("تعزيز الباص", "Bass Boost")
    val bassBoostDesc = t("مؤثر BassBoost من النظام، إن دعمه الجهاز.", "System BassBoost effect when the device supports it.")
    val bassStrength = t("قوة تعزيز الباص", "Bass Strength")
    val audioUnavailable = t("غير مدعوم على هذا الجهاز.", "Not supported on this device.")
    val audioStartsOnPlayback = t("يتفعّل المؤثر بعد بدء التشغيل.", "Effects activate after playback starts.")
    val librarySection = t("المكتبة", "Library")
    val scanLibrary = t("إعادة فحص المكتبة", "Rescan Library")
    val scanLibraryDesc = t("يقرأ ملفات الصوت من الجهاز ويحدّث الفهرس.", "Read audio files from the device and refresh the index.")
    val scanning = t("جارٍ الفحص…", "Scanning…")
    val musicFolders = t("مجلدات الموسيقى", "Music Folders")
    val musicFoldersDesc = t("استبعد مجلدات من الفهرسة أو أعد تضمينها.", "Exclude folders from indexing or include them again.")
    val excludeFolderDesc = t("عند الاستبعاد تُزال أغاني المجلد من المكتبة.", "Excluded folders are removed from the library.")
    val noFolders = t("لم يُعثر على مجلدات.", "No folders found.")
    val excludedFolder = t("مستبعد", "Excluded")
    val includedFolder = t("مُفهرس", "Included")
    val indexing = t("فهرسة الأغاني", "Song Indexing")
    val minDuration = t("أقل مدة للأغنية", "Minimum Track Length")
    val minDurationDesc = t("تجاهل الملفات الصوتية الأقصر من المدة المحددة.", "Ignore audio files shorter than this length.")
    val durationAll = t("كل الأغاني", "All tracks")
    val duration15 = t("15 ثانية أو أكثر", "15 seconds or more")
    val duration30 = t("30 ثانية أو أكثر", "30 seconds or more")
    val duration60 = t("دقيقة أو أكثر", "1 minute or more")
    val other = t("أخرى", "Other")
    val sleepTimer = t("مؤقت النوم", "Sleep Timer")
    val sleepTimerDesc = t("إيقاف التشغيل تلقائياً بعد مدة أو بعد الأغنية الحالية.", "Stop playback after a delay or at the end of the current song.")
    val sleepOff = t("إيقاف المؤقت", "Turn Off Timer")
    val sleepEndOfTrack = t("بعد انتهاء الأغنية الحالية", "At End of Current Song")
    val sleepAfterMinutes = t("بعد %d دقيقة", "In %d minutes")
    val sleepActive = t("مؤقت النوم نشط", "Sleep timer active")
    val sleepEndOfTrackActive = t("سيتوقف التشغيل بعد الأغنية الحالية", "Playback stops at the end of this song")
    val appInfo = t("معلومات التطبيق", "About")
    val version = t("الإصدار", "Version")
    val aboutDesc = overrides[if (arabic) "about_description_ar" else "about_description"]
        ?: t("مشغل موسيقى محلي مبني بـ Kotlin وJetpack Compose ومكتبة Glasmio لواجهات Liquid Glass.", "A local music player built with Kotlin, Jetpack Compose and the Glasmio Liquid Glass UI library.")
    val uiLibrary = t("مكتبة الواجهة", "UI Library")
    val diagnostics = t("الأداء والتشخيص", "Performance & Diagnostics")
    val indexedTracks = t("الأغاني المفهرسة", "Indexed Tracks")
    val artworkCache = t("ذاكرة أغلفة الألبومات", "Artwork Cache")
    val clearCache = t("مسح ذاكرة الأغلفة", "Clear Artwork Cache")
    val glassRefraction = t("انكسار الزجاج السائل", "Liquid Glass Shaders")
    val supported = t("مدعوم", "Supported")
    val blurFallback = t("تمويه فقط (يتطلب Android 13 أو أحدث)", "Blur only (requires Android 13+)")
    val cacheValue = t("%d ملفاً · %.1f ميغابايت", "%d files · %.1f MB")
    val clearCacheDone = t("تم مسح ذاكرة الأغلفة", "Artwork cache cleared")

    // Now Playing and lyrics
    val lyrics = t("الكلمات", "Lyrics")
    val noLyrics = t("لا توجد كلمات متاحة", "No Lyrics Available")
    val noLyricsHint = t("استورد ملف LRC أو نصاً لهذه الأغنية. تُقرأ الكلمات المضمنة وملفات LRC المجاورة تلقائياً عند توفرها.", "Import an LRC or text file for this song. Embedded lyrics and nearby LRC files load automatically when available.")
    val importLyrics = t("استيراد كلمات", "Import Lyrics")
    val removeLyrics = t("إزالة الكلمات", "Remove Lyrics")
    val expandLyrics = t("توسيع الكلمات", "Expand Lyrics")
    val collapseLyrics = t("طي الكلمات", "Collapse Lyrics")
    val lyricsImported = t("تم استيراد الكلمات", "Lyrics imported")
    val lyricsImportFailed = t("تعذر قراءة ملف الكلمات", "Could not read the lyrics file")
    val lyricsEmbedded = t("مضمنة في الملف", "Embedded in file")
    val lyricsSidecar = t("ملف LRC مجاور", "Local LRC file")
    val lyricsImportedSource = t("مستوردة", "Imported")
    val syncedLyrics = t("كلمات متزامنة", "Synced lyrics")
    val plainLyrics = t("كلمات غير متزامنة", "Plain lyrics")
    val tapLineToSeek = t("اضغط على أي سطر للانتقال إلى توقيته.", "Tap any timed line to jump to it.")
    val volume = t("مستوى الصوت", "Volume")
    val speed = t("السرعة", "Speed")
    val moveUp = t("نقل لأعلى", "Move up")
    val moveDown = t("نقل لأسفل", "Move down")
    val lyricsLoading = t("جارٍ تحميل الكلمات…", "Loading lyrics…")
    val tabPlayer = t("المشغل", "Player")
    val openQueue = t("فتح قائمة الانتظار", "Open queue")
    val collapsePlayer = t("إغلاق المشغل", "Close player")
    val playPauseLabel = t("تشغيل أو إيقاف", "Play or pause")
    val albumArtwork = t("غلاف الألبوم", "Album artwork")
    val trackOptions = t("خيارات الأغنية", "Track options")
    val onLabel = t("مفعّل", "ON")
    val offLabel = t("متوقف", "OFF")
    fun queuePosition(position: Int, total: Int): String = t("الأغنية $position من $total", "Track $position of $total")

    // Theme Studio
    val themeStudio = t("السمة", "Theme")
    val themePreset = t("سمة التطبيق", "App Theme")
    val themePresetDesc = t("تحدد ألوان الواجهة الأساسية ولون الزجاج.", "Sets the base interface colors and glass tint.")
    val themeEmerald = t("زمردي", "Emerald")
    val themeMidnight = t("منتصف الليل", "Midnight")
    val themeFrost = t("صقيعي", "Frost")
    val themeRose = t("وردي", "Rose")
    val glassTransparency = t("شفافية الزجاج", "Glass Transparency")
    val glassTransparencyDesc = t("من الزجاج الصافي الشفاف إلى الزجاج الملوّن.", "From clear, see-through glass to tinted glass.")
    val blurIntensity = t("كثافة التمويه", "Blur Intensity")
    val blurIntensityDesc = t("قوة تمويه الخلفية في العناصر الزجاجية للتطبيق.", "Background blur strength inside the app's glass surfaces.")
    val animationEffects = t("تأثيرات الحركة", "Animation Effects")
    val animationEffectsDesc = t("تشغيل الحركات الزخرفية مثل انتقال الغلاف وقلوب المفضلة.", "Play decorative motion such as the cover transition and favorite hearts.")
    val reduceMotion = t("تقليل الحركة", "Reduce Motion")
    val reduceMotionDesc = t("تقليل الانتقالات والحركات قدر الإمكان.", "Reduce transitions and motion as much as possible.")
    val dynamicAlbumColors = t("ألوان الألبوم الديناميكية", "Dynamic Album Colors")
    val dynamicAlbumColorsDesc = t("تتبع ألوان شاشة التشغيل والويدجت غلاف الأغنية الحالية.", "Now Playing and widget colors follow the current cover art.")
    val dynamicAlbumColorsOff = t("تستخدم شاشة التشغيل والويدجت ألوان السمة.", "Now Playing and widgets use the theme colors.")

    // Player bottom bar
    val audioQuality = t("جودة الصوت", "Audio Quality")
    val queueLabel = t("قائمة الانتظار", "Queue")
    val trackWord = t("الأغنية", "Track")
    fun trackCounter(position: Int, total: Int): String = t("$position من $total", "$position of $total")

    // App Icon Studio
    val appIconSection = t("أيقونة التطبيق", "App Icon")
    val appIconDesc = t("اختر أيقونة جاهزة أو استخدم صورة من معرض الهاتف.", "Pick a ready icon or use a photo from the gallery.")
    val iconDefault = t("افتراضية", "Default")
    val iconEmerald = t("زمردية", "Emerald")
    val iconRose = t("وردية", "Rose")
    val iconMidnight = t("ليلية", "Midnight")
    val iconCustom = t("صورتي", "My Photo")
    val currentIcon = t("الحالية", "Current")
    val chooseImage = t("اختيار صورة", "Choose Photo")
    val removeCustomIcon = t("إزالة الصورة المخصصة", "Remove Custom Icon")
    val cropTitle = t("قص الأيقونة", "Crop Icon")
    val cropHint = t("اسحب الصورة وقرّبها لتحديد الإطار النهائي.", "Drag and zoom the photo to set the final frame.")
    val applyIcon = t("حفظ الأيقونة", "Save Icon")
    val zoom = t("التكبير", "Zoom")
    val customIconNote = t("يُضاف الاختصار إلى الشاشة الرئيسية. أندرويد لا يسمح بتغيير أيقونة اللانشر بصورة مخصصة ديناميكياً.", "The shortcut is added to your home screen. Android does not allow a custom photo as a dynamic launcher icon.")
    val iconApplied = t("تم تغيير الأيقونة", "Icon changed")
    val customIconSaved = t("حُفظت الصورة وأُضيف الاختصار للشاشة الرئيسية", "Photo saved and shortcut added to the home screen")
    val customIconSavedNoPin = t("حُفظت الصورة. أضف الاختصار يدوياً من اللانشر.", "Photo saved. Add the shortcut from your launcher.")
    val customIconRemoved = t("أُزيلت الصورة المخصصة", "Custom photo removed")
    val imageLoadFailed = t("تعذر فتح الصورة", "Could not open the image")
    val iconApplyFailed = t("تعذر تغيير الأيقونة على هذا اللانشر", "This launcher did not accept the icon change")

    // Settings sections home
    val settingsAutoSaved = t("تُحفظ التغييرات تلقائياً.", "Changes are saved automatically.")
    val sectionAppearanceTitle = t("المظهر والسمات", "Appearance & Themes")
    val sectionAppearanceDesc = t("السمة، النمط، تأثيرات الزجاج، الحركة، اللغة والتخطيط.", "Theme, mode, glass effects, motion, language and layout.")
    val sectionAppIconTitle = t("استوديو أيقونة التطبيق", "App Icon Studio")
    val sectionAppIconDesc = t("اختر أيقونة جاهزة أو صورة من معرض الهاتف.", "Pick a ready icon or a photo from your gallery.")
    val sectionUpdatesTitle = t("مركز التحديثات", "Update Center")
    val sectionUpdatesDesc = t("قناة التحديث، فحص الإصدارات وتنزيل التحديثات.", "Update channel, version checks and downloads.")
    val sectionAudioTitle = t("إعدادات الصوت", "Audio Settings")
    val sectionAudioDesc = t("موازن الصوت وتعزيز الباص.", "Equalizer and bass boost.")
    val sectionPlaybackTitle = t("إعدادات التشغيل", "Playback Settings")
    val sectionPlaybackDesc = t("التشغيل التلقائي، العشوائي، السرعة ومؤقت النوم.", "Autoplay, shuffle, speed and sleep timer.")
    val sectionLibraryTitle = t("المكتبة وعرض الأغاني", "Library & Song Display")
    val sectionLibraryDesc = t("فحص المكتبة، المجلدات، حجم الأغاني وأقل مدة.", "Rescan, folders, song size and minimum length.")
    val sectionWidgetsTitle = t("ويدجت الشاشة الرئيسية", "Home Screen Widgets")
    val sectionWidgetsDesc = t("أحجام الويدجت وطريقة إضافتها.", "Widget sizes and how to add them.")
    val sectionLockScreenTitle = t("شاشة القفل", "Lock Screen")
    val sectionLockScreenDesc = t("عناصر التحكم بالموسيقى على شاشة القفل والإشعارات.", "Music controls on the lock screen and notifications.")
    val sectionLyricsTitle = t("الكلمات", "Lyrics")
    val sectionLyricsDesc = t("الكلمات المضمنة وملفات LRC والاستيراد.", "Embedded lyrics, LRC files and import.")
    val sectionStorageTitle = t("التخزين والصلاحيات", "Storage & Permissions")
    val sectionStorageDesc = t("الأذونات، ذاكرة الأغلفة والتشخيص.", "Permissions, artwork cache and diagnostics.")
    val sectionAboutTitle = t("حول Glasmio", "About Glasmio")
    val sectionAboutDesc = t("معلومات التطبيق والإصدار والمكتبة.", "App info, version and UI library.")
    val updateAvailableBadge = t("يتوفر تحديث", "Update available")

    // Update Center
    val updateChannelTitle = t("قناة التحديث", "Update Channel")
    val updateChannelDesc = t("Stable إصدارات مستقرة للاستخدام اليومي. Beta إصدارات تجريبية قد تحتوي على أخطاء.", "Stable releases are for daily use. Beta builds may contain bugs.")
    val updateChannelStable = "Stable"
    val updateChannelBeta = "Beta"
    val updateStableDesc = t("إصدارات مستقرة للاستخدام اليومي.", "Stable releases for daily use.")
    val updateBetaDesc = t("إصدارات تجريبية قد تحتوي على أخطاء.", "Experimental builds that may contain bugs.")
    val updateLastCheck = t("آخر فحص", "Last Check")
    val updateNeverChecked = t("لم يتم الفحص بعد", "Not checked yet")
    val updateCheckNow = t("فحص التحديثات الآن", "Check for Updates")
    val updateChecking = t("جارٍ فحص التحديثات…", "Checking for updates…")
    val updateUpToDate = t("أنت على أحدث إصدار في هذه القناة.", "You are on the latest version in this channel.")
    val updateAvailableTitle = t("يتوفر إصدار جديد", "New Version Available")
    val updateNewVersion = t("الإصدار الجديد", "New Version")
    val updateChangelog = t("سجل التغييرات", "Changelog")
    val updateSize = t("حجم التنزيل", "Download Size")
    val updateDownload = t("تنزيل التحديث", "Download Update")
    val updateDownloading = t("جارٍ التنزيل…", "Downloading…")
    val updateDownloaded = t("اكتمل التنزيل وتم التحقق من الملف.", "Download complete and file verified.")
    val updateInstall = t("تثبيت التحديث", "Install Update")
    val updateVerifyFailed = t("فشل التحقق: الملف غير صالح أو التوقيع غير مطابق.", "Verification failed: invalid file or signature mismatch.")
    val updateDownloadFailed = t("تعذر تنزيل التحديث. تحقق من اتصالك بالإنترنت.", "Could not download the update. Check your connection.")
    val updateDownloadIncomplete = t("الملف غير مكتمل. أعد التنزيل.", "The file is incomplete. Download again.")
    val updateCheckFailed = t("تعذر الاتصال بـ GitHub. حاول مرة أخرى لاحقاً.", "Could not reach GitHub. Try again later.")
    val updateNoRelease = t("لا توجد إصدارات منشورة في هذه القناة بعد.", "No published releases in this channel yet.")
    val updateAllowInstall = t("اسمح بتثبيت التطبيقات من هذا التطبيق ثم اضغط تثبيت مرة أخرى.", "Allow installing apps from this app, then tap Install again.")
    val updateChannelHint = t("التبديل بين القناتين لا يثبّت إصداراً أقدم.", "Switching channels never installs an older version.")
    val updateNotesEmpty = t("لا توجد ملاحظات إصدار.", "No release notes.")
    val updateBetaNote = t("إصدار تجريبي", "Beta release")
    val updateStableNote = t("إصدار مستقر", "Stable release")
    val updatePublished = t("تاريخ النشر", "Published")
    val updateErrVersion = t("الملف ليس إصداراً أحدث من المثبت.", "The file is not newer than the installed version.")
    val updateErrPackage = t("الملف يخص تطبيقاً آخر.", "The file belongs to another app.")

    // Widgets info
    val widgetsIntro = t("يوفّر Glasmio Music ثلاثة ويدجت للشاشة الرئيسية تعرض الأغنية الحالية وأزرار التحكم.", "Glasmio Music includes three home screen widgets that show the current song and playback controls.")
    val widgetSmallDescLong = t("الغلاف، العنوان، الفنان وأزرار التشغيل.", "Cover, title, artist and playback controls.")
    val widgetMediumDescLong = t("الغلاف، معلومات الأغنية، التقدم وأزرار التحكم.", "Cover, track info, progress and controls.")
    val widgetLargeDescLong = t("مشغل كامل مع العشوائي وشريط التقدم والتكرار.", "Full player with shuffle, seek bar and repeat.")
    val widgetsHowTo = t("كيف تضيف ويدجت", "How to Add a Widget")
    val widgetsHowToSteps = t("اضغط مطولاً على مساحة فارغة في الشاشة الرئيسية، اختر «الويدجت»، ثم اختر Glasmio Music.", "Touch and hold an empty area on the home screen, choose Widgets, then choose Glasmio Music.")
    val widgetsColorNote = t("تتبع الويدجت ألوان السمة، أو ألوان الغلاف عند تفعيل ألوان الألبوم الديناميكية.", "Widgets follow the selected theme, or cover colors when Dynamic Album Colors is on.")

    // Lock screen info
    val lockScreenControls = t("عناصر التحكم على شاشة القفل", "Lock Screen Controls")
    val lockScreenIntro = t("تظهر عناصر التحكم بالموسيقى على شاشة القفل وفي لوحة الإشعارات عبر MediaSession الخاص بـ Android.", "Music controls appear on the lock screen and in the notification shade through Android MediaSession.")
    val lockScreenFeature1 = t("أزرار التشغيل والتالي والسابق مع غلاف الأغنية.", "Play, next and previous controls with the album cover.")
    val lockScreenFeature2 = t("تتحكم ألوان الألبوم الديناميكية في ألوان الأغلفة والإشعار.", "Dynamic Album Colors control the artwork and notification colors.")
    val lockScreenNotificationPermission = t("إشعارات التشغيل", "Playback Notifications")
    val lockScreenPermissionGranted = t("مسموح — تظهر عناصر التحكم في الإشعارات وشاشة القفل.", "Allowed — controls appear in notifications and on the lock screen.")
    val lockScreenPermissionDenied = t("غير مسموح — قد تظهر عناصر التحكم على شاشة القفل دون إشعار.", "Not allowed — lock screen controls may appear without a notification.")
    val lockScreenOpenSettings = t("فتح إعدادات الإشعارات", "Open Notification Settings")
    val lockScreenNote = t("يدير Android شكل عناصر التحكم على شاشة القفل.", "Android controls the look of lock screen controls.")

    // Lyrics info
    val lyricsSettingsIntro = t("يقرأ Glasmio الكلمات المضمنة في الملف وملفات LRC المجاورة تلقائياً.", "Glasmio loads embedded lyrics and nearby LRC files automatically.")
    val lyricsSyncFeature = t("كلمات متزامنة مع التحديد والانتقال عبر الضغط على أي سطر.", "Synced lyrics with highlighting and tap a line to seek.")
    val lyricsImportHint = t("لاستيراد كلمات: شغّل أغنية، افتح المشغل، ثم اختر الكلمات واستورد ملف LRC أو نصاً.", "To import lyrics: play a song, open the player, go to Lyrics and import an LRC or text file.")

    // Storage info
    val storageIntro = t("يحتاج التطبيق إلى إذن قراءة الملفات الصوتية لعرض مكتبتك المحلية. لا تُرسل أي بيانات صوتية خارج الجهاز.", "The app needs permission to read audio files so it can show your local library. No audio data leaves your device.")
    val storageAudioPermission = t("إذن قراءة الملفات الصوتية", "Audio File Permission")
    val storageGranted = t("ممنوح", "Granted")
    val storageDenied = t("غير ممنوح", "Not granted")
    val storageOpenSettings = t("فتح إعدادات التطبيق", "Open App Settings")
    val storageNoDataNote = t("تُخزّن الإعدادات وقوائم التشغيل والكلمات على الجهاز فقط.", "Settings, playlists and lyrics stay on this device only.")

    // About
    val aboutGithub = t("مستودع GitHub", "GitHub Repository")
    val aboutGithubDesc = t("الكود المصدري، الإصدارات وصفحة الهبوط.", "Source code, releases and landing page.")
    val aboutLanding = t("صفحة الهبوط", "Landing Page")
    val aboutLandingDesc = t("تجربة Glasmio ثلاثية الأبعاد بتصميم Liquid Glass.", "The Glasmio 3D Liquid Glass experience.")
    val notSupportedOnDevice = t("غير مدعوم على هذا الجهاز.", "Not supported on this device.")
}

val LocalStrings = staticCompositionLocalOf { AppStrings(false) }

fun isArabicLanguage(language: AppLanguage): Boolean = when (language) {
    AppLanguage.Arabic -> true
    AppLanguage.English -> false
    AppLanguage.System -> Locale.getDefault().language == "ar"
}

fun isRtlLayout(settings: AppSettings, arabic: Boolean): Boolean = when (settings.layoutOverride) {
    LayoutOverride.Rtl -> true
    LayoutOverride.Ltr -> false
    LayoutOverride.Auto -> arabic
}

fun formatTime(milliseconds: Long): String {
    val totalSeconds = (milliseconds.coerceAtLeast(0L) / 1000L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0) {
        "%d:%02d:%02d".format(Locale.US, hours, minutes, seconds)
    } else {
        "%d:%02d".format(Locale.US, minutes, seconds)
    }
}
