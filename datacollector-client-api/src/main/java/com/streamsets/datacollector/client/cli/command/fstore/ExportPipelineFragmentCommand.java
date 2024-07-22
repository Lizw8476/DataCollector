package com.streamsets.datacollector.client.cli.command.fstore;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamsets.datacollector.client.ApiClient;
import com.streamsets.datacollector.client.api.FragmentStoreApi;
import com.streamsets.datacollector.client.api.StoreApi;
import com.streamsets.datacollector.client.cli.command.BaseCommand;
import com.streamsets.datacollector.client.model.PipelineFragmentEnvelopeJson;
import io.airlift.airline.Command;
import io.airlift.airline.Option;
import java.io.File;

@Command(
   name = "export",
   description = "Export PipelineFragment Configuration & Rules"
)
public class ExportPipelineFragmentCommand extends BaseCommand {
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
      if (this.PipelineFragmentRev == null) {
         this.PipelineFragmentRev = "0";
      }

      try {
         ApiClient apiClient = this.getApiClient();
         FragmentStoreApi storeApi = new FragmentStoreApi(this.getApiClient());
         ObjectMapper mapper = apiClient.getJson().getMapper();
         PipelineFragmentEnvelopeJson PipelineFragmentEnvelopeJson = storeApi.exportPipelineFragment(this.PipelineFragmentId, this.PipelineFragmentRev, false, this.includeLibraryDefinitions, this.includePlainTextCredentials);
         mapper.writeValue((File)(new File(this.fileName)), PipelineFragmentEnvelopeJson);
         System.out.println("Successfully exported PipelineFragment '" + this.PipelineFragmentId + "' to file - " + this.fileName);
      } catch (Exception var5) {
         if (this.printStackTrace) {
            var5.printStackTrace();
         } else {
            System.out.println(var5.getMessage());
         }
      }

   }
}
