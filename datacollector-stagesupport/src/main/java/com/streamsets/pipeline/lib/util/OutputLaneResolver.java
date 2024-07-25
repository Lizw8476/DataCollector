package com.streamsets.pipeline.lib.util;

import java.util.List;
import java.util.Optional;

public class OutputLaneResolver {
   public static String resolve(List<String> stageOutputLanes, String outputLane) throws IllegalStateException {
      Optional<String> maybeOutputLane = stageOutputLanes.stream().filter((lane) -> {
         return lane.endsWith(outputLane);
      }).findAny();
      return maybeOutputLane.orElseThrow(() -> {
         return new IllegalStateException("Unable to resolve output lane: " + outputLane);
      });
   }
}
