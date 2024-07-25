package com.streamsets.pipeline.stage.common;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.OnRecordError;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.ToErrorContext;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.Iterator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DefaultErrorRecordHandler implements ErrorRecordHandler {
   private static final Logger LOG = LoggerFactory.getLogger(DefaultErrorRecordHandler.class);
   private final ToErrorContext toError;
   private final Stage.Context context;
   private final OnRecordError onRecordError;

   public DefaultErrorRecordHandler(OnRecordError onRecordError, Stage.Context context, ToErrorContext toError) {
      this.context = context;
      this.toError = toError;
      this.onRecordError = onRecordError;
   }

   public DefaultErrorRecordHandler(Stage.Context context, ToErrorContext toError) {
      this(context.getOnErrorRecord(), context, toError);
   }

   public DefaultErrorRecordHandler(Source.Context context) {
      this(context, context);
   }

   public DefaultErrorRecordHandler(Processor.Context context) {
      this(context, context);
   }

   public DefaultErrorRecordHandler(Target.Context context) {
      this(context, context);
   }

   public void onError(ErrorCode errorCode, Object... params) throws StageException {
      this.validateGetOnErrorRecord(null, errorCode, params);
      switch (this.onRecordError) {
         case TO_ERROR:
            this.context.reportError(errorCode, params);
         case DISCARD:
            return;
         case STOP_PIPELINE:
            throw new StageException(errorCode, params);
         default:
            throw new IllegalStateException(Utils.format("Unknown OnError value '{}'", new Object[]{this.onRecordError}));
      }
   }

   public void onError(OnRecordErrorException error) throws StageException {
      this.validateGetOnErrorRecord(error, null, (Object[])null);
      switch (this.onRecordError) {
         case TO_ERROR:
            this.toError.toError(error.getRecord(), error);
         case DISCARD:
            return;
         case STOP_PIPELINE:
            throw error;
         default:
            throw new IllegalStateException(Utils.format("Unknown OnError value '{}'", new Object[]{this.onRecordError}), error);
      }
   }

   public void onError(List batch, StageException error) throws StageException {
      this.validateGetOnErrorRecord(error, null, (Object[])null);
      switch (this.onRecordError) {
         case TO_ERROR:
            Iterator var3 = batch.iterator();

            while(var3.hasNext()) {
               Record record = (Record)var3.next();
               this.toError.toError(record, error);
            }
         case DISCARD:
            return;
         case STOP_PIPELINE:
            throw error;
         default:
            throw new IllegalStateException(Utils.format("Unknown OnError value '{}'", new Object[]{this.onRecordError}), error);
      }
   }

   private void validateGetOnErrorRecord(Exception ex, ErrorCode errorCode, Object... params) {
      if (this.onRecordError == null) {
         if (ex != null) {
            LOG.error("Can't propagate exception to error stream", ex);
         }

         if (errorCode != null) {
            LOG.error("Can't propagate error to error stream: {} with params {}", errorCode, params);
         }

         if (this.context.isErrorStage()) {
            throw new IllegalStateException(Utils.format("Error stage {} itself generated error record, shutting pipeline down to prevent data loss.", new Object[]{this.context.getStageInfo().getInstanceName()}));
         } else {
            throw new IllegalStateException(Utils.format("Component {} doesn't have configured error record action.", new Object[]{this.context.getStageInfo().getInstanceName()}));
         }
      }
   }
}
