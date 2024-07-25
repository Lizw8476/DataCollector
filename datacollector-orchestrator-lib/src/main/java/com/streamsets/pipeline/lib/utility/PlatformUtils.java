package com.streamsets.pipeline.lib.utility;

import com.streamsets.datacollector.util.Version;

public class PlatformUtils {
   private static Version minVersion = new Version("4.0.0");

   public static boolean isPlatform(Version version) {
      return version.isGreaterOrEqualTo(minVersion);
   }
}
