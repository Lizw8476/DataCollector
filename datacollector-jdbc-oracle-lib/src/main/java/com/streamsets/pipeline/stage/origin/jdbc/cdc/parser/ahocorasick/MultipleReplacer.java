package com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.ahocorasick;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import org.ahocorasick.trie.Emit;
import org.ahocorasick.trie.Trie;
import org.apache.commons.lang3.StringUtils;

public class MultipleReplacer {
   private static final int MAX_OPTIMAL_STRING_SIZE = 1000;
   private static final int MAX_OPTIMAL_RULES_SIZE = 25;

   public static String replace(String string, Map rules) {
      return string == null ? null : (algorithm(string, rules) == MultipleReplacer.Algorithm.APACHE ? replaceApache(string, rules) : replaceAhoCorasick(string, rules));
   }

   public static String replace(String string, String[] search, String[] replace) {
      return string == null ? null : (algorithm(string, search, replace) == MultipleReplacer.Algorithm.APACHE ? replaceApache(string, search, replace) : replaceAhoCorasick(string, search, replace));
   }

   private static String replaceApache(String string, Map rules) {
      return replaceApache(string, (String[])rules.keySet().toArray(new String[rules.size()]), (String[])rules.values().toArray(new String[rules.size()]));
   }

   private static String replaceApache(String string, String[] search, String[] replace) {
      return StringUtils.replaceEach(string, search, replace);
   }

   private static String replaceAhoCorasick(String string, Map rules) {
      StringBuilder stream = new StringBuilder(string.length() << 1);
      Trie.TrieBuilder builder = Trie.builder().onlyWholeWords().ignoreOverlaps();
      Iterator var4 = rules.keySet().iterator();

      while(var4.hasNext()) {
         String key = (String)var4.next();
         builder.addKeyword(key);
      }

      int start = 0;

      Emit emit;
      for(Iterator var8 = builder.build().parseText(string).iterator(); var8.hasNext(); start = emit.getEnd() + 1) {
         emit = (Emit)var8.next();
         stream.append(string, start, emit.getStart());
         stream.append((String)rules.get(emit.getKeyword()));
      }

      stream.append(string.substring(start));
      return stream.toString();
   }

   private static String replaceAhoCorasick(String string, String[] search, String[] replace) {
      Map rules = new HashMap();

      for(int i = 0; i < search.length; ++i) {
         rules.put(search[i], replace[i]);
      }

      return replaceAhoCorasick(string, rules);
   }

   private static Algorithm algorithm(String string, Map rules) {
      return algorithm(string, rules.size());
   }

   private static Algorithm algorithm(String string, String[] search, String[] replace) {
      return algorithm(string, search.length);
   }

   private static Algorithm algorithm(String string, int size) {
      return string.length() <= 1000 && size <= 25 ? MultipleReplacer.Algorithm.APACHE : MultipleReplacer.Algorithm.AHOCORASICK;
   }

   private static enum Algorithm {
      APACHE,
      AHOCORASICK;

      // $FF: synthetic method
      private static Algorithm[] $values() {
         return new Algorithm[]{APACHE, AHOCORASICK};
      }
   }
}
