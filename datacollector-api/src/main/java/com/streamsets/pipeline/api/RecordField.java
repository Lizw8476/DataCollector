package com.streamsets.pipeline.api;

public interface RecordField {
   String getFieldPath();

   String getFieldName();

   Field getField();

   default Field getParentField() {
      return null;
   }

   default String getParentFieldPath() {
      return null;
   }

   default int getIndexInParent() {
      return -1;
   }

   Record getRecord();
}
