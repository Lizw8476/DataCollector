package com.streamsets.datacollector.restapi;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.util.List;

public abstract class EdgeArchiveBuilder {
   protected File edgeArchive;
   protected OutputStream outputStream;
   protected List pipelineConfigurationList;

   public EdgeArchiveBuilder archive(File edgeArchive) {
      this.edgeArchive = edgeArchive;
      return this;
   }

   public EdgeArchiveBuilder to(OutputStream outputStream) {
      this.outputStream = outputStream;
      return this;
   }

   public EdgeArchiveBuilder with(List pipelineConfigurationList) {
      this.pipelineConfigurationList = pipelineConfigurationList;
      return this;
   }

   public abstract void finish() throws IOException;
}
