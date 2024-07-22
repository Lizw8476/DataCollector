package com.streamsets.datacollector.client.cli.command.store;

import com.streamsets.datacollector.client.api.StoreApi;
import com.streamsets.datacollector.client.cli.command.BaseCommand;
import io.airlift.airline.Command;
import io.airlift.airline.Option;

@Command(
   name = "delete",
   description = "Delete Pipeline Configuration & Rules"
)
public class DeletePipelineCommand extends BaseCommand {
   @Option(
      name = {"-n", "--name"},
      description = "Pipeline ID",
      required = true
   )
   public String pipelineId;

   public void run() {
      try {
         StoreApi storeApi = new StoreApi(this.getApiClient());
         storeApi.deletePipeline(this.pipelineId);
         System.out.println("Deleted Pipeline - '" + this.pipelineId + "' successfully");
      } catch (Exception var2) {
         if (this.printStackTrace) {
            var2.printStackTrace();
         } else {
            System.out.println(var2.getMessage());
         }
      }

   }
}
