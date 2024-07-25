package com.streamsets.datacollector.restapi;

import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.main.RuntimeInfo;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.util.List;
import javax.ws.rs.WebApplicationException;
import javax.ws.rs.core.StreamingOutput;

public class EdgeExecutableStreamingOutput implements StreamingOutput {
   private static final String EDGE_DIST_DIR = "/edge-binaries/";
   private static final String TAR_FILE_PREFIX = "streamsets-datacollector-edge-";
   private final File edgeTarFile;
   private final List<PipelineConfiguration> pipelineConfigurationList;
   private final EdgeArchiveType edgeArchiveType;

   EdgeExecutableStreamingOutput(RuntimeInfo runtimeInfo, String edgeOs, String edgeArch, List<PipelineConfiguration> pipelineConfigurationList) {
      if (edgeOs.equalsIgnoreCase("windows")) {
         this.edgeArchiveType = EdgeArchiveType.ZIP;
      } else {
         this.edgeArchiveType = EdgeArchiveType.TAR;
      }

      String endsWith = "-" + edgeOs + "-" + edgeArch + this.edgeArchiveType.getFileSuffix();
      File dir = new File(runtimeInfo.getRuntimeDir() + "/edge-binaries/");
      File[] files = dir.listFiles((dir1, name) -> {
         return name.startsWith("streamsets-datacollector-edge-") && name.endsWith(endsWith);
      });
      if (files != null && files.length == 1) {
         this.edgeTarFile = files[0];
         this.pipelineConfigurationList = pipelineConfigurationList;
      } else {
         throw new RuntimeException("Executable file not found");
      }
   }

   public void write(OutputStream output) throws IOException, WebApplicationException {
      Object edgeArchiveBuilder;
      switch (this.edgeArchiveType) {
         case TAR:
            edgeArchiveBuilder = new TarEdgeArchiveBuilder();
            break;
         case ZIP:
            edgeArchiveBuilder = new ZipEdgeArchiveBuilder();
            break;
         default:
            throw new IllegalArgumentException("Unsupported edge archive type: " + this.edgeArchiveType.name());
      }

      ((EdgeArchiveBuilder)edgeArchiveBuilder).archive(this.edgeTarFile).to(output).with(this.pipelineConfigurationList).finish();
   }

   public String getFileName() {
      return this.edgeTarFile.getName();
   }
}
