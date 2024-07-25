package com.streamsets.pipeline.stage.processor.fieldflattener;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class FieldFlattenerProcessor extends SingleLaneRecordProcessor {
   private final FieldFlattenerConfig config;

   public FieldFlattenerProcessor(FieldFlattenerConfig config) {
      this.config = config;
   }

   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker singleLaneBatchMaker) throws StageException {
      Field rootField = record.get();
      if (rootField != null && rootField.getType().isOneOf(new Field.Type[]{Type.MAP, Type.LIST_MAP, Type.LIST})) {
         switch (this.config.flattenType) {
            case ENTIRE_RECORD:
               Map newRoot = this.flattenEntireRecord(rootField);
               record.set(this.createField(newRoot));
               break;
            case SPECIFIC_FIELDS:
               this.flattenSpecificFields(record);
               break;
            default:
               throw new IllegalArgumentException("Unknown flatten type: " + this.config.flattenType);
         }

         singleLaneBatchMaker.addRecord(record);
      } else {
         singleLaneBatchMaker.addRecord(record);
      }
   }

   private Map flattenEntireRecord(Field rootField) {
      Map ret = new LinkedHashMap();
      switch (rootField.getType()) {
         case MAP:
         case LIST_MAP:
            this.flattenMap("", rootField.getValueAsMap(), ret);
            break;
         case LIST:
            this.flattenList("", rootField.getValueAsList(), ret);
      }

      return ret;
   }

   private void flattenSpecificFields(Record record) throws OnRecordErrorException {
      Field flattenTarget = null;
      if (!this.config.flattenInPlace) {
         if (!record.has(this.config.flattenTargetField)) {
            throw new OnRecordErrorException(record, Errors.FIELD_FLATTENER_02, new Object[]{this.config.flattenTargetField});
         }

         flattenTarget = record.get(this.config.flattenTargetField);
         if (!flattenTarget.getType().isOneOf(new Field.Type[]{Type.MAP, Type.LIST_MAP})) {
            throw new OnRecordErrorException(record, Errors.FIELD_FLATTENER_03, new Object[]{this.config.flattenTargetField, flattenTarget.getType().name()});
         }
      }

      Iterator var3 = this.config.fields.iterator();

      while(var3.hasNext()) {
         String flattenField = (String)var3.next();
         if (!record.has(flattenField)) {
            throw new OnRecordErrorException(record, Errors.FIELD_FLATTENER_01, new Object[]{flattenField});
         }

         Map flattened = this.flattenEntireRecord(record.get(flattenField));
         if (this.config.flattenInPlace) {
            record.set(flattenField, this.createField(flattened));
         } else {
            this.appendFieldsToRecord(flattened, record, flattenTarget);
            if (this.config.removeFlattenedField) {
               record.delete(flattenField);
            }
         }
      }

   }

   private Field createField(Map flattenedFields) {
      return Field.create(this.config.outputType.getType(), flattenedFields);
   }

   private void appendFieldsToRecord(Map flattened, Record record, Field flattenTarget) throws OnRecordErrorException {
      Map flattenTargetMap = flattenTarget.getValueAsMap();
      Iterator var5 = flattened.entrySet().iterator();

      while(var5.hasNext()) {
         Map.Entry entry = (Map.Entry)var5.next();
         if (flattenTargetMap.containsKey(entry.getKey())) {
            switch (this.config.collisionFieldAction) {
               case DISCARD:
                  continue;
               case TO_ERROR:
                  throw new OnRecordErrorException(record, Errors.FIELD_FLATTENER_04, new Object[]{entry.getKey()});
               case OVERRIDE:
            }
         }

         flattenTarget.getValueAsMap().put((String)entry.getKey(), (Field)entry.getValue());
      }

   }

   private void flattenField(String prefix, Field field, Map ret) {
      switch (field.getType()) {
         case MAP:
         case LIST_MAP:
            this.flattenMap(prefix, field.getValueAsMap(), ret);
            break;
         case LIST:
            this.flattenList(prefix, field.getValueAsList(), ret);
            break;
         default:
            ret.put(prefix, field);
      }

   }

   private void flattenMap(String prefix, Map valueAsMap, Map ret) {
      if (valueAsMap != null) {
         Iterator var4 = valueAsMap.entrySet().iterator();

         while(var4.hasNext()) {
            Map.Entry entry = (Map.Entry)var4.next();
            String name = (String)entry.getKey();
            Field value = (Field)entry.getValue();
            this.flattenField(this.generatedName(prefix, name), value, ret);
         }

      }
   }

   private void flattenList(String prefix, List valueAsList, Map ret) {
      int i = 0;
      Iterator var5 = valueAsList.iterator();

      while(var5.hasNext()) {
         Field value = (Field)var5.next();
         this.flattenField(this.generatedName(prefix, i++), value, ret);
      }

   }

   private String generatedName(String prefix, int index) {
      return this.generatedName(prefix, "" + index);
   }

   private String generatedName(String prefix, String newComponent) {
      return prefix.isEmpty() ? newComponent : prefix + this.config.nameSeparator + newComponent;
   }
}
