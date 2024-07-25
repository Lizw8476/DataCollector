package com.streamsets.pipeline.lib.mongodb.atlas.bson;

import com.mongodb.DBRef;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.AtomicConverter;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeA.BSONTimestampConverter;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeA.BinaryConverter;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeA.CodeConverter;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeA.CodeWScopeConverter;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeA.CodeWithScopeConverter;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeA.DBRefConverter;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeA.Decimal128Converter;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeA.ObjectIdConverter;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeA.SymbolConverter;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeA.UuidConverter;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeB.BsonBooleanConverter;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeB.BsonDateTimeConverter;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeB.BsonDbPointerConverter;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeB.BsonDecimal128Converter;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeB.BsonDoubleConverter;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeB.BsonInt32Converter;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeB.BsonInt64Converter;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeB.BsonJavaScriptConverter;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeB.BsonJavaScriptWithScopeConverter;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeB.BsonObjectIdConverter;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeB.BsonRegularExpressionConverter;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeB.BsonStringConverter;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeB.BsonSymbolConverter;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeB.BsonTimestampConverter;
import java.util.HashMap;
import java.util.Objects;
import java.util.UUID;
import org.bson.BsonBoolean;
import org.bson.BsonDateTime;
import org.bson.BsonDbPointer;
import org.bson.BsonDecimal128;
import org.bson.BsonDouble;
import org.bson.BsonInt32;
import org.bson.BsonInt64;
import org.bson.BsonJavaScript;
import org.bson.BsonJavaScriptWithScope;
import org.bson.BsonObjectId;
import org.bson.BsonRegularExpression;
import org.bson.BsonString;
import org.bson.BsonSymbol;
import org.bson.BsonTimestamp;
import org.bson.types.BSONTimestamp;
import org.bson.types.BasicBSONList;
import org.bson.types.Binary;
import org.bson.types.Code;
import org.bson.types.CodeWScope;
import org.bson.types.CodeWithScope;
import org.bson.types.Decimal128;
import org.bson.types.ObjectId;
import org.bson.types.Symbol;

public enum BsonDirectory {
   CODE(Code.class, new CodeConverter("CODE")),
   CODE_WITH_SCOPE(CodeWithScope.class, new CodeWithScopeConverter("CODE_WITH_SCOPE")),
   CODE_W_SCOPE(CodeWScope.class, new CodeWScopeConverter("CODE_W_SCOPE")),
   DECIMAL128(Decimal128.class, new Decimal128Converter("DECIMAL128")),
   BASIC_BSON_LIST(BasicBSONList.class, new ObjectIdConverter("BASIC_BSON_LIST")),
   BINARY(Binary.class, new BinaryConverter("BINARY")),
   BSON_TIMESTAMP(BSONTimestamp.class, new BSONTimestampConverter("BSON_TIMESTAMP")),
   BSON_TIMESTAMP2(BsonTimestamp.class, new BsonTimestampConverter("BSON_TIMESTAMP2")),
   OBJECT_ID(ObjectId.class, new ObjectIdConverter("OBJECT_ID")),
   SYMBOL(Symbol.class, new SymbolConverter("SYMBOL")),
   DB_REF(DBRef.class, new DBRefConverter("DB_REF")),
   BSON_OBJECT_ID(BsonObjectId.class, new BsonObjectIdConverter("BSON_OBJECT_ID")),
   BSON_STRING(BsonString.class, new BsonStringConverter("BSON_STRING")),
   BSON_SYMBOL(BsonSymbol.class, new BsonSymbolConverter("BSON_SYMBOL")),
   BSON_BOOLEAN(BsonBoolean.class, new BsonBooleanConverter("BSON_BOOLEAN")),
   BSON_DATETIME(BsonDateTime.class, new BsonDateTimeConverter("BSON_DATETIME")),
   BSON_DECIMAL128(BsonDecimal128.class, new BsonDecimal128Converter("BSON_DECIMAL128")),
   BSON_DOUBLE(BsonDouble.class, new BsonDoubleConverter("BSON_DOUBLE")),
   BSON_INT32(BsonInt32.class, new BsonInt32Converter("BSON_INT32")),
   BSON_INT64(BsonInt64.class, new BsonInt64Converter("BSON_INT64")),
   BSON_JAVASCRIPT(BsonJavaScript.class, new BsonJavaScriptConverter("BSON_JAVASCRIPT")),
   BSON_JAVASCRIPT_WITH_SCOPE(BsonJavaScriptWithScope.class, new BsonJavaScriptWithScopeConverter("BSON_JAVASCRIPT_WITH_SCOPE")),
   BSON_REGULAR_EXPRESSION(BsonRegularExpression.class, new BsonRegularExpressionConverter("BSON_REGULAR_EXPRESSION")),
   BSON_DB_POINTER(BsonDbPointer.class, new BsonDbPointerConverter("BSON_DB_POINTER")),
   UUID(UUID.class, new UuidConverter("UUID"));

