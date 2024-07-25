package com.streamsets.pipeline.lib.parser.shaded.com.google.code.regexp;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.PatternSyntaxException;

public class Pattern {
   private static final String NAME_PATTERN = "[^!=].*?";
   private static final java.util.regex.Pattern NAMED_GROUP_PATTERN = java.util.regex.Pattern.compile("\\(\\?<([^!=].*?)>", 32);
   private static final java.util.regex.Pattern BACKREF_NAMED_GROUP_PATTERN = java.util.regex.Pattern.compile("\\\\k<([^!=].*?)>", 32);
   private static final java.util.regex.Pattern PROPERTY_PATTERN = java.util.regex.Pattern.compile("\\$\\{([^!=].*?)\\}", 32);
   private static final int INDEX_GROUP_NAME = 1;
   private java.util.regex.Pattern pattern;
   private String namedPattern;
   private List groupNames;
   private Map groupInfo;

   protected Pattern(String regex, int flags) {
      this.namedPattern = regex;
      this.groupInfo = extractGroupInfo(regex);
      this.pattern = this.buildStandardPattern(regex, flags);
   }

   public static Pattern compile(String regex) {
      return new Pattern(regex, 0);
   }

   public static Pattern compile(String regex, int flags) {
      return new Pattern(regex, flags);
   }

   public int indexOf(String groupName) {
      return this.indexOf(groupName, 0);
   }

   public int indexOf(String groupName, int index) {
      int idx = -1;
      if (this.groupInfo.containsKey(groupName)) {
         List list = (List)this.groupInfo.get(groupName);
         idx = ((GroupInfo)list.get(index)).groupIndex();
      }

      return idx;
   }

   public int flags() {
      return this.pattern.flags();
   }

   public Matcher matcher(CharSequence input) {
      return new Matcher(this, input);
   }

   public java.util.regex.Pattern pattern() {
      return this.pattern;
   }

   public String standardPattern() {
      return this.pattern.pattern();
   }

   public String namedPattern() {
      return this.namedPattern;
   }

   public List groupNames() {
      if (this.groupNames == null) {
         this.groupNames = new ArrayList(this.groupInfo.keySet());
      }

      return this.groupNames;
   }

   public Map groupInfo() {
      return this.groupInfo;
   }

   public String replaceProperties(String replacementPattern) {
      return this.replaceGroupNameWithIndex(new StringBuilder(replacementPattern), PROPERTY_PATTERN, "$").toString();
   }

   public String[] split(CharSequence input, int limit) {
      return this.pattern.split(input, limit);
   }

   public String[] split(CharSequence input) {
      return this.pattern.split(input);
   }

   public String toString() {
      return this.namedPattern;
   }

   private static boolean isEscapedChar(String s, int pos) {
      return isSlashEscapedChar(s, pos) || isQuoteEscapedChar(s, pos);
   }

   private static boolean isSlashEscapedChar(String s, int pos) {
      int numSlashes;
      for(numSlashes = 0; pos > 0 && s.charAt(pos - 1) == '\\'; ++numSlashes) {
         --pos;
      }

      return numSlashes % 2 != 0;
   }

   private static boolean isQuoteEscapedChar(String s, int pos) {
      boolean openQuoteFound = false;
      boolean closeQuoteFound = false;
      String s2 = s.substring(0, pos);
      int posOpen = pos;

      while((posOpen = s2.lastIndexOf("\\Q", posOpen - 1)) != -1) {
         if (!isSlashEscapedChar(s2, posOpen)) {
            openQuoteFound = true;
            break;
         }
      }

      if (openQuoteFound && s2.indexOf("\\E", posOpen) != -1) {
         closeQuoteFound = true;
      }

      return openQuoteFound && !closeQuoteFound;
   }

