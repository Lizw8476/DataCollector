package com.streamsets.datacollector.usagestats.cli;

import io.airlift.airline.Cli;
import io.airlift.airline.Help;
import java.util.Arrays;

public class TelemetryCli {
   public static void main(String[] args) {
      Cli.CliBuilder builder = Cli.builder("telemetry").withDescription("StreamSets Telemetry CLI").withDefaultCommand(Help.class).withCommands(Help.class, new Class[]{UploadTelemetry.class});

      try {
         ((Runnable)builder.build().parse(args)).run();
      } catch (Exception var3) {
         if (Arrays.asList(args).contains("--stack")) {
            var3.printStackTrace();
         } else {
            System.out.println(var3.getMessage());
         }
      }

   }
}
