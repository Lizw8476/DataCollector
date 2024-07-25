package com.streamsets.datacollector.cli.sch;

import io.airlift.airline.Cli;
import io.airlift.airline.Help;

public class SchCli {
   public static void main(String[] args) {
      if ((new SchCli()).doMain(args)) {
         System.exit(0);
      } else {
         System.exit(-1);
      }

   }

   boolean doMain(String[] args) {
      Cli.CliBuilder builder = Cli.builder("streamsets sch").withDescription("StreamSets Data Collector CLI interface for Control Hub").withDefaultCommand(Help.class).withCommands(Help.class, new Class[]{RegisterCommand.class, UnregisterCommand.class});

      try {
         ((Runnable)builder.build().parse(args)).run();
         return true;
      } catch (Exception var4) {
         System.err.println(var4.getMessage());
         return false;
      }
   }
}
