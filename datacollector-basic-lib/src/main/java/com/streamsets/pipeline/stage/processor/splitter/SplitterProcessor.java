package com.streamsets.pipeline.stage.processor.splitter;

import com.google.api.client.util.Lists;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;
import com.streamsets.pipeline.config.OnStagePreConditionFailure;
import java.util.Iterator;
import java.util.List;

public class SplitterProcessor extends SingleLaneRecordProcessor {
   private final String fieldPath;
   private final String separator;
   private final List fieldPathsForSplits;
   private final TooManySplitsAction tooManySplitsAction;
   private final String remainingSplitsPath;
   private final OnStagePreConditionFailure onStagePreConditionFailure;
   private final OriginalFieldAction originalFieldAction;
   private boolean removeUnsplitValue;
   private String[] fieldPaths;

   public SplitterProcessor(String fieldPath, String separator, List fieldPathsForSplits, TooManySplitsAction tooManySplitsAction, String remainingSplitsPath, OnStagePreConditionFailure onStagePreConditionFailure, OriginalFieldAction originalFieldAction) {
      this.fieldPath = fieldPath;
      this.separator = separator;
      this.fieldPathsForSplits = fieldPathsForSplits;
      this.tooManySplitsAction = tooManySplitsAction;
      this.remainingSplitsPath = remainingSplitsPath;
      this.onStagePreConditionFailure = onStagePreConditionFailure;
      this.originalFieldAction = originalFieldAction;
   }

   protected List init() {
      List issues = super.init();
      int count = 1;

      for(Iterator var3 = this.fieldPathsForSplits.iterator(); var3.hasNext(); ++count) {
         String fieldPath = (String)var3.next();
         if (fieldPath == null || fieldPath.trim().length() == 0) {
            issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.FIELD_SPLITTER.name(), "fieldPathsForSplits", Errors.SPLITTER_03, new Object[]{count}));
         }
      }

      if (this.fieldPathsForSplits.size() == 0 && this.tooManySplitsAction == TooManySplitsAction.TO_LAST_FIELD) {
         issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.FIELD_SPLITTER.name(), "fieldPathsForSplits", Errors.SPLITTER_00, new Object[0]));
      }

      if (issues.isEmpty()) {
         this.fieldPaths = (String[])this.fieldPathsForSplits.toArray(new String[this.fieldPathsForSplits.size()]);
         this.removeUnsplitValue = this.originalFieldAction == OriginalFieldAction.REMOVE;
      }

      return issues;
   }

   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      Field field = record.get(this.fieldPath);
      String[] splits = null;
      ErrorCode error = null;
      if (field != null && field.getValue() != null) {
         String str;
         try {
            str = field.getValueAsString();
         } catch (IllegalArgumentException var9) {
            throw new OnRecordErrorException(Errors.SPLITTER_04, new Object[]{this.fieldPath, field.getType().name()});
         }

         switch (this.tooManySplitsAction) {
            case TO_LAST_FIELD:
               splits = str.split(this.separator, this.fieldPaths.length);
               break;
            case TO_LIST:
               splits = str.split(this.separator);
               break;
            default:
               throw new IllegalArgumentException("Unsupported value for too many splits action: " + this.tooManySplitsAction);
         }

         if (splits.length < this.fieldPaths.length) {
            error = Errors.SPLITTER_02;
         }
      } else {
         error = Errors.SPLITTER_01;
      }

      if (error != null && this.onStagePreConditionFailure != OnStagePreConditionFailure.CONTINUE) {
         throw new OnRecordErrorException(error, new Object[]{record.getHeader().getSourceId(), this.fieldPath});
      } else {
         int i;
         for(i = 0; i < this.fieldPaths.length; ++i) {
            try {
               if (splits != null && splits.length > i) {
                  record.set(this.fieldPaths[i], Field.create(splits[i]));
               } else {
                  record.set(this.fieldPaths[i], Field.create(Type.STRING, null));
               }
            } catch (IllegalArgumentException var10) {
               throw new OnRecordErrorException(Errors.SPLITTER_05, new Object[]{this.fieldPath, record.getHeader().getSourceId(), var10.toString()});
            }
         }

         if (splits != null && i < splits.length && this.tooManySplitsAction == TooManySplitsAction.TO_LIST) {
            List remainingSplits = Lists.newArrayList();

            for(int j = i; j < splits.length; ++j) {
               remainingSplits.add(Field.create(splits[j]));
            }

            record.set(this.remainingSplitsPath, Field.create(remainingSplits));
         }

         if (this.removeUnsplitValue) {
            record.delete(this.fieldPath);
         }

         batchMaker.addRecord(record);
      }
   }
}
