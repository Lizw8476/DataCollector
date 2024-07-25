package com.streamsets.datacollector.util.system;

import com.streamsets.pipeline.lib.parser.shaded.com.google.code.regexp.Matcher;
import com.streamsets.pipeline.lib.parser.shaded.com.google.code.regexp.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public enum OperatingSystemTypes {
   MAC_OS("(?si)MAC OS.*") {
      public String getDistributionName() {
         return System.getProperty(SystemProperties.OS_NAME.getKeyProperty());
      }

      public String getVersion() {
         String version = System.getProperty(SystemProperties.OS_VERSION.getKeyProperty());
         String outputCommandResult = SystemUtils.runCommand(SystemCommands.VERSION_MACOS.getCommand(), 5L);
         if (outputCommandResult == null) {
            OperatingSystemTypes.LOG.warn("Command to determine the MacOS version failed");
         } else {
            version = outputCommandResult.replaceAll("\n", "");
         }

         return version;
      }
   },
   LINUX("(?si)LINUX.*") {
      public String getDistributionName() {
         String distributionName = System.getProperty(SystemProperties.OS_NAME.getKeyProperty());
         String outputCommand = SystemUtils.runCommand(SystemCommands.LINUX_DISTRIBUTION_NAME.getCommand(), 5L);
         if (outputCommand != null) {
            Matcher matcher = Pattern.compile("=\"(.*?)\"").matcher(outputCommand);
            if (!matcher.find()) {
               OperatingSystemTypes.LOG.warn("Your Linux distribution name does not follow the expected pattern: {}", outputCommand);
            } else {
               distributionName = matcher.group(1);
            }
         }

         return distributionName;
      }

      public String getVersion() {
         return System.getProperty(SystemProperties.OS_VERSION.getKeyProperty());
      }
   },
   MICROSOFT_WINDOWS("(?si)WINDOWS.*") {
      public String getDistributionName() {
         return System.getProperty(SystemProperties.OS_NAME.getKeyProperty());
      }

      public String getVersion() {
         return System.getProperty(SystemProperties.OS_VERSION.getKeyProperty());
      }
   };

   private final String namePattern;
   private final Pattern pattern;
   private static final Logger LOG = LoggerFactory.getLogger(OperatingSystemTypes.class);

   private OperatingSystemTypes(String namePattern) {
      this.namePattern = namePattern;
      this.pattern = Pattern.compile(namePattern);
   }

   public boolean checkNamePattern(String name) {
      return this.pattern.matcher(name).matches();
   }

   public abstract String getDistributionName();

   public abstract String getVersion();

   // $FF: synthetic method
   private static OperatingSystemTypes[] $values() {
      return new OperatingSystemTypes[]{MAC_OS, LINUX, MICROSOFT_WINDOWS};
   }

   // $FF: synthetic method
   OperatingSystemTypes(String x2, Object x3) {
      this(x2);
   }
}
