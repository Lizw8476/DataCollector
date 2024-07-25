package com.streamsets.pipeline.stage.lib.hive.typesupport;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.lib.hive.exceptions.HiveStageCheckedException;
import java.util.LinkedHashMap;

public class PrimitiveHiveTypeSupport extends HiveTypeSupport {
   protected Field generateExtraInfoFieldForMetadataRecord(HiveTypeInfo hiveTypeInfo) {
      return Field.create(new LinkedHashMap());
   }

   protected PrimitiveHiveTypeInfo generateHiveTypeInfoFromMetadataField(HiveType type, String comment, Field hiveTypeField) throws StageException {
      return new PrimitiveHiveTypeInfo(type, comment);
   }

   public PrimitiveHiveTypeInfo generateHiveTypeInfoFromResultSet(String hiveTypeString) throws HiveStageCheckedException {
      HiveType type = HiveType.prefixMatch(hiveTypeString);
      return new PrimitiveHiveTypeInfo(type, "");
   }

   public PrimitiveHiveTypeInfo generateHiveTypeInfoFromRecordField(Field field, String comment, Object... auxillaryArgs) throws HiveStageCheckedException {
      return new PrimitiveHiveTypeInfo(HiveType.getHiveTypeforFieldType(field.getType()), comment);
   }

   public PrimitiveHiveTypeInfo createTypeInfo(HiveType hiveType, String comment, Object... auxillaryArgs) {
      return new PrimitiveHiveTypeInfo(hiveType, comment);
   }

   public static class PrimitiveHiveTypeInfo extends HiveTypeInfo {
      public PrimitiveHiveTypeInfo(HiveType hiveType, String comment) {
         super(hiveType, comment);
      }
   }
}
