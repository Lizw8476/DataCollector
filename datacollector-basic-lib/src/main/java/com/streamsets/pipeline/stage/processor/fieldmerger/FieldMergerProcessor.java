package com.streamsets.pipeline.stage.processor.fieldmerger;

import com.google.common.base.Joiner;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;
import com.streamsets.pipeline.config.OnStagePreConditionFailure;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class FieldMergerProcessor extends SingleLaneRecordProcessor {
   private final List mergeMapping;
   private final OnStagePreConditionFailure onStagePreConditionFailure;
   private final boolean overwriteExisting;
   private static final String MAP_FIELD_SEPARATOR = "/";

   public FieldMergerProcessor(List mergeMapping, OnStagePreConditionFailure onStagePreConditionFailure, boolean overwriteExisting) {
      this.mergeMapping = mergeMapping;
      this.onStagePreConditionFailure = onStagePreConditionFailure;
      this.overwriteExisting = overwriteExisting;
   }

   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      Set fieldsThatDoNotExist = new HashSet();
      Set fieldsRequiringOverwrite = new HashSet();
      Iterator var5 = this.mergeMapping.iterator();

      while(true) {
         while(var5.hasNext()) {
            FieldMergerConfig mergeConfig = (FieldMergerConfig)var5.next();
            String fromFieldName = mergeConfig.fromField;
            String toFieldName = mergeConfig.toField;
            if (!record.has(fromFieldName)) {
               fieldsThatDoNotExist.add(fromFieldName);
            } else {
               Field fromField;
               if (!record.has(toFieldName)) {
                  fromField = record.get(fromFieldName);
                  if (!this.isListOrMapField(fromField)) {
                     throw new OnRecordErrorException(Errors.FIELD_MERGER_03, new Object[0]);
                  }

                  try {
                     record.set(toFieldName, fromField);
                     record.delete(fromFieldName);
                  } catch (IllegalArgumentException var18) {
                     throw new OnRecordErrorException(Errors.FIELD_MERGER_04, new Object[0]);
                  }
               } else {
                  fromField = record.get(fromFieldName);
                  Field toField = record.get(toFieldName);
                  this.checkValidTypes(fromField, toField);
                  if (fromField.getType().isOneOf(new Field.Type[]{Type.MAP, Type.LIST_MAP})) {
                     Map map = fromField.getValueAsMap();
                     Iterator var12 = map.entrySet().iterator();

                     label75:
                     while(true) {
                        while(true) {
                           if (!var12.hasNext()) {
                              break label75;
                           }

                           Map.Entry entry = (Map.Entry)var12.next();
                           String newPath = (toFieldName.equals("/") ? "" : toFieldName) + "/" + (String)entry.getKey();
                           if (record.has(newPath) && !this.overwriteExisting) {
                              fieldsRequiringOverwrite.add(toFieldName);
                           } else {
                              try {
                                 record.set(newPath, (Field)entry.getValue());
                              } catch (IllegalArgumentException var17) {
                                 throw new OnRecordErrorException(Errors.FIELD_MERGER_04, new Object[0]);
                              }
                           }
                        }
                     }
                  } else {
                     List list = toField.getValueAsList();
                     list.addAll(fromField.getValueAsList());

                     try {
                        record.set(toFieldName, Field.create(list));
                     } catch (IllegalArgumentException var16) {
                        throw new OnRecordErrorException(Errors.FIELD_MERGER_04, new Object[0]);
                     }
                  }

                  record.delete(fromFieldName);
               }
            }
         }

         if (this.onStagePreConditionFailure == OnStagePreConditionFailure.TO_ERROR && !fieldsThatDoNotExist.isEmpty()) {
            throw new OnRecordErrorException(Errors.FIELD_MERGER_00, new Object[]{record.getHeader().getSourceId(), Joiner.on(", ").join(fieldsThatDoNotExist)});
         }

         if (!this.overwriteExisting && !fieldsRequiringOverwrite.isEmpty()) {
            throw new OnRecordErrorException(Errors.FIELD_MERGER_01, new Object[]{Joiner.on(", ").join(fieldsRequiringOverwrite), record.getHeader().getSourceId()});
         }

         batchMaker.addRecord(record);
         return;
      }
   }

   private void checkValidTypes(Field fromField, Field toField) throws OnRecordErrorException {
      if (!fromField.getType().equals(toField.getType())) {
         throw new OnRecordErrorException(Errors.FIELD_MERGER_02, new Object[]{fromField.getType().name(), toField.getType().name()});
      } else if (!this.isListOrMapField(fromField)) {
         throw new OnRecordErrorException(Errors.FIELD_MERGER_02, new Object[]{fromField.getType().name(), toField.getType().name()});
      }
   }

   private boolean isListOrMapField(Field field) {
      return field.getType().isOneOf(new Field.Type[]{Type.MAP, Type.LIST, Type.LIST_MAP});
   }
}
