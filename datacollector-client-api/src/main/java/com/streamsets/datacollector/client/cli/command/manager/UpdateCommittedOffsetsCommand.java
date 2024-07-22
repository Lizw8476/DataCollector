package com.streamsets.datacollector.client.cli.command.manager;

import com.streamsets.datacollector.client.ApiClient;
import com.streamsets.datacollector.client.JSON;
import com.streamsets.datacollector.client.TypeRef;
import com.streamsets.datacollector.client.api.ManagerApi;
import com.streamsets.datacollector.client.cli.command.BaseCommand;
import com.streamsets.datacollector.client.model.SourceOffsetJson;
import io.airlift.airline.Command;
import io.airlift.airline.Option;
import java.io.File;

@Command(
   name = "update-committed-offsets",
   description = "Update Pipeline Committed Offsets"
)
public class UpdateCommittedOffsetsCommand extends BaseCommand {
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
      description = "Pipeline Committed Offsets file name",
      required = true
   )
   public String fileName;

   public void run() {
      if (this.pipelineRev == null) {
         this.pipelineRev = "0";
      }

      try {
         ApiClient apiClient = this.getApiClient();
         ManagerApi managerApi = new ManagerApi(apiClient);
         SourceOffsetJson sourceOffsetJson = null;
         if (this.fileName != null) {
            JSON json = apiClient.getJson();
            TypeRef returnType = new TypeRef<SourceOffsetJson>() {
            };
            sourceOffsetJson = json.deserialize(new File(this.fileName), returnType);
            managerApi.updateCommittedOffsets(this.pipelineId, this.pipelineRev, sourceOffsetJson);
            System.out.println("Updated Pipeline Committed Offsets successfully");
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
