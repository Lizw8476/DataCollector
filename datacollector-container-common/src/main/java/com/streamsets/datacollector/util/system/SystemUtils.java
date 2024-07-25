package com.streamsets.datacollector.util.system;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.util.ProcessUtil;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SystemUtils {
   private static final Logger LOG = LoggerFactory.getLogger(SystemUtils.class);
   private static final Pattern JAVA_VERSION_FORMAT = Pattern.compile("^(\\d+)(?:\\.(\\d+))?(?:\\.(\\d+))*.*$");

   private SystemUtils() {
   }

   public static int getJavaVersionNumber() {
      try {
         String javaVersion = System.getProperty(SystemProperties.JAVA_VERSION.getKeyProperty());
         return inspectJavaVersionNumber(javaVersion);
      } catch (RuntimeException var2) {
         String javaVersion = System.getProperty(SystemProperties.JAVA_VM_VERSION.getKeyProperty());
         return inspectJavaVersionNumber(javaVersion);
      }
   }

   @VisibleForTesting
   public static int inspectJavaVersionNumber(String javaVersion) {
      Matcher matcher = JAVA_VERSION_FORMAT.matcher(StringUtils.isBlank(javaVersion) ? "" : javaVersion);
      if (!matcher.matches()) {
         throw new RuntimeException("Java version does not have the expected format " + javaVersion);
      } else {
         try {
            return matcher.group(1).equals("1") ? Integer.parseInt(matcher.group(2)) : Integer.parseInt(matcher.group(1));
         } catch (NumberFormatException var3) {
            throw new RuntimeException("Java version cannot be converted to a number " + javaVersion);
         }
      }
   }

   public static String getTimeZone() {
      return ZoneId.systemDefault().getDisplayName(TextStyle.NARROW, Locale.getDefault());
   }

   public static String getTimeOffset() {
      return ZoneId.systemDefault().getRules().getStandardOffset(Instant.now()).getId();
   }

   public static String runCommand(List command, long timeOut) {
      String output = null;

      try {
         ProcessUtil.Output outputResult = ProcessUtil.executeCommandAndLoadOutput(command, timeOut);
         if (!outputResult.success) {
            LOG.warn("Unexpected error running command '{}'", outputResult.stderr);
         } else {
            output = outputResult.stdout;
         }
      } catch (Exception var5) {
         LOG.error("Unexpected exception running command '{}': {}", new Object[]{command, var5.getMessage(), var5});
      }

      return output;
   }
}
