package com.streamsets.datacollector.usagestats.cli;

import com.streamsets.datacollector.activation.Activation;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.main.RuntimeModule;
import com.streamsets.datacollector.usagestats.DCStatsCollectorTask;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.SysInfo;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import dagger.ObjectGraph;
import io.airlift.airline.Command;
import io.airlift.airline.Option;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.apache.commons.io.FileUtils;

@Command(
   name = "uploadTelemetry",
   description = "Upload Telemetry from an air-gapped deployment."
)
public class UploadTelemetry implements Runnable {
   @Option(
      name = {"-f", "--file"},
      description = "Path to stats.json to be uploaded.",
      required = true
   )
   public String filePath;

   public void run() {
      File file = new File(this.filePath);
      System.out.println(String.format("Uploading telemetry from %s", file.getAbsolutePath()));
      if (file.exists() && file.isFile()) {
         ObjectGraph dagger = ObjectGraph.create(new Object[]{RuntimeModule.class});
         DCStatsCollectorTask statsTask = new DCStatsCollectorTask((BuildInfo)dagger.get(BuildInfo.class), (RuntimeInfo)dagger.get(RuntimeInfo.class), (Configuration)dagger.get(Configuration.class), null, null, null);

         try {
            statsTask.reportTelemetryStats(FileUtils.readFileToString(file, StandardCharsets.UTF_8));
         } catch (IOException var5) {
            throw new RuntimeException(var5);
         }
      } else {
         throw new RuntimeException(String.format("ERROR: file %s must be a valid stats.json", file.getAbsolutePath()));
      }
   }
}
