package com.streamsets.datacollector.client.cli.command.store;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.streamsets.datacollector.client.ApiClient;
import com.streamsets.datacollector.client.JSON;
import com.streamsets.datacollector.client.TypeRef;
import com.streamsets.datacollector.client.api.StoreApi;
import com.streamsets.datacollector.client.cli.command.BaseCommand;
import com.streamsets.datacollector.client.model.RuleDefinitionsJson;
import io.airlift.airline.Command;
import io.airlift.airline.Option;
import java.io.File;

@Command(
   name = "update-rules",
   description = "Update Pipeline Rules"
)
public class UpdatePipelineRulesCommand extends BaseCommand {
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
      name = {"-f", "--file"},
      description = "Pipeline Rules file name",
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
         RuleDefinitionsJson ruleDefinitionsJson = null;
         if (this.fileName != null) {
            JSON json = apiClient.getJson();
            TypeRef returnType = new TypeRef<RuleDefinitionsJson>() {
            };
            ruleDefinitionsJson = json.deserialize(new File(this.fileName), returnType);
            ObjectMapper mapper = new ObjectMapper();
            mapper.configure(SerializationFeature.INDENT_OUTPUT, true);
            System.out.println(mapper.writeValueAsString(storeApi.savePipelineRules(this.pipelineId, ruleDefinitionsJson, this.pipelineRev)));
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
