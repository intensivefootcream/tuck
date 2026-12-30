package app.tuck;

import java.text.Normalizer;
import java.util.*;

final class Sorter {
    static final String[] NAMES = {"AI","Work","Social","Messages","Music","Video","Photos","Games",
        "Reading","Travel","Money","Shopping","Food","Health","Learning","Browsers","Security","Tools","Home","Other"};
    // The positions match Android ApplicationInfo.CATEGORY_* starting at GAME.
    private static final String[] PLATFORM = {"Games","Music","Video","Photos","Social","Reading","Travel","Work","Tools"};
    private static final Map<String,String> words = new HashMap<>();
    private static final Map<String,String> packages = new HashMap<>();
    static {
        add("AI","chatgpt openai anthropic claude gemini bard perplexity deepseek grok copilot mistral poe qwen lechat notebooklm characterai huggingchat");
        add("Work","work office outlook googlemeet gmail email calendar kalender docs sheets slides drive dropbox onedrive teams slack loop planner notion jira asana zoom todoist tasks excel word powerpoint onenote trello notes keep samsungnotes reminders reminder figma docusign workspace adobe acrobat pdf scanner ticktick evernote meeting meetings meet mail workday obsidian project projects microsoft365 m365 whiteboard sharepoint protonmail sparkmail fastmail goodnotes notability notioncalendar");
        add("Social","instagram facebook threads reddit pinterest tiktok snapchat linkedin mastodon bluesky tumblr weibo vk bumble tinder hinge xiaohongshu twitter quora nextdoor meetup bereal pixelfed");
        add("Messages","phone googlemessages telefon dialer contacts kontakt kontakter messages messaging sms beskeder whatsapp telegram signal messenger discord wechat viber line facetime imo skype chat googlechat kakaotalk calls threema textra truecaller talk");
        add("Music","music youtubeMusic musik soundcloud spotify tidal deezer podcast podcasts radio bandcamp shazam songhop sound recorder voicerecorder pocketcasts poweramp sonos equalizer headphones ytmusic tunein mixcloud audacity appleMusic");
        add("Video","youtube video videos netflix hulu roku primevideo disneyplus disney twitch max plex crunchyroll drtv tv player vlc hbo viaplay vimeo movies kodi streaming tubi smarttube tv2 videoplayer film paramountplus");
        add("Photos","photos photo camera kamera billeder gallery galleri lightroom snapseed pixlr capcut canva photoshop gopro picsart inshot gallery3d retouch gcam openCamera filmora ibispaint sketchbook vsco procreate lensa");
        add("Games","game games gaming spil minecraft chess skak steam sudoku clash supercell candy roblox pokemon fortnite monopoly playgames solitaire puzzles puzzle wordle xbox playstation epicgames blizzard lichess nintendo genshin balatro");
        add("Reading","kindle reader books book reading audible newspapers news nyheder nyt newsstand medium kobo goodreads moonreader libby librera ereolen drnyheder politiken berlingske guardian feedly pocket bookbeat mofibo storytel flipboard playbooks economist comics webtoon");
        add("Travel","maps map waze gps travel dsb dot rejsekort rejseplanen rejsebillet booking airbnb flights flight klm norwegian finnair ryanair skyscanner uber bolt lime donkeyrepublic bike taxi ride transit trains train bus parking parkering easypark flixbus metro compass navigation navigate citymapper tripadvisor expedia kayak dfds sas tomtom");
        add("Money","money finance bank banking pay paypal wallet mobilepay vipps lunar danske danskebank nordea handelsbanken sparekassen sparnord revolut wise klarna sydbank jyske jyskebank nordnet saxobank saxotrader skat budget stocks coinbase binance crypto expense expenses payments payment aktier invest bankingapp venmo n26 trade trading etoro");
        add("Shopping","shop shopping store butikker amazon ebay dba zalando ikea aliexpress temu vinted trendsales asos walmart lidl coop netto føtex fotex bilka shein etsy priser pricerunner tilbudsavis tilbud minetilbud coolshop matas buy marketplace");
        add("Food","food delivery wolt takeaway justeat ubereats doordash toogoodtogo recipes recipe restaurant coffee mcdonalds starbucks burger pizza mad opskrifter hungry deliveroo");
        add("Health","health samsunghealth sundhed minsundhed minlæge minlaege apotek fitness fit strava exercise garmin fitbit sleep med meditation yoga running gym workout steps calm headspace mindfulness focus cove wellbeing nutrition yazio training peloton");
        add("Learning","learning learn study school student classroom language duolingo babbel anki ankiDroid udemy coursera khanacademy brilliant edx quizlet translate oversæt translateapp dictionary university wikipedia education photomath library");
        add("Browsers","browser internet chrome chromium firefox edge brave opera duckduckgo vivaldi torbrowser samsungbrowser ecosia bing webbrowser safari web fennec");
        add("Security","security safe password passwords pass authenticator authy mitid bitwarden lastpass dashlane 1password keepass vpn nordvpn protonvpn mullvad wireguard surfshark yubico identity duo 2fa aegis adgangskode eboks digipost postkasse");
        add("Tools","settings indstillinger tool tools files file filer myfiles calculator lommeregner clock ur alarm timer weather vejr yr yrno dmi finder search google assistant bixby launcher aster folio stayawake cliphop shelfhop keyboard tastatur recorder downloads wearable watch bluetooth flashlight terminal termux github gitlab androidauto androidwear backup print printer shortcuts gboard wallpapers routines manager quickshare dex galaxy themes goodlock appstore antivirus speedtest");
        add("Home","home smartthings hue smarthome nest alexa ring eufy tuya tado tradfri chromecast roborock smartlife vacuum energy strøm elpriser");
        pkg("AI","com.openai.chatgpt com.anthropic.claude com.google.android.apps.bard ai.perplexity.app com.microsoft.copilot");
        pkg("Tools","com.android.vending com.sec.android.app.samsungapps com.google.android.googlequicksearchbox com.android.settings com.sec.android.app.myfiles app.stayawake");
        pkg("Music","com.google.android.apps.youtube.music com.sec.android.app.voicenote");
        pkg("Video","com.amazon.avod.thirdpartyclient com.google.android.youtube com.google.android.videos com.disney.disneyplus com.netflix.mediaclient");
        pkg("Browsers","com.sec.android.app.sbrowser com.microsoft.emmx com.android.chrome");
        pkg("Social","com.twitter.android com.zhiliaoapp.musically com.facebook.katana");
        pkg("Messages","com.facebook.orca org.thoughtcrime.securesms com.google.android.apps.messaging com.samsung.android.messaging");
        pkg("Health","com.sec.android.app.shealth");
        pkg("Work","com.google.android.gm com.google.android.apps.docs com.google.android.apps.tachyon com.samsung.android.app.notes com.microsoft.office.officehubrow");
        pkg("Games","com.google.android.play.games com.samsung.android.game.gamehome");
        pkg("Home","com.google.android.apps.chromecast.app com.samsung.android.oneconnect");
        pkg("Food","com.ubercab.eats");
        pkg("Shopping","com.amazon.mShop.android.shopping");
        pkg("Reading","com.amazon.kindle com.google.android.apps.books");
        pkg("Security","com.google.android.apps.authenticator2 com.azure.authenticator");
    }
    private static void pkg(String folder, String entries) {
        for (String id : entries.split(" ")) packages.put(id.toLowerCase(Locale.ROOT),folder);
    }
    private static void add(String folder, String entries) {
        for (String word : entries.split(" ")) words.put(norm(word),folder);
    }
    static String norm(String input) {
        return Normalizer.normalize(input.toLowerCase(Locale.ROOT),Normalizer.Form.NFD)
                .replaceAll("\\p{M}+","").replaceAll("[^\\p{L}\\p{N}]+"," ").trim();
    }
    static String guess(String id,String label,int category) {
        id=id.toLowerCase(Locale.ROOT);
        String exact=packages.get(id);
        if(exact!=null) return exact;
        if(category==0) return "Games";
        String name=norm(label);
        String combined=words.get(name.replace(" ",""));
        if(combined!=null)return combined;
        String[] parts=name.split(" ");
        for(String word:parts) if(words.containsKey(word) && !word.equals("google") && !word.equals("galaxy"))
            return words.get(word);
        if(category>0 && category<PLATFORM.length)return PLATFORM[category];
        String[] path=norm(id).split(" ");
        for(int i=path.length-1;i>=0;i--){
            String token=path[i];
            if(token.equals("google")||token.equals("android")||token.equals("app"))continue;
            if(words.containsKey(token)) return words.get(token);
        }
        return "Other";
    }
    static String folder(String manual,String automatic){
        return manual==null||manual.trim().isEmpty()?automatic:manual;
    }
}
