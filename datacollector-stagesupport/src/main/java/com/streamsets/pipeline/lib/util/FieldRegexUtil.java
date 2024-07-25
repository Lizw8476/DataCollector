package com.streamsets.pipeline.lib.util;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class FieldRegexUtil {
   private static final Pattern ARRAY_IDX_WILD_CARD_REGEX_PATTERN = Pattern.compile("\\[(\\(?)(\\*)(\\)?)\\]");
   private static final String ARRAY_IDX_WILD_CARD_REPLACE_STRING = "\\\\[$1\\\\d+$3\\\\]";
   private static final Pattern ARRAY_IDX_CONST_NUM_REGEX_PATTERN = Pattern.compile("\\[(\\(?)(\\d+)(\\)?)\\]");
   private static final String ARRAY_IDX_CONST_NUM_REPLACE_STRING = "\\\\[$1$2$3\\\\]";
   private static final Pattern MAP_WILDCARD_FIELD_PATTERN = Pattern.compile("(\\/\\(?)\\*(\\)?)");
   private static final String MAP_WILD_CARD_REPLACEMENT = "$1[^\\\\/\\\\[]+$2";
   private static final String BRACKETED_WILDCARD_ANY_LENGTH = "[*]";

   private FieldRegexUtil() {
   }

   public static boolean hasWildCards(String fieldPath) {
      return fieldPath.contains("[*]") || fieldPath.contains("/*") || fieldPath.contains("*") || fieldPath.contains("?");
   }

   public static List getMatchingFieldPaths(String fieldPath, Iterable fieldPaths) {
      if (!hasWildCards(fieldPath)) {
         return Arrays.asList(fieldPath);
      } else {
         fieldPath = transformFieldPathRegex(fieldPath);
         Pattern pattern = Pattern.compile(fieldPath);
         List matchingFieldPaths = new ArrayList();
         Iterator var4 = fieldPaths.iterator();

         while(var4.hasNext()) {
            String existingFieldPath = (String)var4.next();
            Matcher matcher = pattern.matcher(existingFieldPath);
            if (matcher.matches()) {
               matchingFieldPaths.add(existingFieldPath);
            }
         }

         return matchingFieldPaths;
      }
   }

   public static String transformFieldPathRegex(String fieldPath) {
      return fieldPath.replace("[*]", "[\\d+]").replace("[", "\\[").replace("]", "\\]").replaceAll("\\/\\*", "/([^\\\\/\\\\[]+)").replaceAll(Pattern.quote("*"), "\\\\w+").replaceAll(Pattern.quote("?"), "\\\\w");
   }

   private static String patchUpSpecialCases(String fieldPath, Pattern pattern, String replaceMentString) {
      Matcher matcher = pattern.matcher(fieldPath);
      return matcher.find() ? matcher.replaceAll(replaceMentString) : fieldPath;
   }

   public static String patchUpFieldPathRegex(String fieldPath) {
      String returnPath = patchUpSpecialCases(fieldPath, ARRAY_IDX_WILD_CARD_REGEX_PATTERN, "\\\\[$1\\\\d+$3\\\\]");
      returnPath = patchUpSpecialCases(returnPath, ARRAY_IDX_CONST_NUM_REGEX_PATTERN, "\\\\[$1$2$3\\\\]");
      returnPath = patchUpSpecialCases(returnPath, MAP_WILDCARD_FIELD_PATTERN, "$1[^\\\\/\\\\[]+$2");
      return returnPath;
   }
}
