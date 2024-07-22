package com.streamsets.datacollector.client.cli.command.manager;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.streamsets.datacollector.client.ApiClient;
import com.streamsets.datacollector.client.JSON;
import com.streamsets.datacollector.client.TypeRef;
import com.streamsets.datacollector.client.api.ManagerApi;
import com.streamsets.datacollector.client.cli.command.BaseCommand;
import io.airlift.airline.Command;
import io.airlift.airline.Option;
import java.util.Map;

@Command(
   name = "start",
   description = "Start Pipeline"
)
public class StartPipelineCommand extends BaseCommand {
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
      name = {"-R", "--runtimeParameters"},
      description = "Runtime Parameters",
      required = false
   )
   public String runtimeParametersString;

   public void run() {
      if (this.pipelineRev == null) {
         this.pipelineRev = "0";
      }

      Map runtimeParameters = null;

      try {
         ApiClient apiClient = this.getApiClient();
         ManagerApi managerApi = new ManagerApi(apiClient);
         if (this.runtimeParametersString != null && this.runtimeParametersString.trim().length() > 0) {
            JSON json = apiClient.getJson();
            TypeRef returnType = new TypeRef<Map<String, Object>>() {};

            runtimeParameters = (Map)json.deserialize(this.runtimeParametersString, returnType);
         }

         ObjectMapper mapper = new ObjectMapper();
         mapper.configure(SerializationFeature.INDENT_OUTPUT, true);
         System.out.println(mapper.writeValueAsString(managerApi.startPipeline(this.pipelineId, this.pipelineRev, runtimeParameters)));
      } catch (Exception var6) {
         if (this.printStackTrace) {
            var6.printStackTrace();
         } else {
            System.out.println(var6.getMessage());
         }
      }

   }
}
