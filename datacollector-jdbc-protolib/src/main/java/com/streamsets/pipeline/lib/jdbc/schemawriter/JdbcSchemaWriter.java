package com.streamsets.pipeline.lib.jdbc.schemawriter;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.lib.jdbc.JdbcStageCheckedException;
import com.streamsets.pipeline.lib.jdbc.typesupport.JdbcType;
import java.util.LinkedHashMap;
import java.util.Map;

public interface JdbcSchemaWriter {
   void createTable(String var1, String var2, LinkedHashMap var3) throws JdbcStageCheckedException;

   void alterTable(String var1, String var2, LinkedHashMap var3) throws JdbcStageCheckedException;

   String getColumnTypeName(JdbcType var1);

   void validateScaleAndPrecision(String var1, Field var2, int var3, int var4) throws JdbcStageCheckedException;

   String getDefaultSchema();

   Map getConstraints();
}
