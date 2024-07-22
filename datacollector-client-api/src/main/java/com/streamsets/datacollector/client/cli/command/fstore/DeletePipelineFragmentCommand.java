package com.streamsets.datacollector.client.cli.command.fstore;

import com.streamsets.datacollector.client.api.FragmentStoreApi;
import com.streamsets.datacollector.client.api.StoreApi;
import com.streamsets.datacollector.client.cli.command.BaseCommand;
import io.airlift.airline.Command;
import io.airlift.airline.Option;

@Command(
   name = "delete",
   description = "Delete PipelineFragment Configuration & Rules"
)
public class DeletePipelineFragmentCommand extends BaseCommand {
   @Option(
      name = {"-n", "--name"},
      description = "PipelineFragment ID",
      required = true
   )
   public String PipelineFragmentId;

   public void run() {
      try {
         FragmentStoreApi storeApi = new FragmentStoreApi(this.getApiClient());
         storeApi.deletePipelineFragment(this.PipelineFragmentId);
         System.out.println("Deleted PipelineFragment - '" + this.PipelineFragmentId + "' successfully");
      } catch (Exception var2) {
         if (this.printStackTrace) {
            var2.printStackTrace();
         } else {
            System.out.println(var2.getMessage());
         }
      }

   }
}
