package com.streamsets.datacollector.client.cli.command.fstore;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.streamsets.datacollector.client.api.FragmentStoreApi;
import com.streamsets.datacollector.client.api.StoreApi;
import com.streamsets.datacollector.client.cli.command.BaseCommand;
import io.airlift.airline.Command;
import io.airlift.airline.Option;

@Command(
   name = "create",
   description = "Create PipelineFragment Configuration"
)
public class CreatePipelineFragmentCommand extends BaseCommand {
   @Option(
      name = {"-n", "--name"},
      description = "PipelineFragment Title",
      required = true
   )
   public String PipelineFragmentTitle;
   @Option(
      name = {"-d", "--description"},
      description = "PipelineFragment Description",
      required = false
   )
   public String PipelineFragmentDescription;
   @Option(
      name = {"--autoGeneratePipelineFragmentId"},
      description = "Auto generate PipelineFragment Id",
      required = false
   )
   public boolean autoGeneratePipelineFragmentId;

   public void run() {
      try {
         FragmentStoreApi storeApi = new FragmentStoreApi(this.getApiClient());
         ObjectMapper mapper = new ObjectMapper();
         mapper.configure(SerializationFeature.INDENT_OUTPUT, true);
         System.out.println(mapper.writeValueAsString(storeApi.createPipelineFragment(this.PipelineFragmentTitle, this.PipelineFragmentDescription, this.autoGeneratePipelineFragmentId)));
      } catch (Exception var3) {
         if (this.printStackTrace) {
            var3.printStackTrace();
         } else {
            System.out.println(var3.getMessage());
         }
      }

   }
}
