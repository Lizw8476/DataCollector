package com.streamsets.pipeline.stage.processor.listpivot;

import com.google.api.client.util.Lists;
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
import java.util.Map;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;

public class ListPivotProcessor extends SingleLaneRecordProcessor {
   private final boolean copyFields;
   private final boolean replaceListField;
   private final String listPath;
   private final String newPath;
   private final boolean saveOriginalFieldName;
   private final String originalFieldNamePath;
   private final OnStagePreConditionFailure onStagePreConditionFailure;

   public ListPivotProcessor(String listPath, String newPath, boolean copyFields, boolean replaceListField, boolean saveOriginalFieldName, String originalFieldNamePath, OnStagePreConditionFailure onStagePreConditionFailure) {
      this.listPath = listPath;
      this.copyFields = copyFields;
      this.replaceListField = replaceListField;
      this.saveOriginalFieldName = saveOriginalFieldName;
      this.originalFieldNamePath = originalFieldNamePath;
      this.newPath = StringUtils.isNotEmpty(newPath) ? newPath : listPath;
      this.onStagePreConditionFailure = onStagePreConditionFailure;
   }

   protected List init() {
      List issues = super.init();
      if (!this.copyFields && this.saveOriginalFieldName) {
         issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.PIVOT.name(), "copyFields", Errors.LIST_PIVOT_02, new Object[0]));
      }

      if (!StringUtils.isEmpty(this.newPath) && this.newPath.equals(this.originalFieldNamePath)) {
         issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.PIVOT.name(), "originalFieldNamePath", Errors.LIST_PIVOT_03, new Object[0]));
      }

      return issues;
   }

   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      if (!record.has(this.listPath)) {
         switch (this.onStagePreConditionFailure) {
            case TO_ERROR:
               throw new OnRecordErrorException(Errors.LIST_PIVOT_01, new Object[]{record.getHeader().getSourceId(), this.listPath});
            case CONTINUE:
               return;
            default:
               throw new IllegalStateException("Invalid value for on stage pre-condition failure");
         }
      } else {
         Field listField = record.get(this.listPath);
         if (!listField.getType().isOneOf(new Field.Type[]{Type.LIST, Type.LIST_MAP, Type.MAP})) {
            throw new OnRecordErrorException(Errors.LIST_PIVOT_00, new Object[]{this.listPath});
         } else {
            List entries = Lists.newArrayList();
            Iterator var6;
            if (listField.getType() == Type.LIST) {
               List fieldList = listField.getValueAsList();
               var6 = fieldList.iterator();

               while(var6.hasNext()) {
                  Field field = (Field)var6.next();
                  entries.add(new PivotEntry(this.listPath, field));
               }
            } else {
               Set fieldEntries = listField.getValueAsMap().entrySet();
               var6 = fieldEntries.iterator();

               while(var6.hasNext()) {
                  Map.Entry entry = (Map.Entry)var6.next();
                  entries.add(new PivotEntry((String)entry.getKey(), (Field)entry.getValue()));
               }
            }

            this.pivot(entries, record, batchMaker);
         }
      }
   }

   private void pivot(List entries, Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) {
      int i = 1;
      Record pivotRecord;
      if (!this.replaceListField && !this.newPath.equals(this.listPath)) {
         pivotRecord = record;
      } else {
         pivotRecord = ((Processor.Context)this.getContext()).cloneRecord(record, String.valueOf(i++));
         pivotRecord.delete(this.listPath);
      }

      Record newRec;
      for(Iterator var6 = entries.iterator(); var6.hasNext(); batchMaker.addRecord(newRec)) {
         PivotEntry fieldEntry = (PivotEntry)var6.next();
         String sourceIdPostfix = i++ + "";
         newRec = ((Processor.Context)this.getContext()).cloneRecord(pivotRecord, sourceIdPostfix);
         if (this.copyFields) {
            newRec.set(this.newPath, fieldEntry.value);
         } else {
            newRec.set(fieldEntry.value);
         }

         if (this.saveOriginalFieldName) {
            newRec.set(this.originalFieldNamePath, Field.create(fieldEntry.name));
         }
      }

   }

   private class PivotEntry {
      String name;
      Field value;

      PivotEntry(String name, Field value) {
         this.name = name;
         this.value = value;
      }
   }
}
