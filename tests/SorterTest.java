package app.tuck;

import java.util.*;
public class SorterTest {
    private static int checks;
    private static void check(String expected,String actual){
        if(!expected.equals(actual))throw new AssertionError(expected+" != "+actual);
        checks++;
    }
    public static void main(String[] args) {
        String[][] fixtures={
            {"DSB","Travel"},{"Rejsekort","Travel"},{"MobilePay","Money"},{"Danske Bank","Money"},
            {"MitID","Security"},{"MinSundhed","Health"},{"Gmail","Work"},{"Chrome","Browsers"},
            {"YouTube Music","Music"},{"Netflix","Video"},{"Spotify","Music"},{"WhatsApp","Messages"},
            {"ChatGPT","AI"},{"Claude","AI"},{"Instagram","Social"},{"Chess","Games"},
            {"Samsung Notes","Work"},{"Samsung Internet","Browsers"},{"Google Maps","Travel"},
            {"Camera","Photos"},{"Aster","Tools"},{"Cove","Health"},{"Stay Awake","Tools"},
            {"Wolt","Food"},{"DBA","Shopping"},{"Hue","Home"},{"Duolingo","Learning"},{"Kindle","Reading"},
            {"Clock","Tools"},{"New Unknown App","Other"},{"Homeopathy","Other"},{"Paywall","Other"},
            {"A Game of Thrones","Games"},{"Beskeder","Messages"},{"Vejr","Tools"},{"Lommeregner","Tools"}
        };
        for(String[] pair:fixtures)check(pair[1],Sorter.guess("dk.example.unknown",pair[0],-1));
        String[] categories={"Games","Music","Video","Photos","Social","Reading","Travel","Work","Tools"};
        for(int i=0;i<categories.length;i++)check(categories[i],Sorter.guess("com.example.sample","Test",i));
        check("Other",Sorter.guess("com.google.android.unknown","Unknown",99));
        check("Music",Sorter.guess("com.google.android.apps.youtube.music","YouTube",-1));
        check("Messages",Sorter.guess("com.facebook.orca","Facebook",4));
        check("Games",Sorter.guess("com.sample.test","Shopping sprees",0));
        check("My favourites",Sorter.folder("My favourites","Work"));
        check("Work",Sorter.folder(null,"Work"));
        check("Work",Sorter.folder("","Work"));
        check("cafe",Sorter.norm("CAFÉ"));
        System.out.println(checks+" sorting checks passed");
    }
}
