package com.silverback.carman.utils;

import android.net.Uri;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class YoutubePostingtUtil {

    public YoutubePostingtUtil(){}

    public Uri downloadYoutubeThumbnail(String youtubeUrl) {
        final String regex =  "^https?://.*(?:youtu.be/|v/|u/\\w/|embed/|watch?v=)([^#&?]*).*$";
        String vid ="";
        Pattern pattern = Pattern.compile(regex, Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(youtubeUrl);
        if (matcher.matches()) vid = matcher.group(1);

        String youtubeThumbnail = "http://img.youtube.com/vi/" + vid + "/" + "0.jpg";
        return Uri.parse(youtubeThumbnail);
    }


}
