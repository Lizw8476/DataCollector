package com.streamsets.pipeline.lib.jdbc.typesupport;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.jdbc.JdbcErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcStageCheckedException;
import com.streamsets.pipeline.lib.jdbc.schemawriter.JdbcSchemaWriter;
import java.util.HashMap;
import java.util.Map;

public abstract class JdbcTypeSupport {
   public static final String JDBC_OBJECT_ESCAPE = "`";
   public static final String COLUMN_TYPE = "`%s` %s";
   public static final String COMMA = ",";
   public static final String OPEN_BRACKET = "(";
   public static final String CLOSE_BRACKET = ")";
   public static final String TYPE_INFO = "typeInfo";
   public static final String TYPE = "type";
   public static final String EXTRA_INFO = "extraInfo";

   public Field generateJdbcTypeInfoFieldForMetadataRecord(JdbcTypeInfo jdbcTypeInfo) {
      Map fields = new HashMap();
      fields.put("type", Field.create(jdbcTypeInfo.getJdbcType().name()));
      fields.put("extraInfo", this.generateExtraInfoFieldForMetadataRecord(jdbcTypeInfo));
      return Field.create(fields);
   }

   public JdbcTypeInfo generateJdbcTypeInfoFromMetadataField(Field jdbcTypeInfoField, JdbcSchemaWriter schemaWriter) throws StageException {
      if (jdbcTypeInfoField.getType() == Type.MAP) {
         Map fields = (Map)jdbcTypeInfoField.getValue();
         if (fields.containsKey("type") && fields.containsKey("extraInfo")) {
            JdbcType jdbcType = JdbcType.getJdbcTypeFromString(((Field)fields.get("type")).getValueAsString());
            return this.generateJdbcTypeInfoFromMetadataField(jdbcType, (Field)fields.get("extraInfo"), schemaWriter);
         } else {
            throw new StageException(JdbcErrors.JDBC_308, new Object[]{"typeInfo"});
         }
      } else {
         throw new StageException(JdbcErrors.JDBC_302, new Object[]{"typeInfo"});
      }
   }

   public String generateColumnTypeDefinition(JdbcTypeInfo jdbcTypeInfo, String columnName) {
      return String.format("`%s` %s", columnName, jdbcTypeInfo.toString());
   }

   protected abstract JdbcTypeInfo generateJdbcTypeInfoFromMetadataField(JdbcType var1, Field var2, JdbcSchemaWriter var3) throws StageException;

   protected abstract Field generateExtraInfoFieldForMetadataRecord(JdbcTypeInfo var1);

   public abstract JdbcTypeInfo generateJdbcTypeInfoFromResultSet(String var1, JdbcSchemaWriter var2) throws JdbcStageCheckedException;

   public abstract JdbcTypeInfo generateJdbcTypeInfoFromRecordField(Field var1, JdbcSchemaWriter var2, Object... var3) throws JdbcStageCheckedException;

   public abstract JdbcTypeInfo createTypeInfo(JdbcType var1, JdbcSchemaWriter var2, Object... var3);
}
