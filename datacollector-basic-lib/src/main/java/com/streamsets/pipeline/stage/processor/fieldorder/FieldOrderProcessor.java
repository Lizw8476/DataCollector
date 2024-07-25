package com.streamsets.pipeline.stage.processor.fieldorder;

import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Sets;
import com.streamsets.datacollector.util.EscapeUtil;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;
import com.streamsets.pipeline.stage.processor.fieldorder.config.ExtraFieldAction;
import com.streamsets.pipeline.stage.processor.fieldorder.config.MissingFieldAction;
import com.streamsets.pipeline.stage.processor.fieldorder.config.OrderConfigBean;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import org.apache.commons.lang.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FieldOrderProcessor extends SingleLaneRecordProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(FieldOrderProcessor.class);
   private OrderConfigBean config;
   private Set fields;
   private Set discardFields;
   private Field defaultField;

   public FieldOrderProcessor(OrderConfigBean config) {
      this.config = config;
   }

   protected List init() {
      List issues = super.init();
      this.fields = ImmutableSet.copyOf(this.config.fields);
      this.discardFields = (new ImmutableSet.Builder()).add("").addAll(this.config.discardFields).build();
      if (this.config.missingFieldAction == MissingFieldAction.USE_DEFAULT) {
         this.defaultField = Field.create(this.config.dataType.getType(), this.config.defaultValue);
      }

      Set duplicates = Sets.intersection(ImmutableSet.copyOf(this.config.fields), ImmutableSet.copyOf(this.config.discardFields));
      if (!duplicates.isEmpty()) {
         issues.add(((Processor.Context)this.getContext()).createConfigIssue("ORDER", "config.fields", Errors.FIELD_ORDER_003, new Object[]{StringUtils.join(duplicates, ",")}));
      }

      return issues;
   }

   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      Set paths = Sets.difference(record.getEscapedFieldPaths(), this.discardFields);
      Set missingFields = Sets.difference(this.fields, paths);
      if (!missingFields.isEmpty() && this.config.missingFieldAction == MissingFieldAction.TO_ERROR) {
         throw new OnRecordErrorException(record, Errors.FIELD_ORDER_001, new Object[]{StringUtils.join(missingFields, ", ")});
      } else {
         Set extraFields = Sets.difference(paths, this.fields);
         if (!extraFields.isEmpty() && this.config.extraFieldAction == ExtraFieldAction.TO_ERROR) {
            throw new OnRecordErrorException(record, Errors.FIELD_ORDER_002, new Object[]{StringUtils.join(extraFields, ", ")});
         } else {
            switch (this.config.outputType) {
               case LIST:
                  this.orderToList(record);
                  break;
               case LIST_MAP:
                  this.orderToListMap(record);
                  break;
               default:
                  throw new IllegalArgumentException("Unknown output type: " + this.config.outputType);
            }

            batchMaker.addRecord(record);
         }
      }
   }

   private void orderToListMap(Record record) {
      LinkedHashMap list = new LinkedHashMap(this.fields.size());
      Iterator var3 = this.config.fields.iterator();

      while(var3.hasNext()) {
         String fieldPath = (String)var3.next();
         list.put(this.toFieldName(fieldPath), record.has(fieldPath) ? record.get(fieldPath) : this.defaultField);
      }

      record.set(Field.create(Type.LIST_MAP, list));
   }

   private void orderToList(Record record) {
      List list = new ArrayList(this.fields.size());
      Iterator var3 = this.config.fields.iterator();

      while(var3.hasNext()) {
         String fieldPath = (String)var3.next();
         list.add(record.has(fieldPath) ? record.get(fieldPath) : this.defaultField);
      }

      record.set(Field.create(Type.LIST, list));
   }

   private String toFieldName(String fieldPath) {
      String path = fieldPath.substring(1).replaceAll("/", ".");
      path = "/" + path;
      return EscapeUtil.getLastFieldNameFromPath(path);
   }
}
