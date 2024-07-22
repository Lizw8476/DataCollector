package com.streamsets.datacollector.client.cli.command.fstore;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.streamsets.datacollector.client.api.FragmentStoreApi;
import com.streamsets.datacollector.client.api.StoreApi;
import com.streamsets.datacollector.client.cli.command.BaseCommand;
import io.airlift.airline.Command;
import io.airlift.airline.Option;

@Command(
   name = "get-rules",
   description = "Get PipelineFragment Rules"
)
public class GetPipelineFragmentRulesCommand extends BaseCommand {
   @Option(
      name = {"-n", "--name"},
      description = "PipelineFragment ID",
      required = true
   )
   public String PipelineFragmentId;
   @Option(
      name = {"-r", "--revision"},
      description = "PipelineFragment Revision",
      required = false
   )
   public String PipelineFragmentRev;

   public void run() {
      if (this.PipelineFragmentRev == null) {
         this.PipelineFragmentRev = "0";
      }

      try {
         FragmentStoreApi storeApi = new FragmentStoreApi(this.getApiClient());
         ObjectMapper mapper = new ObjectMapper();
         mapper.configure(SerializationFeature.INDENT_OUTPUT, true);
         System.out.println(mapper.writeValueAsString(storeApi.getPipelineFragmentRules(this.PipelineFragmentId, this.PipelineFragmentRev)));
      } catch (Exception var3) {
         if (this.printStackTrace) {
            var3.printStackTrace();
         } else {
            System.out.println(var3.getMessage());
         }
      }

   }
}
