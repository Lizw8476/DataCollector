package com.streamsets.datacollector.log;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.log.Log4jHelper;
import com.streamsets.pipeline.lib.parser.shaded.org.aicer.grok.dictionary.GrokDictionary;
import com.streamsets.pipeline.lib.parser.shaded.org.aicer.grok.util.Grok;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.Properties;

public class LogUtils {
   public static final String LOG4J_FILE_ATTR = "filename";
   public static final String LOG4J_APPENDER_STREAMSETS_FILE_PROPERTY = "appender.streamsets.fileName";
   public static final String LOG4J_APPENDER_STREAMSETS_LAYOUT_CONVERSION_PATTERN = "appender.streamsets.layout.pattern";
   public static final String LOG4J_APPENDER_STDERR_LAYOUT_CONVERSION_PATTERN = "appender.stderr.layout.pattern";
   public static final String LOG4J_CONVERSION_PATTERN = "%d{DEFAULT} [user:%X{s-user}] [pipeline:%X{s-entity}] [runner:%X{s-runner}] [thread:%t] [stage:%X{s-stage}] %-5p %c{1} - %m%n";
   public static final String LOG4J_GROK_DEFAULT = "grokDefault";
   public static final String LOG4J_GROK_CURRENT = "grokCurrent";
   public static final String LOG4J_GROK_PATTERN = "grokPattern";

   private LogUtils() {
   }

   public static String getLogFile(RuntimeInfo runtimeInfo) throws IOException {
      if (runtimeInfo.isTransientEnv()) {
         throw new IOException("Log not available through Worker SDC Instances, please go directly to cluster logs");
      } else {
         String logFile = (String)runtimeInfo.getAttribute("filename");
         if (logFile == null) {
            URL log4jConfig = (URL)runtimeInfo.getAttribute("log4j2.configuration.url");
            if (log4jConfig == null) {
               throw new IOException(Utils.format("RuntimeInfo does not has attribute '{}'", new Object[]{"log4j2.configuration.url"}));
            }

            InputStream is = log4jConfig.openStream();

            try {
               Properties props = new Properties();
               props.load(is);
               logFile = props.getProperty("appender.streamsets.fileName");
               if (logFile == null) {
                  throw new IOException(Utils.format("Property '{}' is not defined in {}. No log file is configured for display.", new Object[]{"appender.streamsets.fileName", log4jConfig}));
               }

               logFile = resolveValue(logFile);
               if (!logFile.endsWith(".log")) {
                  throw new IOException(Utils.format("Log file '{}' must end with '.log',", new Object[]{logFile}));
               }

               runtimeInfo.setAttribute("filename", logFile);
            } catch (Throwable var7) {
               if (is != null) {
                  try {
                     is.close();
                  } catch (Throwable var6) {
                     var7.addSuppressed(var6);
                  }
               }

               throw var7;
            }

            if (is != null) {
               is.close();
            }
         }

         return logFile;
      }
   }

   public static Grok getLogGrok(RuntimeInfo runtimeInfo, boolean getDefaultPattern) throws IOException, DataParserException {
      Grok logFileGrok = null;
      if (getDefaultPattern) {
         logFileGrok = (Grok)runtimeInfo.getAttribute("grokDefault");
      }

      if (logFileGrok == null) {
         String logPattern;
         if (!runtimeInfo.isTransientEnv() && !getDefaultPattern) {
            URL log4jConfig = (URL)runtimeInfo.getAttribute("log4j2.configuration.url");
            if (log4jConfig == null) {
               throw new IOException(Utils.format("RuntimeInfo does not has attribute '{}'", new Object[]{"log4j2.configuration.url"}));
            }

            InputStream is = log4jConfig.openStream();

            try {
               Properties props = new Properties();
               props.load(is);
               logPattern = props.getProperty("appender.streamsets.layout.pattern");
               if (logPattern == null) {
                  logPattern = props.getProperty("appender.stderr.layout.pattern");
               }
            } catch (Throwable var15) {
               if (is != null) {
                  try {
                     is.close();
                  } catch (Throwable var12) {
                     var15.addSuppressed(var12);
                  }
               }

               throw var15;
            }

            if (is != null) {
               is.close();
            }
         } else {
            logPattern = "%d{DEFAULT} [user:%X{s-user}] [pipeline:%X{s-entity}] [runner:%X{s-runner}] [thread:%t] [stage:%X{s-stage}] %-5p %c{1} - %m%n";
         }

         if (logPattern == null) {
            throw new IllegalStateException("Cannot find log4j layout conversion pattern");
         }

         if (!getDefaultPattern && logPattern.equals(runtimeInfo.getAttribute("grokPattern"))) {
            logFileGrok = (Grok)runtimeInfo.getAttribute("grokCurrent");
         } else {
            String grokPattern = Log4jHelper.translateLog4jLayoutToGrok(logPattern);
            GrokDictionary grokDictionary = new GrokDictionary();
            InputStream grogPatterns = LogUtils.class.getClassLoader().getResourceAsStream("grok-patterns");

            try {
               InputStream javaPatterns = LogUtils.class.getClassLoader().getResourceAsStream("java-log");

               try {
                  grokDictionary.addDictionary(grogPatterns);
                  grokDictionary.addDictionary(javaPatterns);
               } catch (Throwable var13) {
                  if (javaPatterns != null) {
                     try {
                        javaPatterns.close();
                     } catch (Throwable var11) {
                        var13.addSuppressed(var11);
                     }
                  }

                  throw var13;
               }

               if (javaPatterns != null) {
                  javaPatterns.close();
               }
            } catch (Throwable var14) {
               if (grogPatterns != null) {
                  try {
                     grogPatterns.close();
                  } catch (Throwable var10) {
                     var14.addSuppressed(var10);
                  }
               }

               throw var14;
            }

            if (grogPatterns != null) {
               grogPatterns.close();
            }

            grokDictionary.bind();
            logFileGrok = grokDictionary.compileExpression(grokPattern);
            if (getDefaultPattern) {
               runtimeInfo.setAttribute("grokDefault", logFileGrok);
            } else {
               runtimeInfo.setAttribute("grokCurrent", logFileGrok);
               runtimeInfo.setAttribute("grokPattern", logPattern);
            }
         }
      }

      return logFileGrok;
   }

   public static File[] getLogFiles(RuntimeInfo runtimeInfo) throws IOException {
      String logFile = getLogFile(runtimeInfo);
      File log = new File(logFile);
      File logDir = log.getParentFile();
      String logName = log.getName().split("[.]")[0];
      return logDir.listFiles((dir, name) -> {
         return name.startsWith(logName);
      });
   }

   @VisibleForTesting
   static String resolveValue(String str) {
      while(str.contains("${")) {
         int start = str.indexOf("${");
         int end = str.indexOf("}", start);
         String substring = str.substring(start + 2, end);
         if (substring.startsWith("sys:")) {
            substring = str.substring(6, end);
         }

         String value = System.getProperty(substring);
         str = str.substring(0, start) + value + str.substring(end + 1);
      }

      return str;
   }
}
