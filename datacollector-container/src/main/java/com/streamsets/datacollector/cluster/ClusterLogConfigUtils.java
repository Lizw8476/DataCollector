package com.streamsets.datacollector.cluster;

import com.streamsets.datacollector.main.RuntimeInfo;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class ClusterLogConfigUtils {
   public static final String LOG4J_LOGGER = "log4j.logger";
   private static final Pattern APPENDER_FILE_PATTERN = Pattern.compile("(\\s*log4j\\.appender\\..*\\.File\\s*=)(.*)", 2);

   public static List getLogContent(RuntimeInfo runtimeInfo, String clusterLogFile) throws IOException {
      List log4JloggerLines = new ArrayList();
      List allLogLines = new ArrayList();
      BufferedReader bufferedReader = new BufferedReader(new FileReader(new File(runtimeInfo.getConfigDir(), runtimeInfo.getLog4jPropertiesFileName())));

      try {
         log4JloggerLines.addAll((Collection)bufferedReader.lines().filter((line) -> {
            return line.trim().startsWith("log4j.logger");
         }).collect(Collectors.toList()));
      } catch (Throwable var10) {
         try {
            bufferedReader.close();
         } catch (Throwable var8) {
            var10.addSuppressed(var8);
         }

         throw var10;
      }

      bufferedReader.close();
      bufferedReader = new BufferedReader(new InputStreamReader(ClusterLogConfigUtils.class.getResourceAsStream(clusterLogFile)));

      try {
         allLogLines.addAll((Collection)bufferedReader.lines().collect(Collectors.toList()));
         allLogLines.addAll(log4JloggerLines);
      } catch (Throwable var9) {
         try {
            bufferedReader.close();
         } catch (Throwable var7) {
            var9.addSuppressed(var7);
         }

         throw var9;
      }

      bufferedReader.close();
      return allLogLines;
   }

   public static List getLog4jConfigAndAddAppender(RuntimeInfo runtimeInfo, String appenderFile) throws IOException {
      List log4JloggerLines = new ArrayList();
      BufferedReader bufferedReader = new BufferedReader(new FileReader(new File(runtimeInfo.getConfigDir(), runtimeInfo.getLog4jPropertiesFileName())));

      try {
         bufferedReader.lines().forEach((line) -> {
            Matcher matcher = APPENDER_FILE_PATTERN.matcher(line);
            if (matcher.matches()) {
               line = matcher.group(1) + appenderFile;
            }

            log4JloggerLines.add(line);
         });
      } catch (Throwable var7) {
         try {
            bufferedReader.close();
         } catch (Throwable var6) {
            var7.addSuppressed(var6);
         }

         throw var7;
      }

      bufferedReader.close();
      return log4JloggerLines;
   }
}
