package com.streamsets.datacollector.client.cli.command.store;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.streamsets.datacollector.client.api.StoreApi;
import com.streamsets.datacollector.client.cli.command.BaseCommand;
import io.airlift.airline.Command;
import io.airlift.airline.Option;

@Command(
   name = "create",
   description = "Create Pipeline Configuration"
)
public class CreatePipelineCommand extends BaseCommand {
   @Option(
      name = {"-n", "--name"},
      description = "Pipeline Title",
      required = true
   )
   public String pipelineTitle;
   @Option(
      name = {"-d", "--description"},
      description = "Pipeline Description",
      required = false
   )
   public String pipelineDescription;
   @Option(
      name = {"--autoGeneratePipelineId"},
      description = "Auto generate pipeline Id",
      required = false
   )
   public boolean autoGeneratePipelineId;

   public void run() {
      try {
         StoreApi storeApi = new StoreApi(this.getApiClient());
         ObjectMapper mapper = new ObjectMapper();
         mapper.configure(SerializationFeature.INDENT_OUTPUT, true);
         System.out.println(mapper.writeValueAsString(storeApi.createPipeline(this.pipelineTitle, this.pipelineDescription, this.autoGeneratePipelineId)));
      } catch (Exception var3) {
         if (this.printStackTrace) {
            var3.printStackTrace();
         } else {
            System.out.println(var3.getMessage());
         }
      }

   }
}
