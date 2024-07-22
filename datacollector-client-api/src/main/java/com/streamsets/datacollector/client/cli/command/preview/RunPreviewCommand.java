package com.streamsets.datacollector.client.cli.command.preview;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.streamsets.datacollector.client.api.PreviewApi;
import com.streamsets.datacollector.client.cli.command.BaseCommand;
import io.airlift.airline.Command;
import io.airlift.airline.Option;
import java.util.Collections;

@Command(
   name = "run",
   description = "Run Preview"
)
public class RunPreviewCommand extends BaseCommand {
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
      name = {"-s", "--skipTargets"},
      description = "Skip Targets",
      required = false
   )
   public boolean skipTargets;

   public void run() {
      if (this.pipelineRev == null) {
         this.pipelineRev = "0";
      }

      try {
         PreviewApi previewApi = new PreviewApi(this.getApiClient());
         ObjectMapper mapper = new ObjectMapper();
         mapper.configure(SerializationFeature.INDENT_OUTPUT, true);
         System.out.println(mapper.writeValueAsString(previewApi.previewWithOverride(this.pipelineId, Collections.emptyList(), this.pipelineRev, 10, 1, this.skipTargets, null, null)));
      } catch (Exception var3) {
         if (this.printStackTrace) {
            var3.printStackTrace();
         } else {
            System.out.println(var3.getMessage());
         }
      }

   }
}
