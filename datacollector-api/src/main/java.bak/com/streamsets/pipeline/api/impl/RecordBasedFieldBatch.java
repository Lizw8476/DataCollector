package com.streamsets.pipeline.api.impl;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.FieldBatch;
import com.streamsets.pipeline.api.Record;
import java.util.Iterator;

public class RecordBasedFieldBatch implements FieldBatch {
   private Record record;
   private Iterator fieldPathIterator;
   private String currentFieldPath;
   private String fieldName;

   public RecordBasedFieldBatch(Record record) {
      this(record, record.getEscapedFieldPaths().iterator());
   }

   public RecordBasedFieldBatch(Record record, Iterator fieldPaths) {
      this.record = record;
      this.fieldPathIterator = fieldPaths;
      this.currentFieldPath = null;
   }

   public boolean hasNext() {
      return this.fieldPathIterator.hasNext();
   }

   public boolean next() {
      if (!this.fieldPathIterator.hasNext()) {
         return false;
      } else {
         this.currentFieldPath = (String)this.fieldPathIterator.next();
         this.fieldName = null;
         return true;
      }
   }

   public String getFieldPath() {
      return this.currentFieldPath;
   }

   public String getFieldName() {
      if (this.fieldName != null) {
         return this.fieldName;
      } else if (this.currentFieldPath == null) {
         return null;
      } else {
         String[] parts = this.currentFieldPath.split("/");
         this.fieldName = parts[parts.length - 1].replaceAll("\\[\\d+\\]$", "");
         return this.fieldName;
      }
   }

   public Field getField() {
      return this.currentFieldPath != null ? this.record.get(this.currentFieldPath) : null;
   }

   public Record getRecord() {
      return this.record;
   }

   public void replace(Field replacement) {
      if (this.currentFieldPath != null) {
         this.record.set(this.currentFieldPath, replacement);
      }

   }

   public void drop() {
      if (this.currentFieldPath != null) {
         this.record.delete(this.currentFieldPath);
      }

   }
}
