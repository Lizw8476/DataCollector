package com.streamsets.pipeline.stage.destination.hdfs.metadataexecutor;

import com.streamsets.pipeline.lib.event.EventCreator;

public class HdfsMetadataExecutorEvents {
   public static EventCreator FILE_CHANGED = (new EventCreator.Builder("file-changed", 1)).withRequiredField("filepath").withRequiredField("filename").build();
   public static EventCreator FILE_CREATED = (new EventCreator.Builder("file-created", 1)).withRequiredField("filepath").withRequiredField("filename").build();
   public static EventCreator FILE_REMOVED = (new EventCreator.Builder("file-removed", 1)).withRequiredField("filepath").withRequiredField("filename").build();
}
