package com.streamsets.datacollector.util.system;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OperatingSystem {
   private static final Logger LOG = LoggerFactory.getLogger(OperatingSystem.class);
   private final String distributionName;
   private final String version;

   public final String getDistributionName() {
      return this.distributionName;
   }

   public final String getVersion() {
      return this.version;
   }

   public OperatingSystem(String distributionName, String version) {
      this.distributionName = distributionName;
      this.version = version;
   }

   public String getUptimeInformation() {
      String uptimeInformation = null;
      String outputResult = SystemUtils.runCommand(SystemCommands.UPTIME.getCommand(), 5L);
      if (outputResult == null) {
         LOG.warn("No result from 'uptime'. Please, check previous log entries");
      } else {
         uptimeInformation = outputResult.trim();
      }

      return uptimeInformation;
   }
}
