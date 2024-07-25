package com.streamsets.pipeline.lib.fuzzy;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.google.common.collect.Sets;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.StringTokenizer;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FuzzyMatch {
   private static final Logger LOG = LoggerFactory.getLogger(FuzzyMatch.class);
   private static final Pattern removeNonAlphaNum = Pattern.compile("[^\\w+]", 256);
   private static final Pattern camelAndSnakeCaseSplitter = Pattern.compile("(?=\\p{Lu})|(_)");
   private static LoadingCache ratioCache;

   private FuzzyMatch() {
   }

   public static int getRatio(String s1, String s2, boolean useCache) {
      return useCache ? (Integer)ratioCache.getUnchecked(Pair.of(s1, s2)) : getRatio(s1, s2);
   }

   public static int getRatio(String s1, String s2) {
      if (s1.length() >= s2.length()) {
         String temp = s2;
         s2 = s1;
         s1 = temp;
      }

      Set set1 = tokenizeString(escapeString(s1));
      Set set2 = tokenizeString(escapeString(s2));
      Sets.SetView intersection = Sets.intersection(set1, set2);
      TreeSet sortedIntersection = Sets.newTreeSet(intersection);
      if (LOG.isTraceEnabled()) {
         StringBuilder sortedSb = new StringBuilder();
         Iterator var7 = sortedIntersection.iterator();

         while(var7.hasNext()) {
            String s = (String)var7.next();
            sortedSb.append(s).append(" ");
         }

         LOG.trace("Sorted intersection --> {}", sortedSb.toString());
      }

      Sets.SetView restOfSet1 = Sets.symmetricDifference(set1, intersection);
      TreeSet sortedRestOfSet1 = Sets.newTreeSet(restOfSet1);
      Sets.SetView restOfSet2 = Sets.symmetricDifference(set2, intersection);
      TreeSet sortedRestOfSet2 = Sets.newTreeSet(restOfSet2);
      StringBuilder t0Builder;
      String t0;
      StringBuilder t1Builder;
      if (LOG.isTraceEnabled()) {
         t0Builder = new StringBuilder();
         Iterator var11 = sortedRestOfSet1.iterator();

         while(var11.hasNext()) {
            String s = (String)var11.next();
            t0Builder.append(s).append(" ");
         }

         LOG.trace("Sorted rest of 1 --> {}", t0Builder.toString());
         t1Builder = new StringBuilder();
         Iterator var26 = sortedRestOfSet1.iterator();

         while(var26.hasNext()) {
            t0 = (String)var26.next();
            t1Builder.append(t0).append(" ");
         }

         LOG.trace("Sorted rest of 2 --> {}", t1Builder.toString());
      }

      t0Builder = new StringBuilder("");
      t1Builder = new StringBuilder("");
      StringBuilder t2Builder = new StringBuilder("");
      Iterator var28 = sortedIntersection.iterator();

      while(var28.hasNext()) {
         String s = (String)var28.next();
         t0Builder.append(" ").append(s);
      }

      t0 = t0Builder.toString().trim();
      Set setT1 = Sets.union(sortedIntersection, sortedRestOfSet1);
      Iterator var15 = setT1.iterator();

      while(var15.hasNext()) {
         String s = (String)var15.next();
         t1Builder.append(" ").append(s);
      }

      String t1 = t1Builder.toString().trim();
      Set setT2 = Sets.union(intersection, sortedRestOfSet2);
      Iterator var17 = setT2.iterator();

      while(var17.hasNext()) {
         String s = (String)var17.next();
         t2Builder.append(" ").append(s);
      }

      String t2 = t2Builder.toString().trim();
      int amt1 = calculateLevenshteinDistance(t0, t1);
      int amt2 = calculateLevenshteinDistance(t0, t2);
      int amt3 = calculateLevenshteinDistance(t1, t2);
      LOG.trace("t0 = {} --> {}", t0, amt1);
      LOG.trace("t1 = {} --> {}", t1, amt2);
      LOG.trace("t2 = {} --> {}", t2, amt3);
      return Math.max(Math.max(amt1, amt2), amt3);
   }

   private static Set tokenizeString(String str) {
      Set set = new HashSet();
      StringTokenizer st = new StringTokenizer(str);

      while(st.hasMoreTokens()) {
         String t1 = st.nextToken();
         String[] tokens = camelAndSnakeCaseSplitter.split(t1);

         for(int i = 0; i < tokens.length; ++i) {
            tokens[i] = tokens[i].toLowerCase();
         }

         Collections.addAll(set, tokens);
      }

      set.remove("");
      return set;
   }

   private static int calculateLevenshteinDistance(String s1, String s2) {
      int distance = StringUtils.getLevenshteinDistance(s1, s2);
      double ratio = (double)distance / (double)Math.max(s1.length(), s2.length());
      return 100 - (int)(ratio * 100.0);
   }

   private static String escapeString(String token) {
      return removeNonAlphaNum.matcher(token).replaceAll(" ");
   }

   static {
      ratioCache = CacheBuilder.newBuilder().maximumSize(1000L).expireAfterAccess(1L, TimeUnit.SECONDS).build(new CacheLoader<Pair, Integer>() {
         public Integer load(Pair pair) {
            return FuzzyMatch.getRatio((String)pair.getLeft(), (String)pair.getRight());
         }
      });
   }
}
