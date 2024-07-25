package com.streamsets.pipeline.stage.lib.aws;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;

@LimitedPrivate
@Unstable
public class TransferManagerConfig {
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "10",
      label = "Thread Pool Size For Parallel Uploads",
      description = "Size of thread pool to use when making requests to Amazon S3",
      displayPosition = 8010,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED"
   )
   public int threadPoolSize = 10;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "268435456",
      label = "Multipart Upload Threshold",
      description = "Size threshold in bytes for when to use multipart uploads",
      displayPosition = 8020,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED"
   )
   public long multipartUploadThreshold = 16777216L;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "5242880",
      label = "Minimum Upload Part Size",
      description = "Minimum part size in bytes for upload parts",
      displayPosition = 8030,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED"
   )
   public long minimumUploadPartSize = 5242880L;
}
