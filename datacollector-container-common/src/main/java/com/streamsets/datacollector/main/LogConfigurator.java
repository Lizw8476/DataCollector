package com.streamsets.datacollector.main;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.logging.Level;
import javax.inject.Inject;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LoggerContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.bridge.SLF4JBridgeHandler;

public class LogConfigurator {
   private final RuntimeInfo runtimeInfo;
   private static final String LOG4J_CONF_PREFIX = "log4j.";

   @Inject
   public LogConfigurator(RuntimeInfo runtimeInfo) {
      this.runtimeInfo = runtimeInfo;
   }

   public void configure() {
      if (this.runtimeInfo.isTransientEnv()) {
         Logger log = LoggerFactory.getLogger(this.getClass());
         log.info("SDC in transient environment, will not reconfigure log");
      } else {
         String logConfigFileName = this.runtimeInfo.getLog4jPropertiesFileName();
         File logConfigFile = (new File(this.runtimeInfo.getConfigDir(), logConfigFileName)).getAbsoluteFile();
         if (!logConfigFile.exists()) {
            System.err.println("Running without a log configuration");
         } else if (this.isLog4jConfiguration(logConfigFile)) {
            System.err.println("Expected log4j2 configuration, but found log4j configuration in " + logConfigFile.getAbsolutePath() + ". Running without a log configuration.");
         } else {
            LoggerContext loggerContext = (LoggerContext)LogManager.getContext(true);
            loggerContext.setConfigLocation(logConfigFile.toURI());

            try {
               URL log4fConfigUrl = logConfigFile.toURI().toURL();
               this.runtimeInfo.setAttribute("log4j2.configuration.url", log4fConfigUrl);
            } catch (MalformedURLException var5) {
               throw new RuntimeException(var5);
            }
         }

         java.util.logging.LogManager.getLogManager().reset();
         SLF4JBridgeHandler.removeHandlersForRootLogger();
         SLF4JBridgeHandler.install();
         Level julLogLevel = LoggerFactory.getLogger("ROOT").isInfoEnabled() ? Level.INFO : Level.WARNING;
         java.util.logging.Logger.getLogger("global").setLevel(julLogLevel);
         Logger log = LoggerFactory.getLogger(this.getClass());
         log.debug("Log starting, from configuration: {}", logConfigFile.getAbsolutePath());
      }
   }

   private boolean isLog4jConfiguration(File logConfigFile) {
      boolean isLog4j = false;

      try {
         BufferedReader br = new BufferedReader(new FileReader(logConfigFile));

         String line;
         try {
            while((line = br.readLine()) != null) {
               if (line.startsWith("log4j.")) {
                  isLog4j = true;
                  break;
               }
            }
         } catch (Throwable var7) {
            try {
               br.close();
            } catch (Throwable var6) {
               var7.addSuppressed(var6);
            }

            throw var7;
         }

         br.close();
         return isLog4j;
      } catch (IOException var8) {
         throw new RuntimeException(var8);
      }
   }
}
