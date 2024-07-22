package com.streamsets.datacollector.client.cli.command.fstore;

import com.streamsets.datacollector.client.ApiClient;
import com.streamsets.datacollector.client.JSON;
import com.streamsets.datacollector.client.TypeRef;
import com.streamsets.datacollector.client.api.FragmentStoreApi;
import com.streamsets.datacollector.client.api.StoreApi;
import com.streamsets.datacollector.client.cli.command.BaseCommand;
import com.streamsets.datacollector.client.model.PipelineFragmentEnvelopeJson;
import io.airlift.airline.Command;
import io.airlift.airline.Option;
import java.io.File;

@Command(
   name = "import",
   description = "Import PipelineFragment Configuration & Rules"
)
public class ImportPipelineFragmentCommand extends BaseCommand {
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
      name = {"-f", "--file"},
      description = "Import file name",
      required = true
   )
   public String fileName;
   @Option(
      name = {"-o", "--overwrite"},
      description = "Overwrite if PipelineFragment with name already exists",
      required = false
   )
   public boolean overwrite;
   @Option(
      name = {"--autoGeneratePipelineFragmentId"},
      description = "Auto generate PipelineFragment Id",
      required = false
   )
   public boolean autoGeneratePipelineFragmentId;

   public void run() {
      try {
         ApiClient apiClient = this.getApiClient();
         FragmentStoreApi storeApi = new FragmentStoreApi(this.getApiClient());
         if (this.fileName != null) {
            JSON json = apiClient.getJson();
            TypeRef returnType = new TypeRef<PipelineFragmentEnvelopeJson>() {
            };
            PipelineFragmentEnvelopeJson PipelineFragmentEnvelopeJson = json.deserialize(new File(this.fileName), returnType);
            storeApi.importPipelineFragment(this.PipelineFragmentTitle, "0", this.overwrite, this.autoGeneratePipelineFragmentId, false, false, PipelineFragmentEnvelopeJson);
            System.out.println("Successfully imported from file '" + this.fileName + "' to PipelineFragment - " + this.PipelineFragmentTitle);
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
