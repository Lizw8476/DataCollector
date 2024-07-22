package com.streamsets.datacollector.client.cli.command.manager;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.streamsets.datacollector.client.api.ManagerApi;
import com.streamsets.datacollector.client.cli.command.BaseCommand;
import io.airlift.airline.Command;
import io.airlift.airline.Option;

@Command(
   name = "get-committed-offsets",
   description = "Get Pipeline Committed Offsets"
)
public class GetCommittedOffsetsCommand extends BaseCommand {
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

   public void run() {
      if (this.pipelineRev == null) {
         this.pipelineRev = "0";
      }

      try {
         ManagerApi managerApi = new ManagerApi(this.getApiClient());
         ObjectMapper mapper = new ObjectMapper();
         mapper.configure(SerializationFeature.INDENT_OUTPUT, true);
         System.out.println(mapper.writeValueAsString(managerApi.getCommittedOffsets(this.pipelineId, this.pipelineRev)));
      } catch (Exception var3) {
         if (this.printStackTrace) {
            var3.printStackTrace();
         } else {
            System.out.println(var3.getMessage());
         }
      }

   }

   public static void main(String[] args) {
      GetCommittedOffsetsCommand committedOffsetsCommand = new GetCommittedOffsetsCommand();
      committedOffsetsCommand.pipelineId = "Samplecopydc30c633-6e46-4b3e-8dac-48e001841186";
      committedOffsetsCommand.sdcURL = "http://localhost:18630";
      committedOffsetsCommand.printStackTrace = true;
      committedOffsetsCommand.run();
   }
}
