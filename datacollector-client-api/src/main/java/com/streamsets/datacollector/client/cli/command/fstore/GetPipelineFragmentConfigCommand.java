package com.streamsets.datacollector.client.cli.command.fstore;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.streamsets.datacollector.client.api.FragmentStoreApi;
import com.streamsets.datacollector.client.api.StoreApi;
import com.streamsets.datacollector.client.cli.command.BaseCommand;
import io.airlift.airline.Command;
import io.airlift.airline.Option;

@Command(
   name = "get-config",
   description = "Get PipelineFragment Configuration"
)
public class GetPipelineFragmentConfigCommand extends BaseCommand {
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
   @Option(
      name = {"--get"},
      description = "Get PipelineFragment Configuration or Info",
      allowedValues = {"info", "PipelineFragment"},
      required = false
   )
   public String get;

   public void run() {
      if (this.PipelineFragmentRev == null) {
         this.PipelineFragmentRev = "0";
      }

      if (this.get == null) {
         this.get = "PipelineFragment";
      }

      try {
         FragmentStoreApi storeApi = new FragmentStoreApi(this.getApiClient());
         ObjectMapper mapper = new ObjectMapper();
         mapper.configure(SerializationFeature.INDENT_OUTPUT, true);
         System.out.println(mapper.writeValueAsString(storeApi.getPipelineFragmentInfo(this.PipelineFragmentId, this.PipelineFragmentRev, this.get, false)));
      } catch (Exception var3) {
         if (this.printStackTrace) {
            var3.printStackTrace();
         } else {
            System.out.println(var3.getMessage());
         }
      }

   }
}
