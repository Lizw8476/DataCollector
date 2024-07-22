package com.streamsets.datacollector.client.cli.command.store;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.streamsets.datacollector.client.ApiClient;
import com.streamsets.datacollector.client.JSON;
import com.streamsets.datacollector.client.TypeRef;
import com.streamsets.datacollector.client.api.StoreApi;
import com.streamsets.datacollector.client.cli.command.BaseCommand;
import com.streamsets.datacollector.client.model.PipelineConfigurationJson;
import io.airlift.airline.Command;
import io.airlift.airline.Option;
import java.io.File;

@Command(
   name = "update-config",
   description = "Update Pipeline Configuration"
)
public class UpdatePipelineConfigCommand extends BaseCommand {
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
      name = {"-d", "--description"},
      description = "Pipeline Description",
      required = false
   )
   public String pipelineDescription;
   @Option(
      name = {"-f", "--file"},
      description = "Pipeline Configuration file name",
      required = true
   )
   public String fileName;

   public void run() {
      if (this.pipelineRev == null) {
         this.pipelineRev = "0";
      }

      try {
         ApiClient apiClient = this.getApiClient();
         StoreApi storeApi = new StoreApi(apiClient);
         PipelineConfigurationJson pipelineConfigurationJson = null;
         if (this.fileName != null) {
            JSON json = apiClient.getJson();
            TypeRef returnType = new TypeRef<PipelineConfigurationJson>() {
            };
            pipelineConfigurationJson = json.deserialize(new File(this.fileName), returnType);
            ObjectMapper mapper = new ObjectMapper();
            mapper.configure(SerializationFeature.INDENT_OUTPUT, true);
            System.out.println(mapper.writeValueAsString(storeApi.savePipeline(this.pipelineId, pipelineConfigurationJson, this.pipelineRev, this.pipelineDescription)));
         }
      } catch (Exception var7) {
         if (this.printStackTrace) {
            var7.printStackTrace();
         } else {
            System.out.println(var7.getMessage());
         }
      }

   }
}
