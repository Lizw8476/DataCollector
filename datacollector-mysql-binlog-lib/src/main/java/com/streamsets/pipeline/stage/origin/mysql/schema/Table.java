package com.streamsets.pipeline.stage.origin.mysql.schema;

public interface Table {
   Column getColumn(int var1);

   String getDatabase();

   String getName();
}
