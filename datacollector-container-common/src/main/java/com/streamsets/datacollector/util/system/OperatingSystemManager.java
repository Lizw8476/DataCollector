package com.streamsets.datacollector.util.system;

import java.util.Optional;

public class OperatingSystemManager {
   public OperatingSystem getOS() {
      String systemName = System.getProperty(SystemProperties.OS_NAME.getKeyProperty());
      Optional optionalOperatingSystem = Optional.empty();
      OperatingSystemTypes[] var3 = OperatingSystemTypes.values();
      int var4 = var3.length;

      for(int var5 = 0; var5 < var4; ++var5) {
         OperatingSystemTypes operatingSystemTypes = var3[var5];
         if (operatingSystemTypes.checkNamePattern(systemName)) {
            OperatingSystem operatingSystem = new OperatingSystem(operatingSystemTypes.getDistributionName(), operatingSystemTypes.getVersion());
            optionalOperatingSystem = Optional.of(operatingSystem);
            break;
         }
      }

      if (!optionalOperatingSystem.isPresent()) {
         throw new RuntimeException("Current operating system cannot be determined: {}:" + systemName);
      } else {
         return (OperatingSystem)optionalOperatingSystem.get();
      }
   }
}
