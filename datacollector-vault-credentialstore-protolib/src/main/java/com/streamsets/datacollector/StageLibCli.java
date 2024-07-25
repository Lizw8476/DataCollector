package com.streamsets.datacollector;

import com.streamsets.datacollector.vault.VaultShowIdCommand;
import io.airlift.airline.Cli;
import io.airlift.airline.Help;
import java.util.Arrays;

public class StageLibCli {
   public static void main(String[] args) {
      if ((new StageLibCli()).doMain(args)) {
         System.exit(0);
      } else {
         System.exit(-1);
      }

   }

   boolean doMain(String[] args) {
      Cli.CliBuilder builder = Cli.builder("streamsets stagelib-cli vault-credentialstore").withDescription("StreamSets Data Collector Vault Credential Store CLI").withDefaultCommand(Help.class).withCommands(Help.class, new Class[]{VaultShowIdCommand.class});

      try {
         ((Runnable)builder.build().parse(args)).run();
         return true;
      } catch (Exception var4) {
         if (Arrays.asList(args).contains("--stack")) {
            var4.printStackTrace(System.err);
         } else {
            System.err.println(var4.getMessage());
         }

         return false;
      }
   }
}
