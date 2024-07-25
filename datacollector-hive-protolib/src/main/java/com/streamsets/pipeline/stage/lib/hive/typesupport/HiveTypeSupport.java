package com.streamsets.pipeline.stage.lib.hive.typesupport;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.stage.lib.hive.Errors;
import com.streamsets.pipeline.stage.lib.hive.exceptions.HiveStageCheckedException;
import java.util.HashMap;
import java.util.Map;

public abstract class HiveTypeSupport {
   public Field generateHiveTypeInfoFieldForMetadataRecord(HiveTypeInfo hiveTypeInfo) {
      Map fields = new HashMap();
      fields.put("type", Field.create(hiveTypeInfo.getHiveType().name()));
      fields.put("extraInfo", this.generateExtraInfoFieldForMetadataRecord(hiveTypeInfo));
      fields.put("comment", Field.create(Type.STRING, hiveTypeInfo.getComment()));
      return Field.create(fields);
   }

   public HiveTypeInfo generateHiveTypeInfoFromMetadataField(Field hiveTypeInfoField) throws StageException {
      if (hiveTypeInfoField.getType() == Type.MAP) {
         Map fields = (Map)hiveTypeInfoField.getValue();
         if (fields.containsKey("type") && fields.containsKey("extraInfo")) {
            HiveType hiveType = HiveType.getHiveTypeFromString(((Field)fields.get("type")).getValueAsString());
            String comment = "";
            if (fields.containsKey("comment")) {
               comment = ((Field)fields.get("comment")).getValueAsString();
            }

            return this.generateHiveTypeInfoFromMetadataField(hiveType, comment, (Field)fields.get("extraInfo"));
         } else {
            throw new StageException(Errors.HIVE_17, new Object[]{"typeInfo"});
         }
      } else {
         throw new StageException(Errors.HIVE_17, new Object[]{"typeInfo"});
      }
   }

   public String generateColumnTypeDefinition(HiveTypeInfo hiveTypeInfo, String columnName) {
      return String.format("`%s` %s COMMENT \"%s\"", columnName, hiveTypeInfo.toString(), hiveTypeInfo.getComment());
   }

   protected abstract HiveTypeInfo generateHiveTypeInfoFromMetadataField(HiveType var1, String var2, Field var3) throws StageException;

   protected abstract Field generateExtraInfoFieldForMetadataRecord(HiveTypeInfo var1);

   public abstract HiveTypeInfo generateHiveTypeInfoFromResultSet(String var1) throws HiveStageCheckedException;

   public abstract HiveTypeInfo generateHiveTypeInfoFromRecordField(Field var1, String var2, Object... var3) throws HiveStageCheckedException;

   public abstract HiveTypeInfo createTypeInfo(HiveType var1, String var2, Object... var3);
}
