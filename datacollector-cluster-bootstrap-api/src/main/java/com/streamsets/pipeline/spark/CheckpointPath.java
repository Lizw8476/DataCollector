package com.streamsets.pipeline.spark;

import com.streamsets.pipeline.Utils;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class CheckpointPath {
   private final String checkPointPath;

   private CheckpointPath(String checkPointPath) {
      this.checkPointPath = checkPointPath;
   }

   public String getPath() {
      return this.checkPointPath;
   }

   static String encode(String s) {
      try {
         return URLEncoder.encode(s, StandardCharsets.UTF_8.name());
      } catch (UnsupportedEncodingException var2) {
         throw new IllegalStateException("Could not find UTF-8: " + var2, var2);
      }
   }

   // $FF: synthetic method
   CheckpointPath(String x0, Object x1) {
      this(x0);
   }

   public static class Builder {
      private final String baseCheckpointDir;
      private String sdcId;
      private String topic;
      private String consumerGroup;
      private String pipelineName;

      Builder(String baseCheckpointDir) {
         this.baseCheckpointDir = baseCheckpointDir;
      }

      public Builder sdcId(String sdcId) {
         this.sdcId = sdcId;
         return this;
      }

      public Builder topic(String topic) {
         this.topic = CheckpointPath.encode(topic);
         return this;
      }

      public Builder consumerGroup(String consumerGroup) {
         this.consumerGroup = CheckpointPath.encode(consumerGroup);
         return this;
      }

      public Builder pipelineName(String pipelineName) {
         this.pipelineName = CheckpointPath.encode(pipelineName);
         return this;
      }

      public CheckpointPath build() {
         return new CheckpointPath(this.buildString());
      }

      private String buildString() {
         Utils.checkArgument(this.baseCheckpointDir != null && !this.baseCheckpointDir.isEmpty(), "Checkpoint base dir: '{}' cannot be null or empty", this.baseCheckpointDir);
         Utils.checkArgument(this.pipelineName != null && !this.pipelineName.isEmpty(), "Pipeline Name: '{}' cannot be null or empty", this.pipelineName);
         Utils.checkArgument(this.sdcId != null && !this.sdcId.isEmpty(), "SDC Id: '{}' cannot be null or empty", this.sdcId);
         Utils.checkArgument(this.topic != null && !this.topic.isEmpty(), "Topic: '{}' cannot be null or empty", this.topic);
         Utils.checkArgument(this.consumerGroup != null && !this.consumerGroup.isEmpty(), "ConsumerGroup: '{}' cannot be null or empty", this.consumerGroup);
         StringBuilder sb = new StringBuilder();
         sb.append(this.baseCheckpointDir).append("/").append(this.sdcId).append("/").append(this.topic).append("/").append(this.consumerGroup).append("/").append(this.pipelineName);
         return sb.toString();
      }
   }
}
