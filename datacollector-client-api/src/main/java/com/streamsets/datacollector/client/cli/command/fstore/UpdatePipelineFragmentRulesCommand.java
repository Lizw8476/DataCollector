package com.streamsets.datacollector.client.cli.command.fstore;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.streamsets.datacollector.client.ApiClient;
import com.streamsets.datacollector.client.JSON;
import com.streamsets.datacollector.client.TypeRef;
import com.streamsets.datacollector.client.api.FragmentStoreApi;
import com.streamsets.datacollector.client.api.StoreApi;
import com.streamsets.datacollector.client.cli.command.BaseCommand;
import com.streamsets.datacollector.client.model.RuleDefinitionsJson;
import io.airlift.airline.Command;
import io.airlift.airline.Option;
import java.io.File;

@Command(
   name = "update-rules",
   description = "Update PipelineFragment Rules"
)
public class UpdatePipelineFragmentRulesCommand extends BaseCommand {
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
      name = {"-f", "--file"},
      description = "PipelineFragment Rules file name",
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
         RuleDefinitionsJson ruleDefinitionsJson = null;
         if (this.fileName != null) {
            JSON json = apiClient.getJson();
            TypeRef returnType = new TypeRef<RuleDefinitionsJson>() {
            };
            ruleDefinitionsJson = json.deserialize(new File(this.fileName), returnType);
            ObjectMapper mapper = new ObjectMapper();
            mapper.configure(SerializationFeature.INDENT_OUTPUT, true);
            System.out.println(mapper.writeValueAsString(storeApi.savePipelineFragmentRules(this.PipelineFragmentId, ruleDefinitionsJson, this.PipelineFragmentRev)));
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
