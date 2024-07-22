package com.streamsets.datacollector.client.cli.command.store;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamsets.datacollector.client.ApiClient;
import com.streamsets.datacollector.client.api.StoreApi;
import com.streamsets.datacollector.client.cli.command.BaseCommand;
import com.streamsets.datacollector.client.model.PipelineEnvelopeJson;
import io.airlift.airline.Command;
import io.airlift.airline.Option;
import java.io.File;

@Command(
   name = "export",
   description = "Export Pipeline Configuration & Rules"
)
public class ExportPipelineCommand extends BaseCommand {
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
      name = {"-i", "--includeLibraryDefinitions"},
      description = "Include Library Definitions",
      required = false
   )
   public boolean includeLibraryDefinitions;
   @Option(
      name = {"-p", "--includePlainTextCredentials"},
      description = "Include Plain Text Credentials"
   )
   public boolean includePlainTextCredentials = true;
   @Option(
      name = {"-f", "--file"},
      description = "Export file name",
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
         ObjectMapper mapper = apiClient.getJson().getMapper();
         PipelineEnvelopeJson pipelineEnvelopeJson = storeApi.exportPipeline(this.pipelineId, this.pipelineRev, false, this.includeLibraryDefinitions, this.includePlainTextCredentials);
         mapper.writeValue((File)(new File(this.fileName)), pipelineEnvelopeJson);
         System.out.println("Successfully exported pipeline '" + this.pipelineId + "' to file - " + this.fileName);
      } catch (Exception var5) {
         if (this.printStackTrace) {
            var5.printStackTrace();
         } else {
            System.out.println(var5.getMessage());
         }
      }

   }
}
