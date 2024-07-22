package com.streamsets.datacollector.client.cli.command.manager;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.streamsets.datacollector.client.api.ManagerApi;
import com.streamsets.datacollector.client.cli.command.BaseCommand;
import io.airlift.airline.Command;
import io.airlift.airline.Option;

@Command(
   name = "error-messages",
   description = "Get Error Messages"
)
public class ErrorMessagesCommand extends BaseCommand {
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
      name = {"-s", "--stage-instance-name"},
      description = "Stage Instance Name",
      required = true
   )
   public String stageInstanceName;
   @Option(
      name = {"-S", "--size"},
      description = "Size of error records to return",
      required = false
   )
   public int size;

   public void run() {
      if (this.pipelineRev == null) {
         this.pipelineRev = "0";
      }

      if (this.size == 0) {
         this.size = 10;
      }

      try {
         ManagerApi managerApi = new ManagerApi(this.getApiClient());
         ObjectMapper mapper = new ObjectMapper();
         mapper.configure(SerializationFeature.INDENT_OUTPUT, true);
         System.out.println(mapper.writeValueAsString(managerApi.getErrorMessages(this.pipelineId, this.pipelineRev, this.stageInstanceName, this.size)));
      } catch (Exception var3) {
         if (this.printStackTrace) {
            var3.printStackTrace();
         } else {
            System.out.println(var3.getMessage());
         }
      }

   }
}
