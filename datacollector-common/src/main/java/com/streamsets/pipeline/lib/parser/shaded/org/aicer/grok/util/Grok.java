package com.streamsets.pipeline.lib.parser.shaded.org.aicer.grok.util;

import com.streamsets.pipeline.lib.parser.shaded.com.google.code.regexp.MatchResult;
import com.streamsets.pipeline.lib.parser.shaded.com.google.code.regexp.Matcher;
import com.streamsets.pipeline.lib.parser.shaded.com.google.code.regexp.Pattern;
import com.streamsets.pipeline.lib.parser.shaded.org.aicer.grok.dictionary.GrokDictionary;
import java.util.Iterator;
import java.util.Map;

public final class Grok {
   private final Pattern compiledPattern;

   public Grok(Pattern compiledPattern) {
      this.compiledPattern = compiledPattern;
   }

   public Map extractNamedGroups(CharSequence rawData) {
      Matcher matcher = this.compiledPattern.matcher(rawData);
      if (matcher.find()) {
         MatchResult r = matcher.toMatchResult();
         if (r != null && !r.namedGroups().isEmpty()) {
            return r.namedGroups();
         }
      }

      return null;
   }

   private static final void displayResults(Map results) {
      if (results != null) {
         Iterator var1 = results.entrySet().iterator();

         while(var1.hasNext()) {
            Map.Entry entry = (Map.Entry)var1.next();
            System.out.println((String)entry.getKey() + "=" + (String)entry.getValue());
         }
      }

   }

   public static void main(String[] args) {
      String rawDataLine1 = "1234567 - israel.ekpo@massivelogdata.net cc55ZZ35 1789 Hello Grok";
      String rawDataLine2 = "98AA541 - israel-ekpo@israelekpo.com mmddgg22 8800 Hello Grok";
      String rawDataLine3 = "55BB778 - ekpo.israel@example.net secret123 4439 Valid Data Stream";
      String expression = "%{EMAIL:username} %{USERNAME:password} %{INT:yearOfBirth}";
      GrokDictionary dictionary = new GrokDictionary();
      dictionary.bind();
      System.out.println("Dictionary Size: " + dictionary.getDictionarySize());
      Grok compiledPattern = dictionary.compileExpression("%{EMAIL:username} %{USERNAME:password} %{INT:yearOfBirth}");
      displayResults(compiledPattern.extractNamedGroups("1234567 - israel.ekpo@massivelogdata.net cc55ZZ35 1789 Hello Grok"));
      displayResults(compiledPattern.extractNamedGroups("98AA541 - israel-ekpo@israelekpo.com mmddgg22 8800 Hello Grok"));
      displayResults(compiledPattern.extractNamedGroups("55BB778 - ekpo.israel@example.net secret123 4439 Valid Data Stream"));
   }
}
