package com.streamsets.pipeline.lib.jdbc.typesupport;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.jdbc.JdbcStageCheckedException;
import com.streamsets.pipeline.lib.jdbc.schemawriter.JdbcSchemaWriter;
import java.util.LinkedHashMap;

public class PrimitiveJdbcTypeSupport extends JdbcTypeSupport {
   protected Field generateExtraInfoFieldForMetadataRecord(JdbcTypeInfo jdbcTypeInfo) {
      return Field.create(new LinkedHashMap());
   }

   protected PrimitiveJdbcTypeInfo generateJdbcTypeInfoFromMetadataField(JdbcType type, Field hiveTypeField, JdbcSchemaWriter schemaWriter) throws StageException {
      return new PrimitiveJdbcTypeInfo(type, schemaWriter);
   }

   public PrimitiveJdbcTypeInfo generateJdbcTypeInfoFromResultSet(String jdbcTypeString, JdbcSchemaWriter schemaWriter) throws JdbcStageCheckedException {
      JdbcType type = JdbcType.prefixMatch(jdbcTypeString);
      return new PrimitiveJdbcTypeInfo(type, schemaWriter);
   }

   public PrimitiveJdbcTypeInfo generateJdbcTypeInfoFromRecordField(Field field, JdbcSchemaWriter schemaWriter, Object... auxillaryArgs) throws JdbcStageCheckedException {
      return new PrimitiveJdbcTypeInfo(JdbcType.getJdbcTypeForFieldType(field.getType()), schemaWriter);
   }

   public PrimitiveJdbcTypeInfo createTypeInfo(JdbcType jdbcType, JdbcSchemaWriter schemaWriter, Object... auxillaryArgs) {
      return new PrimitiveJdbcTypeInfo(jdbcType, schemaWriter);
   }

   public static class PrimitiveJdbcTypeInfo extends JdbcTypeInfo {
      public PrimitiveJdbcTypeInfo(JdbcType jdbcType, JdbcSchemaWriter schemaWriter) {
         super(jdbcType, schemaWriter);
      }
   }
}
