package com.streamsets.datacollector.credential.javakeystore.cli;

import io.airlift.airline.Cli;
import io.airlift.airline.Help;
import java.util.Arrays;

public class JavaKeystoreCredentialStoreCli {
   public static void main(String[] args) {
      if ((new JavaKeystoreCredentialStoreCli()).doMain(args)) {
         System.exit(0);
      } else {
         System.exit(-1);
      }

   }

   boolean doMain(String[] args) {
      Cli.CliBuilder builder = Cli.builder("streamsets stagelib-cli jks-credentialstore").withDescription("StreamSets Data Collector Java Keystore Credential Store CLI").withDefaultCommand(Help.class).withCommands(Help.class, new Class[]{ListCredentialsCommand.class, AddCredentialCommand.class, DeleteCredentialCommand.class});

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
