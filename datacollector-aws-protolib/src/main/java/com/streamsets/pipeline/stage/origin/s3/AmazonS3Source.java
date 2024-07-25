package com.streamsets.pipeline.stage.origin.s3;

import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageException;
import java.util.Map;

public interface AmazonS3Source {
   void handleOffset(Map var1, PushSource.Context var2) throws StageException;

   void updateOffset(Integer var1, S3Offset var2);

   S3Offset getOffset(Integer var1);

   S3Offset getLatestOffset();

   long incrementNoMoreDataRecordCount();

   long incrementNoMoreDataErrorCount();

   long incrementNoMoreDataFileCount();

   long incrementFileFinishedRecordCounter(String var1);

   long incrementFileFinishedErrorCounter(String var1);

   boolean sendNoMoreDataEvent(BatchContext var1);

   void restartNoMoreDataEvent();

   void sendNewFileEvent(String var1, BatchContext var2);

   void sendFileFinishedEvent(String var1, BatchContext var2);
}
