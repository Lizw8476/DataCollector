package com.streamsets.pipeline.lib.parser.shaded.com.google.code.regexp;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Matcher implements MatchResult {
   private java.util.regex.Matcher matcher;
   private Pattern parentPattern;

   Matcher(Pattern parentPattern, java.util.regex.Matcher matcher) {
      this.parentPattern = parentPattern;
      this.matcher = matcher;
   }

   Matcher(Pattern parentPattern, CharSequence input) {
      this.parentPattern = parentPattern;
      this.matcher = parentPattern.pattern().matcher(input);
   }

   public java.util.regex.Pattern standardPattern() {
      return this.matcher.pattern();
   }

   public Pattern namedPattern() {
      return this.parentPattern;
   }

   public Matcher usePattern(Pattern newPattern) {
      if (newPattern == null) {
         throw new IllegalArgumentException("newPattern cannot be null");
      } else {
         this.parentPattern = newPattern;
         this.matcher.usePattern(newPattern.pattern());
         return this;
      }
   }

   public Matcher reset() {
      this.matcher.reset();
      return this;
   }

   public Matcher reset(CharSequence input) {
      this.matcher.reset(input);
      return this;
   }

   public boolean matches() {
      return this.matcher.matches();
   }

   public MatchResult toMatchResult() {
      return new Matcher(this.parentPattern, this.matcher);
   }

   public boolean find() {
      return this.matcher.find();
   }

   public boolean find(int start) {
      return this.matcher.find(start);
   }

   public boolean lookingAt() {
      return this.matcher.lookingAt();
   }

   public Matcher appendReplacement(StringBuffer sb, String replacement) {
      this.matcher.appendReplacement(sb, this.parentPattern.replaceProperties(replacement));
      return this;
   }

   public StringBuffer appendTail(StringBuffer sb) {
      return this.matcher.appendTail(sb);
   }

   public String group() {
      return this.matcher.group();
   }

   public String group(int group) {
      return this.matcher.group(group);
   }

   public int groupCount() {
      return this.matcher.groupCount();
   }

   public List orderedGroups() {
      int groupCount = this.groupCount();
      List groups = new ArrayList(groupCount);

      for(int i = 1; i <= groupCount; ++i) {
         groups.add(this.group(i));
      }

      return groups;
   }

   public String group(String groupName) {
      int idx = this.groupIndex(groupName);
      if (idx < 0) {
         throw new IndexOutOfBoundsException("No group \"" + groupName + "\"");
      } else {
         return this.group(idx);
      }
   }

   public Map namedGroups() {
      Map result = new LinkedHashMap();
      if (this.matcher.find(0)) {
         Iterator var2 = this.parentPattern.groupNames().iterator();

         while(var2.hasNext()) {
            String groupName = (String)var2.next();
            String groupValue = this.matcher.group(this.groupIndex(groupName));
            result.put(groupName, groupValue);
         }
      }

      return result;
   }

   private int groupIndex(String groupName) {
      int idx = this.parentPattern.indexOf(groupName);
      return idx > -1 ? idx + 1 : -1;
   }

   public int start() {
      return this.matcher.start();
   }

   public int start(int group) {
      return this.matcher.start(group);
   }

   public int start(String groupName) {
      return this.start(this.groupIndex(groupName));
   }

   public int end() {
      return this.matcher.end();
   }

   public int end(int group) {
      return this.matcher.end(group);
   }

   public int end(String groupName) {
      return this.end(this.groupIndex(groupName));
   }

   public Matcher region(int start, int end) {
      this.matcher.region(start, end);
      return this;
   }

   public int regionEnd() {
      return this.matcher.regionEnd();
   }

   public int regionStart() {
      return this.matcher.regionStart();
   }

   public boolean hitEnd() {
      return this.matcher.hitEnd();
   }

   public boolean requireEnd() {
      return this.matcher.requireEnd();
   }

   public boolean hasAnchoringBounds() {
      return this.matcher.hasAnchoringBounds();
   }

   public boolean hasTransparentBounds() {
      return this.matcher.hasTransparentBounds();
   }

   public String replaceAll(String replacement) {
      String r = this.parentPattern.replaceProperties(replacement);
      return this.matcher.replaceAll(r);
   }

   public String replaceFirst(String replacement) {
      return this.matcher.replaceFirst(this.parentPattern.replaceProperties(replacement));
   }

   public Matcher useAnchoringBounds(boolean b) {
      this.matcher.useAnchoringBounds(b);
      return this;
   }

   public Matcher useTransparentBounds(boolean b) {
      this.matcher.useTransparentBounds(b);
      return this;
   }

   public boolean equals(Object obj) {
      if (obj == this) {
         return true;
      } else if (obj == null) {
         return false;
      } else if (!(obj instanceof Matcher)) {
         return false;
      } else {
         Matcher other = (Matcher)obj;
         return !this.parentPattern.equals(other.parentPattern) ? false : this.matcher.equals(other.matcher);
      }
   }

   public int hashCode() {
      return this.parentPattern.hashCode() ^ this.matcher.hashCode();
   }

   public String toString() {
      return this.matcher.toString();
   }
}
