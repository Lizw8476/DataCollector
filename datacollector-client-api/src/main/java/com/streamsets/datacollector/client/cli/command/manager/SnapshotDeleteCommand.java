package com.streamsets.datacollector.client.cli.command.manager;

import com.streamsets.datacollector.client.api.ManagerApi;
import com.streamsets.datacollector.client.cli.command.BaseCommand;
import io.airlift.airline.Command;
import io.airlift.airline.Option;

@Command(
   name = "snapshot-delete",
   description = "Delete Snapshot"
)
public class SnapshotDeleteCommand extends BaseCommand {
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
      name = {"-s", "--snapshot-name"},
      description = "Snapshot Name",
      required = true
   )
   public String snapshotName;

   public void run() {
      if (this.pipelineRev == null) {
         this.pipelineRev = "0";
      }

      try {
         ManagerApi managerApi = new ManagerApi(this.getApiClient());
         managerApi.deleteSnapshot(this.pipelineId, this.snapshotName, this.pipelineRev);
         System.out.println("Deleted Snapshot successfully");
      } catch (Exception var2) {
         if (this.printStackTrace) {
            var2.printStackTrace();
         } else {
            System.out.println(var2.getMessage());
         }
      }

   }
}
