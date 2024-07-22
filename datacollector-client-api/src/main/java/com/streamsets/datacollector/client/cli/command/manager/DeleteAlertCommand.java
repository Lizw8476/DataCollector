package com.streamsets.datacollector.client.cli.command.manager;

import com.streamsets.datacollector.client.api.ManagerApi;
import com.streamsets.datacollector.client.cli.command.BaseCommand;
import io.airlift.airline.Command;
import io.airlift.airline.Option;

@Command(
   name = "delete-alert",
   description = "Delete Alert"
)
public class DeleteAlertCommand extends BaseCommand {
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
      name = {"-R", "--rule-id"},
      description = "Rule ID",
      required = true
   )
   public String ruleId;

   public void run() {
      try {
         ManagerApi managerApi = new ManagerApi(this.getApiClient());
         boolean deleted = managerApi.deleteAlert(this.pipelineId, this.pipelineRev, this.ruleId);
         if (deleted) {
            System.out.println("Successfully deleted alert");
         } else {
            System.out.println("Failed to deleted alert");
         }
      } catch (Exception var3) {
         if (this.printStackTrace) {
            var3.printStackTrace();
         } else {
            System.out.println(var3.getMessage());
         }
      }

   }
}
