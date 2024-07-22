package com.streamsets.pipeline.api.impl;

public final class PipelineUtils {
   PipelineUtils() {
   }

   public static String escapedPipelineName(String pipelineName) {
      return pipelineName.replaceAll(" ", ".");
   }
}
