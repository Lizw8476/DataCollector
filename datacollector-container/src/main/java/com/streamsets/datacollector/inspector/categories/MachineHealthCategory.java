package com.streamsets.datacollector.inspector.categories;

import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.inspector.HealthCategory;
import com.streamsets.datacollector.inspector.model.HealthCategoryResult;
import com.streamsets.datacollector.inspector.model.HealthCheck;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.util.ProcessUtil;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.IOException;
import java.nio.file.FileStore;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang.exception.ExceptionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MachineHealthCategory implements HealthCategory {
   private static final Logger LOG = LoggerFactory.getLogger(MachineHealthCategory.class);
   private static long MB = 1048576L;

   public String getName() {
      return "Machine";
   }

   public HealthCategoryResult inspectHealth(HealthCategory.Context context) {
      HealthCategoryResult.Builder builder = new HealthCategoryResult.Builder(this);
      RuntimeInfo runtimeInfo = context.getRuntimeInfo();
      long unallocated = this.getUnallocatedSpace(runtimeInfo.getDataDir());
      builder.addHealthCheck("Data Dir Available Space", HealthCheck.Severity.higherIsBetter(unallocated, 1024L * MB, 100L * MB)).withValue(FileUtils.byteCountToDisplaySize(unallocated)).withDescription(Utils.format("Available space on filesystem hosting $DATA_DIR: {}", new Object[]{runtimeInfo.getDataDir()}));
      unallocated = this.getUnallocatedSpace(runtimeInfo.getDataDir());
      builder.addHealthCheck("Runtime Dir Available Space", HealthCheck.Severity.higherIsBetter(unallocated, 1024L * MB, 100L * MB)).withValue(FileUtils.byteCountToDisplaySize(unallocated)).withDescription(Utils.format("Available space on filesystem hosting $RUNTIME_DIR: {}", new Object[]{runtimeInfo.getRuntimeDir()}));
      unallocated = this.getUnallocatedSpace(runtimeInfo.getDataDir());
      builder.addHealthCheck("Log Dir Available Space", HealthCheck.Severity.higherIsBetter(unallocated, 1024L * MB, 100L * MB)).withValue(FileUtils.byteCountToDisplaySize(unallocated)).withDescription(Utils.format("Available space on filesystem hosting $LOG_DIR: {}", new Object[]{runtimeInfo.getLogDir()}));
      HealthCheck.Severity ulimitSeverity = HealthCheck.Severity.GREEN;
      String ulimitDetails = null;
      List ulimitCommand = ImmutableList.of("sh", "-c", "ulimit -n");
      ProcessUtil.Output ulimitOutput = ProcessUtil.executeCommandAndLoadOutput(ulimitCommand, 5L);
      int ulimit = -1;

      String sdcUser;
      try {
         sdcUser = ulimitOutput.stdout.trim();
         if (sdcUser.isEmpty()) {
            ulimitSeverity = HealthCheck.Severity.RED;
            ulimitDetails = "Ulimit command failed: " + String.join(" ", ulimitCommand) + "\n" + ulimitOutput.stderr;
         } else {
            ulimit = Integer.parseInt(ulimitOutput.stdout.trim());
            ulimitSeverity = ulimit >= 32768 ? HealthCheck.Severity.GREEN : HealthCheck.Severity.RED;
         }
      } catch (Throwable var14) {
         ulimitSeverity = HealthCheck.Severity.RED;
         ulimitDetails = "Ulimit command failed: " + String.join(" ", ulimitCommand) + "\n" + ExceptionUtils.getStackTrace(var14);
      }

      builder.addHealthCheck("File Descriptors", ulimitSeverity).withValue(ulimit != -1 ? ulimit : null).withDescription("Number of file descriptors a single application can keep open at the same time.").withDetails(ulimitDetails);
      sdcUser = System.getProperty("user.name");
      ProcessUtil.Output userProcessesOutput = ProcessUtil.executeCommandAndLoadOutput(ImmutableList.of("ps", "-u", sdcUser, "-U", sdcUser), 5L);
      int userProcesses = -1;
      if (!userProcessesOutput.success) {
         LOG.debug("Can't use ps -U -u: {}", userProcessesOutput.stderr);
         userProcessesOutput = ProcessUtil.executeCommandAndLoadOutput(ImmutableList.of("ps"), 5L);
      }

      if (userProcessesOutput.success && userProcessesOutput.stdout != null) {
         userProcesses = userProcessesOutput.stdout.split("\n").length;
      }

      builder.addHealthCheck("SDC User Processes", userProcesses == -1 ? HealthCheck.Severity.RED : HealthCheck.Severity.smallerIsBetter((long)userProcesses, 5L, 10L)).withValue(userProcesses == -1 ? null : userProcesses).withDescription("Number of processes that are started by the user that started this JVM instance ({}).", sdcUser).withDetails(userProcessesOutput);
      return builder.build();
   }

   public long getUnallocatedSpace(String directory) {
      try {
         Path path = Paths.get(directory);
         FileStore store = Files.getFileStore(path.getRoot());
         return store.getUnallocatedSpace();
      } catch (IOException var4) {
         return -1L;
      }
   }
}
