package com.streamsets.pipeline.stage.processor.zip;

import com.google.api.client.util.Lists;
import com.google.common.collect.ImmutableMap;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;
import com.streamsets.pipeline.config.OnStagePreConditionFailure;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class FieldZipProcessor extends SingleLaneRecordProcessor {
   private final List fieldZipConfigs;
   private final boolean valuesOnly;
   private final OnStagePreConditionFailure onStagePreConditionFailure;

   public FieldZipProcessor(FieldZipConfigBean configBean) {
      this.fieldZipConfigs = configBean.fieldZipConfigs;
      this.valuesOnly = configBean.valuesOnly;
      this.onStagePreConditionFailure = configBean.onStagePreConditionFailure;
   }

   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      if (!this.checkConfigs(record)) {
         batchMaker.addRecord(record);
      } else {
         String zippedPath;
         ArrayList zipped;
         for(Iterator var3 = this.fieldZipConfigs.iterator(); var3.hasNext(); record.set(zippedPath, Field.create(zipped))) {
            FieldZipConfig zipConfig = (FieldZipConfig)var3.next();
            String firstFieldPath = zipConfig.firstField;
            String secondFieldPath = zipConfig.secondField;
            zippedPath = zipConfig.zippedFieldPath;
            List firstEntries = this.getZipEntries(firstFieldPath, record.get(firstFieldPath));
            List secondEntries = this.getZipEntries(secondFieldPath, record.get(secondFieldPath));
            zipped = Lists.newArrayList();
            int i;
            if (this.valuesOnly) {
               for(i = 0; i < firstEntries.size() && i < secondEntries.size(); ++i) {
                  zipped.add(Field.create(Arrays.asList(((ZipEntry)firstEntries.get(i)).value, ((ZipEntry)secondEntries.get(i)).value)));
               }
            } else {
               for(i = 0; i < firstEntries.size() && i < secondEntries.size(); ++i) {
                  zipped.add(Field.create(ImmutableMap.of(((ZipEntry)firstEntries.get(i)).name, ((ZipEntry)firstEntries.get(i)).value, ((ZipEntry)secondEntries.get(i)).name, ((ZipEntry)secondEntries.get(i)).value)));
               }
            }
         }

         batchMaker.addRecord(record);
      }
   }

   private List getZipEntries(String fieldPath, Field field) {
      List zipEntries = Lists.newArrayList();
      if (field.getType() == Type.LIST) {
         String fieldName = fieldPath.substring(fieldPath.lastIndexOf("/") + 1);
         Iterator var5 = field.getValueAsList().iterator();

         while(var5.hasNext()) {
            Field entry = (Field)var5.next();
            zipEntries.add(new ZipEntry(fieldName, entry));
         }
      } else if (field.getType().isOneOf(new Field.Type[]{Type.LIST_MAP, Type.MAP})) {
         Iterator var7 = field.getValueAsMap().entrySet().iterator();

         while(var7.hasNext()) {
            Map.Entry entry = (Map.Entry)var7.next();
            zipEntries.add(new ZipEntry((String)entry.getKey(), (Field)entry.getValue()));
         }
      }

      return zipEntries;
   }

   private boolean checkConfigs(Record record) throws OnRecordErrorException {
      Iterator var2 = this.fieldZipConfigs.iterator();

      while(var2.hasNext()) {
         FieldZipConfig zipConfig = (FieldZipConfig)var2.next();
         List missingFields = Lists.newArrayList();
         List nonListFields = Lists.newArrayList();
         if (!record.has(zipConfig.firstField)) {
            missingFields.add(zipConfig.firstField);
         } else if (!record.get(zipConfig.firstField).getType().isOneOf(new Field.Type[]{Type.LIST, Type.LIST_MAP})) {
            nonListFields.add(zipConfig.firstField);
         }

         if (!record.has(zipConfig.secondField)) {
            missingFields.add(zipConfig.secondField);
         } else if (!record.get(zipConfig.secondField).getType().isOneOf(new Field.Type[]{Type.LIST, Type.LIST_MAP})) {
            nonListFields.add(zipConfig.secondField);
         }

         switch (this.onStagePreConditionFailure) {
            case TO_ERROR:
               if (!missingFields.isEmpty()) {
                  throw new OnRecordErrorException(Errors.ZIP_01, new Object[]{missingFields});
               }

               if (!nonListFields.isEmpty()) {
                  throw new OnRecordErrorException(Errors.ZIP_00, new Object[]{nonListFields});
               }
               break;
            case CONTINUE:
               if (missingFields.isEmpty() && nonListFields.isEmpty()) {
                  break;
               }

               return false;
            default:
               throw new IllegalStateException("Invalid value for on stage pre-condition failure");
         }
      }

      return true;
   }

   private class ZipEntry {
      String name;
      Field value;

      ZipEntry(String name, Field value) {
         this.name = name;
         this.value = value;
      }
   }
}
