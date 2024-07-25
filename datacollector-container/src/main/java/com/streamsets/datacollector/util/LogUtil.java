package com.streamsets.datacollector.util;

import com.streamsets.datacollector.masking.PIIMasker;
import java.util.concurrent.atomic.AtomicInteger;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Appender;
import org.apache.logging.log4j.core.Filter;
import org.apache.logging.log4j.core.Layout;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AbstractOutputStreamAppender;
import org.apache.logging.log4j.core.appender.RollingFileAppender;
import org.apache.logging.log4j.core.appender.rolling.SizeBasedTriggeringPolicy;
import org.apache.logging.log4j.core.appender.rolling.TriggeringPolicy;
import org.apache.logging.log4j.core.config.AppenderRef;
import org.apache.logging.log4j.core.config.LoggerConfig;
import org.apache.logging.log4j.core.config.Property;
import org.apache.logging.log4j.core.layout.PatternLayout;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

public class LogUtil {
   private static final String PIPELINE = "pipeline";
   private static final String DOT = ".";
   private static final String LAYOUT_PATTERN = "%m%n";
   private static final Logger LOG = LoggerFactory.getLogger(LogUtil.class);
   private static final AtomicInteger REF_COUNTER = new AtomicInteger();

   private LogUtil() {
   }

   private static String createAppenderName() {
      return "appender" + REF_COUNTER.getAndIncrement();
   }

   public static boolean registerLogger(String pipelineName, String rev, String suffix, String filename, Configuration configuration) {
      String loggerName = getLoggerName(pipelineName, rev, suffix);
      LoggerContext ctx = (LoggerContext)LogManager.getContext(false);
      boolean registered;
      if (ctx.getConfiguration().getLoggers().get(loggerName) != null) {
         LOG.debug("Logger '{}' already exists", loggerName);
         registered = false;
      } else {
         Class var8 = LogUtil.class;
         synchronized(LogUtil.class) {
            if (ctx.getConfiguration().getLoggers().get(loggerName) != null) {
               LOG.debug("Logger '{}' already exists", loggerName);
               registered = false;
            } else {
               org.apache.logging.log4j.core.config.Configuration config = ctx.getConfiguration();
               LoggerConfig loggerConfig = createLogger(configuration, ctx, loggerName, filename);
               config.addLogger(loggerConfig.getName(), loggerConfig);
               ctx.updateLoggers();
               registered = true;
            }
         }
      }

      return registered;
   }

   public static void log(String pipelineName, String rev, String suffix, String message) {
      String loggerName = getLoggerName(pipelineName, rev, suffix);
      LoggerFactory.getLogger(loggerName).error(message);
   }

   public static void resetRollingFileAppender(String pipeline, String rev, String suffix) {
      String loggerName = getLoggerName(pipeline, rev, suffix);
      LoggerContext ctx = (LoggerContext)LogManager.getContext(false);
      LoggerConfig loggerConfig = (LoggerConfig)ctx.getConfiguration().getLoggers().get(loggerName);
      if (loggerConfig != null) {
         loggerConfig.getAppenders().forEach((appenderName, appender) -> {
            if (appender instanceof AbstractOutputStreamAppender) {
               AbstractOutputStreamAppender fileAppender = (AbstractOutputStreamAppender)appender;
               fileAppender.stop();
            }

         });
         ctx.getConfiguration().removeLogger(loggerName);
         ctx.updateLoggers();
      }

   }

   static String getLoggerName(String pipelineName, String rev, String suffix) {
      return "pipeline." + pipelineName + "." + rev + "." + suffix;
   }

   public static void injectPipelineInMDC(String pipelineTitle, String pipelineId) {
      MDC.put("s-entity", PIIMasker.maskIfNeededByDefaultValue(pipelineTitle) + "/" + PIIMasker.maskIfNeededByHash(pipelineId));
   }

   public static LoggerConfig createLogger(Configuration appConfig, LoggerContext loggerCtx, String loggerName, String fileName) {
      org.apache.logging.log4j.core.config.Configuration config = loggerCtx.getConfiguration();
      Layout layout = PatternLayout.newBuilder().withConfiguration(config).withPattern("%m%n").build();
      String maxFileSize = appConfig.get("production.maxErrorFileSize", "1024MB");
      TriggeringPolicy policy = SizeBasedTriggeringPolicy.createPolicy(maxFileSize);
      int idxLastDot = fileName.lastIndexOf(".");
      String rolledFileName = fileName.substring(0, idxLastDot) + "-%i" + fileName.substring(idxLastDot);
      String appenderName = createAppenderName();
      Appender appender = ((RollingFileAppender.Builder)((RollingFileAppender.Builder)((RollingFileAppender.Builder)RollingFileAppender.newBuilder().setName(appenderName)).setConfiguration(config)).setLayout(layout)).withFileName(fileName).withFilePattern(rolledFileName).withPolicy(policy).build();
      appender.start();
      config.addAppender(appender);
      AppenderRef ref = AppenderRef.createAppenderRef(appenderName, null, null);
      AppenderRef[] refs = new AppenderRef[]{ref};
      LoggerConfig loggerConfig = LoggerConfig.createLogger(false, Level.INFO, loggerName, "true", refs, (Property[])null, config, null);
      loggerConfig.addAppender(appender, null, null);
      return loggerConfig;
   }
}
