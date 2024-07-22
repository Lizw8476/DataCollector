package com.streamsets.datacollector.client.cli.command.system;

import com.streamsets.datacollector.client.api.SystemApi;
import com.streamsets.datacollector.client.cli.command.BaseCommand;
import io.airlift.airline.Command;

@Command(
   name = "disableDPM",
   description = "Disable DPM"
)
public class DisableDPMCommand extends BaseCommand {
   public void run() {
      try {
         SystemApi systemApi = new SystemApi(this.getApiClient());
         systemApi.disableDPM();
         System.out.println("Successfully disabled DPM by updating file'etc/dpm.properties'. Restart the Data Collector for the changes to take effect. ");
      } catch (Exception var2) {
         if (this.printStackTrace) {
            var2.printStackTrace();
         } else {
            System.out.println(var2.getMessage());
         }
      }

   }
}
