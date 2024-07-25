package com.streamsets.stage.config.definitions;

import java.util.List;

public interface TableDef {
   String getDatabase();

   TableDef setDatabase(String var1);

   String getSchema();

   TableDef setSchema(String var1);

   String getName();

   TableDef setName(String var1);

   TableDef setUpperCaseSchema(boolean var1);

   boolean isCaseSensitive();

   boolean exists();

   TableDef setExists(boolean var1);

   List getColumns();

   List getColumnNames();

   TableDef setColumns(List var1);

   List getPrimaryKeyColumns();

   TableDef setPrimaryKeyColumns(List var1);
}
