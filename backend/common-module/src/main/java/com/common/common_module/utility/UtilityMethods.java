package com.common.common_module.utility;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class UtilityMethods {

    public static String extractMongoDuplicateField(String message) {

        Pattern indexPattern = Pattern.compile("index:\\s*(\\w+)");
        Matcher indexMatcher = indexPattern.matcher(message);
        if (indexMatcher.find()) {
            return indexMatcher.group(1);
        }

        Pattern keyPattern = Pattern.compile("\\{\\s*(\\w+)\\s*:");
        Matcher keyMatcher = keyPattern.matcher(message);
        if (keyMatcher.find()) {
            return keyMatcher.group(1);
        }

        return null;
    }

}
