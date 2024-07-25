package com.streamsets.pipeline.stage.destination.snowflake.internal;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.stage.lib.common.snowflake.SnowflakeConfigContext;
import java.nio.file.Path;

public class SnowflakeInternalStageConfigContext {
   private final String stageName;
   private final String stageSchema;
   private final String stageDatabase;
   private final String stageUrl;
   private final Path tempDir;
   private final SnowflakeConfigContext snowflakeConfigContext;
   private final int parallelUploads;
   private final boolean compressed;

   public static Builder builder() {
      return new Builder();
   }

   public SnowflakeInternalStageConfigContext(String stageName, String stageSchema, String stageDatabase, String stageUrl, Path tempDir, SnowflakeConfigContext snowflakeConfigContext, int parallelUploads, boolean compressed) {
      this.stageName = stageName;
      this.stageSchema = stageSchema;
      this.stageDatabase = stageDatabase;
      this.tempDir = tempDir;
      this.stageUrl = stageUrl;
      this.snowflakeConfigContext = snowflakeConfigContext;
      this.parallelUploads = parallelUploads;
      this.compressed = compressed;
   }

   public int getParallelUploads() {
      return this.parallelUploads;
   }

   public boolean isCompressed() {
      return this.compressed;
   }

   public String getStageSchema() {
      return this.stageSchema;
   }

   public String getStageDatabase() {
      return this.stageDatabase;
   }

   public String getStageUrl() {
      return this.stageUrl;
   }

   public SnowflakeConfigContext getSnowflakeConfigContext() {
      return this.snowflakeConfigContext;
   }

   public String getStageName() {
      return this.stageName;
   }

   public Path getTempDir() {
      return this.tempDir;
   }

   public static class Builder {
      private String stageName;
      private String stageSchema;
      private String stageDatabase;
      private String stageUrl;
      private Path tempDir;
      private SnowflakeConfigContext snowflakeConfigContext;
      private int parallelUploads;
      private boolean compressed;

      public Builder setStageName(String stageName) {
         this.stageName = stageName;
         return this;
      }

      public Builder setStageSchema(String stageSchema) {
         this.stageSchema = stageSchema;
         return this;
      }

      public Builder setStageDatabase(String stageDatabase) {
         this.stageDatabase = stageDatabase;
         return this;
      }

      public Builder setStageUrl(String stageUrl) {
         this.stageUrl = stageUrl;
         return this;
      }

      public Builder setParallelUploads(int parallelUploads) {
         this.parallelUploads = parallelUploads;
         return this;
      }

      public Builder setCompressed(boolean compressed) {
         this.compressed = compressed;
         return this;
      }

      public Builder setTemporaryDirectory(Path tempDir) {
         this.tempDir = tempDir;
         return this;
      }

      public Builder setSnowflakeConfigContext(SnowflakeConfigContext snowflakeConfigContext) {
         this.snowflakeConfigContext = snowflakeConfigContext;
         return this;
      }

      public SnowflakeInternalStageConfigContext build() {
         Preconditions.checkNotNull(this.stageName, "stageName cannot be NULL");
         Preconditions.checkNotNull(this.stageSchema, "stageSchema cannot be NULL");
         Preconditions.checkNotNull(this.stageDatabase, "stageDatabase cannot be NULL");
         Preconditions.checkNotNull(this.tempDir, "tempDir cannot be NULL");
         Preconditions.checkNotNull(this.snowflakeConfigContext, "snowflakeConfigContext cannot be NULL");
         return new SnowflakeInternalStageConfigContext(this.stageName, this.stageSchema, this.stageDatabase, this.stageUrl, this.tempDir, this.snowflakeConfigContext, this.parallelUploads, this.compressed);
      }
   }
}