   public final Class bsonClass;
   public final AtomicConverter converter;
   private static final HashMap typeFromName = new HashMap();
   private static final HashMap typeFromClass = new HashMap();

   private BsonDirectory(Class bsonClass, AtomicConverter converterClass) {
      this.bsonClass = bsonClass;
      this.converter = converterClass;
   }

   public boolean canConvertFrom(Field.Type type) {
      return this.converter.canConvertFrom(type);
   }

   public static BsonDirectory getEntry(String type) {
      return !Objects.isNull(type) && !type.isEmpty() ? (BsonDirectory)typeFromName.get(type.toUpperCase()) : null;
   }

   public static BsonDirectory getEntry(Class bsonClass) {
      return Objects.isNull(bsonClass) ? null : (BsonDirectory)typeFromClass.get(bsonClass);
   }

   public static BsonDirectory getEntry(Object bsonObject) {
      BsonDirectory match = null;
      if (bsonObject instanceof Class) {
         match = (BsonDirectory)typeFromClass.get(bsonObject);
      } else if (bsonObject != null) {
         BsonDirectory entry = getEntry(bsonObject.getClass());
         if (Objects.nonNull(entry)) {
            entry.converter.setObject(bsonObject);
         }

         match = getEntry(bsonObject.getClass());
      }

      return match;
   }

   public static BsonDirectory getEntry(Field sdcField) {
      BsonDirectory dir = null;
      String bsonType = sdcField.getAttribute(BsonAttributes.DATATYPE.label);
      if (Objects.nonNull(bsonType)) {
         dir = getEntry(bsonType);
         if (Objects.nonNull(dir)) {
            dir.converter.setField(sdcField);
         }
      }

      return dir;
   }

   public static AtomicConverter getConverter(Object bsonObject) {
      AtomicConverter c = null;
      if (getEntry(bsonObject) != null) {
         BsonDirectory type = getEntry(bsonObject);
         if (Objects.nonNull(type)) {
            c = type.converter;
            if (Objects.nonNull(c)) {
               c.setObject(bsonObject);
            }
         }
      }

      return c;
   }

   public static boolean isConvertible(Object bsonObject) {
      return getEntry(bsonObject) != null;
   }

   // $FF: synthetic method
   private static BsonDirectory[] $values() {
      return new BsonDirectory[]{CODE, CODE_WITH_SCOPE, CODE_W_SCOPE, DECIMAL128, BASIC_BSON_LIST, BINARY, BSON_TIMESTAMP, BSON_TIMESTAMP2, OBJECT_ID, SYMBOL, DB_REF, BSON_OBJECT_ID, BSON_STRING, BSON_SYMBOL, BSON_BOOLEAN, BSON_DATETIME, BSON_DECIMAL128, BSON_DOUBLE, BSON_INT32, BSON_INT64, BSON_JAVASCRIPT, BSON_JAVASCRIPT_WITH_SCOPE, BSON_REGULAR_EXPRESSION, BSON_DB_POINTER, UUID};
   }

   static {
      BsonDirectory[] var0 = values();
      int var1 = var0.length;

      for(int var2 = 0; var2 < var1; ++var2) {
         BsonDirectory type = var0[var2];
         typeFromName.put(type.name(), type);
         typeFromClass.put(type.bsonClass, type);
      }

   }
}
