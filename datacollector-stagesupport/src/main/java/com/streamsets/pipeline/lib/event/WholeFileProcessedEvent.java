package com.streamsets.pipeline.lib.event;

import com.streamsets.pipeline.api.EventDef;
import com.streamsets.pipeline.api.EventFieldDef;

@EventDef(
   type = "wholeFileProcessed",
   description = "The destination generates a file closure event record when it closes an output file",
   version = 1
)
public class WholeFileProcessedEvent {
   public static final String WHOLE_FILE_WRITE_FINISH_EVENT = "wholeFileProcessed";
   public static final int VERSION = 1;
   @EventFieldDef(
      name = "sourceFileInfo",
      description = "A map of attributes about the original whole file that was processed. The attributes include: size - Size of the whole file in bytes. Includes a size attribute that provides the size of the whole file in bytes."
   )
   public static final String SOURCE_FILE_INFO = "sourceFileInfo";
   @EventFieldDef(
      name = "targetFileInfo",
      description = "A map of attributes about the whole file written to the destination. Includes information about the location of the processed whole file."
   )
   public static final String TARGET_FILE_INFO = "targetFileInfo";
   @EventFieldDef(
      name = "checksum",
      description = "Checksum generated for the written file. Included only when you configure the destination to include checksums in the event record.",
      optional = true
   )
   public static final String CHECKSUM = "checksum";
   @EventFieldDef(
      name = "checksumAlgorithm",
      description = "Algorithm used to generate the checksum. Included only when you configure the destination to include checksums in the event record.",
      optional = true
   )
   public static final String CHECKSUM_ALGORITHM = "checksumAlgorithm";
   public static final EventCreator FILE_TRANSFER_COMPLETE_EVENT = (new EventCreator.Builder("wholeFileProcessed", 1)).withRequiredField("sourceFileInfo").withRequiredField("targetFileInfo").withOptionalField("checksum").withOptionalField("checksumAlgorithm").build();
}
