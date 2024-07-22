package com.streamsets.datacollector.client.cli.command.store;

import com.streamsets.datacollector.client.ApiClient;
import com.streamsets.datacollector.client.JSON;
import com.streamsets.datacollector.client.TypeRef;
import com.streamsets.datacollector.client.api.StoreApi;
import com.streamsets.datacollector.client.cli.command.BaseCommand;
import com.streamsets.datacollector.client.model.PipelineEnvelopeJson;
import io.airlift.airline.Command;
import io.airlift.airline.Option;
import java.io.File;

@Command(
   name = "import",
   description = "Import Pipeline Configuration & Rules"
)
public class ImportPipelineCommand extends BaseCommand {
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
      name = {"-f", "--file"},
      description = "Import file name",
      required = true
   )
   public String fileName;
   @Option(
      name = {"-o", "--overwrite"},
      description = "Overwrite if pipeline with name already exists",
      required = false
   )
   public boolean overwrite;
   @Option(
      name = {"--autoGeneratePipelineId"},
      description = "Auto generate pipeline Id",
      required = false
   )
   public boolean autoGeneratePipelineId;

   public void run() {
      try {
         ApiClient apiClient = this.getApiClient();
         StoreApi storeApi = new StoreApi(apiClient);
         if (this.fileName != null) {
            JSON json = apiClient.getJson();
            TypeRef returnType = new TypeRef<PipelineEnvelopeJson>() {
            };
            PipelineEnvelopeJson pipelineEnvelopeJson = json.deserialize(new File(this.fileName), returnType);
            storeApi.importPipeline(this.pipelineTitle, "0", this.overwrite, this.autoGeneratePipelineId, false, false, pipelineEnvelopeJson);
            System.out.println("Successfully imported from file '" + this.fileName + "' to pipeline - " + this.pipelineTitle);
         }
      } catch (Exception var6) {
         if (this.printStackTrace) {
            var6.printStackTrace();
         } else {
            System.out.println(var6.getMessage());
         }
      }

   }
}
