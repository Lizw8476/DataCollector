package com.streamsets.datacollector.client.cli.command.store;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.streamsets.datacollector.client.api.StoreApi;
import com.streamsets.datacollector.client.cli.command.BaseCommand;
import io.airlift.airline.Command;
import io.airlift.airline.Option;

@Command(
   name = "delete-by-filtering",
   description = "Deletes filtered Pipelines"
)
public class DeletePipelinesByFilteringCommand extends BaseCommand {
   @Option(
      name = {"--filterText"},
      description = "Filter Text",
      required = false
   )
   public String filterText;
   @Option(
      name = {"--label"},
      description = "Pipeline Label",
      required = false
   )
   public String label;

   public void run() {
      try {
         StoreApi storeApi = new StoreApi(this.getApiClient());
         ObjectMapper mapper = new ObjectMapper();
         mapper.configure(SerializationFeature.INDENT_OUTPUT, true);
         System.out.println("Deleted below pipelines:");
         System.out.println(mapper.writeValueAsString(storeApi.deletePipelinesByFiltering(this.filterText, this.label)));
      } catch (Exception var3) {
         if (this.printStackTrace) {
            var3.printStackTrace();
         } else {
            System.out.println(var3.getMessage());
         }
      }

   }
}