   private static boolean isInsideCharClass(String s, int pos) {
      boolean openBracketFound = false;
      boolean closeBracketFound = false;
      String s2 = s.substring(0, pos);
      int posOpen = pos;

      while((posOpen = s2.lastIndexOf(91, posOpen - 1)) != -1) {
         if (!isEscapedChar(s2, posOpen)) {
            openBracketFound = true;
            break;
         }
      }

      if (openBracketFound) {
         String s3 = s.substring(posOpen, pos);
         int posClose = -1;

         while((posClose = s3.indexOf(93, posClose + 1)) != -1) {
            if (!isEscapedChar(s3, posClose)) {
               closeBracketFound = true;
               break;
            }
         }
      }

      return openBracketFound && !closeBracketFound;
   }

   private static boolean isNoncapturingParen(String s, int pos) {
      boolean isLookbehind = false;
      String pre = s.substring(pos, pos + 4);
      isLookbehind = pre.equals("(?<=") || pre.equals("(?<!");
      return s.charAt(pos + 1) == '?' && (isLookbehind || s.charAt(pos + 2) != '<');
   }

   private static int countOpenParens(String s, int pos) {
      java.util.regex.Pattern p = java.util.regex.Pattern.compile("\\(");
      java.util.regex.Matcher m = p.matcher(s.subSequence(0, pos));
      int numParens = 0;

      while(m.find()) {
         if (!isInsideCharClass(s, m.start()) && !isEscapedChar(s, m.start()) && !isNoncapturingParen(s, m.start())) {
            ++numParens;
         }
      }

      return numParens;
   }

   public static Map extractGroupInfo(String namedPattern) {
      Map groupInfo = new LinkedHashMap();
      java.util.regex.Matcher matcher = NAMED_GROUP_PATTERN.matcher(namedPattern);

      while(matcher.find()) {
         int pos = matcher.start();
         if (!isEscapedChar(namedPattern, pos)) {
            String name = matcher.group(1);
            int groupIndex = countOpenParens(namedPattern, pos);
            Object list;
            if (groupInfo.containsKey(name)) {
               list = (List)groupInfo.get(name);
            } else {
               list = new ArrayList();
            }

            ((List)list).add(new GroupInfo(groupIndex, pos));
            groupInfo.put(name, list);
         }
      }

      return groupInfo;
   }

   private static StringBuilder replace(StringBuilder input, java.util.regex.Pattern pattern, String replacement) {
      java.util.regex.Matcher m = pattern.matcher(input);

      while(m.find()) {
         if (!isEscapedChar(input.toString(), m.start())) {
            input.replace(m.start(), m.end(), replacement);
            m.reset(input);
         }
      }

      return input;
   }

   private StringBuilder replaceGroupNameWithIndex(StringBuilder input, java.util.regex.Pattern pattern, String prefix) {
      java.util.regex.Matcher m = pattern.matcher(input);

      while(m.find()) {
         if (!isEscapedChar(input.toString(), m.start())) {
            int index = this.indexOf(m.group(1));
            if (index < 0) {
               throw new PatternSyntaxException("unknown group name", input.toString(), m.start(1));
            }

            ++index;
            input.replace(m.start(), m.end(), prefix + index);
            m.reset(input);
         }
      }

      return input;
   }

   private java.util.regex.Pattern buildStandardPattern(String namedPattern, Integer flags) {
      StringBuilder s = new StringBuilder(namedPattern);
      s = replace(s, NAMED_GROUP_PATTERN, "(");
      s = this.replaceGroupNameWithIndex(s, BACKREF_NAMED_GROUP_PATTERN, "\\");
      return java.util.regex.Pattern.compile(s.toString(), flags);
   }

   public boolean equals(Object obj) {
      if (obj == this) {
         return true;
      } else if (obj == null) {
         return false;
      } else if (!(obj instanceof Pattern)) {
         return false;
      } else {
         Pattern other = (Pattern)obj;
         return this.namedPattern.equals(other.namedPattern) && this.pattern.flags() == other.pattern.flags();
      }
   }

   public int hashCode() {
      return this.namedPattern.hashCode() ^ this.pattern.flags();
   }
}
