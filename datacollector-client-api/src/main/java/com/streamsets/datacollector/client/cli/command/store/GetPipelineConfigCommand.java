package com.streamsets.datacollector.client.cli.command.store;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.streamsets.datacollector.client.api.StoreApi;
import com.streamsets.datacollector.client.cli.command.BaseCommand;
import io.airlift.airline.Command;
import io.airlift.airline.Option;

@Command(
   name = "get-config",
   description = "Get Pipeline Configuration"
)
public class GetPipelineConfigCommand extends BaseCommand {
   @Option(
      name = {"-n", "--name"},
      description = "Pipeline ID",
      required = true
   )
   public String pipelineId;
   @Option(
      name = {"-r", "--revision"},
      description = "Pipeline Revision",
      required = false
   )
   public String pipelineRev;
   @Option(
      name = {"--get"},
      description = "Get Pipeline Configuration or Info",
      allowedValues = {"info", "pipeline"},
      required = false
   )
   public String get;

   public void run() {
      if (this.pipelineRev == null) {
         this.pipelineRev = "0";
      }

      if (this.get == null) {
         this.get = "pipeline";
      }

      try {
         StoreApi storeApi = new StoreApi(this.getApiClient());
         ObjectMapper mapper = new ObjectMapper();
         mapper.configure(SerializationFeature.INDENT_OUTPUT, true);
         System.out.println(mapper.writeValueAsString(storeApi.getPipelineInfo(this.pipelineId, this.pipelineRev, this.get, false)));
      } catch (Exception var3) {
         if (this.printStackTrace) {
            var3.printStackTrace();
         } else {
            System.out.println(var3.getMessage());
         }
      }

   }
}
