package com.streamsets.pipeline.stage.origin.multikafka;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ToErrorContext;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.util.List;

public class CountingDefaultErrorRecordHandler implements ErrorRecordHandler {
   private final ErrorRecordHandler delegate;
   private int errorRecordCount = 0;

   public CountingDefaultErrorRecordHandler(Stage.Context context, ToErrorContext toError) {
      this.delegate = new DefaultErrorRecordHandler(context, toError);
   }

   public int getErrorRecordCount() {
      return this.errorRecordCount;
   }

   public void onError(ErrorCode errorCode, Object... params) {
      this.delegate.onError(errorCode, params);
   }

   public void onError(OnRecordErrorException error) {
      ++this.errorRecordCount;
      this.delegate.onError(error);
   }

   public void onError(List batch, StageException error) {
      this.errorRecordCount += batch.size();
      this.delegate.onError(batch, error);
   }
}
