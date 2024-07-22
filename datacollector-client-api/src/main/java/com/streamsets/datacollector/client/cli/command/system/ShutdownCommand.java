package com.streamsets.datacollector.client.cli.command.system;

import com.streamsets.datacollector.client.api.SystemApi;
import com.streamsets.datacollector.client.cli.command.BaseCommand;
import io.airlift.airline.Command;

@Command(
   name = "shutdown",
   description = "Shutdown Data Collector"
)
public class ShutdownCommand extends BaseCommand {
   public void run() {
      try {
         SystemApi systemApi = new SystemApi(this.getApiClient());
         systemApi.shutdown();
         System.out.println("Data Collector is stopped.");
      } catch (Exception var2) {
         if (this.printStackTrace) {
            var2.printStackTrace();
         } else {
            System.out.println(var2.getMessage());
         }
      }

   }
}
