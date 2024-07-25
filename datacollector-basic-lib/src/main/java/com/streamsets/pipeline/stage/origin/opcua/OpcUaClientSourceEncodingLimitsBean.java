package com.streamsets.pipeline.stage.origin.opcua;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class OpcUaClientSourceEncodingLimitsBean {
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Max Chunk Size",
      description = "The maximum size of a single chunk. Must be greater than or equal to 8192",
      defaultValue = "65536",
      displayPosition = 10,
      displayMode = DisplayMode.ADVANCED,
      min = 8192L,
      group = "ENCODING_LIMITS"
   )
   public int maxChunkSize = 65536;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Max Chunk Count",
      description = "The maximum number of chunks that a message can break down into.",
      defaultValue = "32",
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED,
      min = 0L,
      group = "ENCODING_LIMITS"
   )
   public int maxChunkCount = 32;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Max Message Size",
      description = "The maximum size of a message after all chunks have been assembled. Default value Max Chunk Size *  Max Chunk Count = (2mb)",
      defaultValue = "2097152",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED,
      min = 8192L,
      group = "ENCODING_LIMITS"
   )
   public int maxMessageSize = 2097152;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Max Recursion Depth",
      description = "Maximum recursion depth",
      defaultValue = "128",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED,
      min = 0L,
      group = "ENCODING_LIMITS"
   )
   public int maxRecursionDepth = 2097152;
}
