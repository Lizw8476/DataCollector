package com.streamsets.datacollector.client.cli.command.manager;

import com.streamsets.datacollector.client.api.ManagerApi;
import com.streamsets.datacollector.client.cli.command.BaseCommand;
import io.airlift.airline.Command;
import io.airlift.airline.Option;

@Command(
   name = "snapshot-capture",
   description = "Capture Snapshot"
)
public class SnapshotCaptureCommand extends BaseCommand {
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
   @Option(
      name = {"-l", "--snapshot-label"},
      description = "Snapshot Label",
      required = false
   )
   public String snapshotLabel;
   @Option(
      name = {"-b", "--batches"},
      description = "Number of batches",
      required = false
   )
   public int batches;
   @Option(
      name = {"-B", "--batch-size"},
      description = "Batch Size",
      required = false
   )
   public int batchSize;

   public void run() {
      if (this.pipelineRev == null) {
         this.pipelineRev = "0";
      }

      if (this.batches == 0) {
         this.batches = 1;
      }

      if (this.batchSize == 0) {
         this.batchSize = 10;
      }

      if (this.snapshotLabel == null) {
         this.snapshotLabel = this.snapshotName;
      }

      try {
         ManagerApi managerApi = new ManagerApi(this.getApiClient());
         managerApi.captureSnapshot(this.pipelineId, this.snapshotName, this.snapshotLabel, this.pipelineRev, this.batches, this.batchSize);
         System.out.println("Capture Snapshot command executed successfully");
      } catch (Exception var2) {
         if (this.printStackTrace) {
            var2.printStackTrace();
         } else {
            System.out.println(var2.getMessage());
         }
      }

   }
}
