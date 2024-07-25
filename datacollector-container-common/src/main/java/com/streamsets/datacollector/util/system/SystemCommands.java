package com.streamsets.datacollector.util.system;

import com.google.common.collect.ImmutableList;
import java.util.List;

public enum SystemCommands {
   LINUX_DISTRIBUTION_NAME(ImmutableList.of("sh", "-c", "cat /etc/*-release | grep PRETTY_NAME")),
   VERSION_MACOS(ImmutableList.of("sh", "-c", "sw_vers -productVersion")),
   UPTIME(ImmutableList.of("sh", "-c", "uptime"));

   private List command;

   private SystemCommands(List command) {
      this.command = command;
   }

   public List getCommand() {
      return this.command;
   }

   // $FF: synthetic method
   private static SystemCommands[] $values() {
      return new SystemCommands[]{LINUX_DISTRIBUTION_NAME, VERSION_MACOS, UPTIME};
   }
}
