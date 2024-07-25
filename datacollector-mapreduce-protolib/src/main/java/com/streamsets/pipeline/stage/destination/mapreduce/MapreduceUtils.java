package com.streamsets.pipeline.stage.destination.mapreduce;

import com.google.common.annotations.VisibleForTesting;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import org.apache.commons.lang.StringUtils;
import org.apache.hadoop.conf.Configuration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MapreduceUtils {
   private static final Logger LOG = LoggerFactory.getLogger(MapreduceUtils.class);
   public static final String TMP_JARS_PROPERTY = "tmpjars";
   public static final String JAR_SEPARATOR = ",";

   public static String jarForClass(Class klass) {
      return klass.getProtectionDomain().getCodeSource().getLocation().toString();
   }

   public static void addJarsToJob(Configuration conf, Class... klasses) {
      Set additinonalJars = new HashSet();
      Class[] var3 = klasses;
      int var4 = klasses.length;

      for(int var5 = 0; var5 < var4; ++var5) {
         Class klass = var3[var5];
         String jar = jarForClass(klass);
         LOG.info("Adding jar {} for class {}", jar, klass.getCanonicalName());
         additinonalJars.add(jar);
      }

      appendJars(conf, additinonalJars);
   }

   public static void addJarsToJob(Configuration conf, boolean allowMultiple, String... jarPatterns) {
      ClassLoader loader = MapreduceUtils.class.getClassLoader();
      if (!(loader instanceof URLClassLoader)) {
         throw new IllegalStateException(String.format("ClassLoader for %s is not an instance of URLClassLoader (it is %s), and thus this method cannot be used", MapreduceUtils.class.getCanonicalName(), loader.getClass().getCanonicalName()));
      } else {
         URLClassLoader urlClassLoader = (URLClassLoader)loader;
         addJarsToJob(conf, allowMultiple, urlClassLoader.getURLs(), jarPatterns);
      }
   }

   @VisibleForTesting
   static void addJarsToJob(Configuration conf, boolean allowMultiple, URL[] jarUrls, String... jarPatterns) {
      List allMatches = new LinkedList();
      List patternMatches = new LinkedList();
      String[] var6 = jarPatterns;
      int var7 = jarPatterns.length;

      for(int var8 = 0; var8 < var7; ++var8) {
         String pattern = var6[var8];
         if (LOG.isTraceEnabled()) {
            LOG.trace("Looking for pattern {}", pattern);
         }

         URL[] var10 = jarUrls;
         int var11 = jarUrls.length;

         for(int var12 = 0; var12 < var11; ++var12) {
            URL url = var10[var12];
            if (LOG.isTraceEnabled()) {
               LOG.trace("Looking in jar {}", url);
            }

            String file = url.getFile();
            if (StringUtils.endsWithIgnoreCase(file, ".jar") && StringUtils.containsIgnoreCase(file, pattern)) {
               allMatches.add(url.toString());
               patternMatches.add(url);
               if (LOG.isDebugEnabled()) {
                  LOG.debug("Found jar {} for pattern {}", url, pattern);
               }
            }
         }

         if (patternMatches.isEmpty()) {
            throw new IllegalArgumentException(String.format("Did not find any jars for pattern %s", pattern));
         }

         if (!allowMultiple && patternMatches.size() > 1) {
            throw new IllegalArgumentException(String.format("Found multiple jars for pattern %s: %s", pattern, StringUtils.join(patternMatches, ",")));
         }

         patternMatches.clear();
      }

      appendJars(conf, allMatches);
   }

   private static void appendJars(Configuration conf, Collection appendJars) {
      if (!appendJars.isEmpty()) {
         String addition = StringUtils.join(appendJars, ",");
         String tmpjars = conf.get("tmpjars");
         tmpjars = StringUtils.isEmpty(tmpjars) ? addition : tmpjars + "," + addition;
         conf.set("tmpjars", tmpjars);
      }
   }

   private MapreduceUtils() {
   }
}
