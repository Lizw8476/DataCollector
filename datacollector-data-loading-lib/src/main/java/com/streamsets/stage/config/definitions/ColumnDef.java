package com.streamsets.stage.config.definitions;

public interface ColumnDef {
   String getName();

   ColumnDef setName(String var1);

   ColumnType getType();

   ColumnDef setType(ColumnType var1);

   String getTypeAsString();

   ColumnDef setTypeAsString(String var1);

   String getSize();

   ColumnDef setSize(String var1);

   boolean equals(Object var1);

   int hashCode();

   String toString();
}
