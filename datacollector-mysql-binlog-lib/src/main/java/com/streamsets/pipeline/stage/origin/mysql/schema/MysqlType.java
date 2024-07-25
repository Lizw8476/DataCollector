package com.streamsets.pipeline.stage.origin.mysql.schema;

import com.github.shyiko.mysql.binlog.event.deserialization.json.JsonBinary;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.stage.origin.mysql.Errors;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public enum MysqlType {
   DECIMAL("decimal") {
      public Field toField(Object value) {
         return Field.create(Type.DECIMAL, value);
      }
   },
   TINY_INT("tinyint") {
      public Field toField(Object value) {
         return Field.create(Type.INTEGER, value);
      }
   },
   SMALL_INT("smallint") {
      public Field toField(Object value) {
         return Field.create(Type.INTEGER, value);
      }
   },
   MEDIUM_INT("mediumint") {
      public Field toField(Object value) {
         return Field.create(Type.INTEGER, value);
      }
   },
   FLOAT("float") {
      public Field toField(Object value) {
         return Field.create(Type.FLOAT, value);
      }
   },
   DOUBLE("double") {
      public Field toField(Object value) {
         return Field.create(Type.DOUBLE, value);
      }
   },
   TIMESTAMP("timestamp") {
      public Field toField(Object value) {
         return Field.create(Type.DATETIME, value);
      }
   },
   BIGINT("bigint") {
      public Field toField(Object value) {
         return Field.create(Type.LONG, value);
      }
   },
   INT("int") {
      public Field toField(Object value) {
         return Field.create(Type.INTEGER, value);
      }
   },
   DATE("date") {
      public Field toField(Object value) {
         return Field.create(Type.DATE, value);
      }
   },
   TIME("time") {
      public Field toField(Object value) {
         return Field.create(Type.TIME, value);
      }
   },
   DATETIME("datetime") {
      public Field toField(Object value) {
         return Field.create(Type.DATETIME, value);
      }
   },
   YEAR("year") {
      public Field toField(Object value) {
         return Field.create(Type.INTEGER, value);
      }
   },
   VARCHAR("varchar") {
      public Field toField(Object value) {
         return Field.create(Type.STRING, value);
      }
   },
   ENUM("enum") {
      public Field toField(Object value) {
         return Field.create(Type.STRING, value);
      }
   },
   SET("set") {
      public Field toField(Object value) {
         return Field.create(Type.STRING, value);
      }
   },
   TINY_BLOB("tinyblob") {
      public Field toField(Object value) {
         return Field.create(Type.BYTE_ARRAY, value);
      }
   },
   MEDIUM_BLOB("mediumblob") {
      public Field toField(Object value) {
         return Field.create(Type.BYTE_ARRAY, value);
      }
   },
   LONG_BLOB("longblob") {
      public Field toField(Object value) {
         return Field.create(Type.BYTE_ARRAY, value);
      }
   },
   BLOB("blob") {
      public Field toField(Object value) {
         return Field.create(Type.BYTE_ARRAY, value);
      }
   },
   TEXT("text") {
      public Field toField(Object value) {
         return MysqlType.stringField(value);
      }
   },
   TINY_TEXT("tinytext") {
      public Field toField(Object value) {
         return MysqlType.stringField(value);
      }
   },
   MEDIUM_TEXT("mediumtext") {
      public Field toField(Object value) {
         return MysqlType.stringField(value);
      }
   },
   LONG_TEXT("longtext") {
      public Field toField(Object value) {
         return MysqlType.stringField(value);
      }
   },
   JSON("json") {
      public Field toField(Object value) {
         return MysqlType.toJsonStringField(value);
      }
   },
   UNSUPPORTED("unsupported") {
      public Field toField(Object value) {
         return MysqlType.stringField(value);
      }
   };

   private static final Logger LOG = LoggerFactory.getLogger(MysqlType.class);
   private final String name;

   private static Field stringField(Object value) {
      if (value == null) {
         return Field.create(Type.STRING, null);
      } else {
         return value instanceof byte[] ? Field.create(Type.STRING, new String((byte[])value)) : Field.create(Type.STRING, value.toString());
      }
   }

   private static Field toJsonStringField(Object value) {
      if (value == null) {
         return Field.create(Type.STRING, null);
      } else {
         if (value instanceof byte[]) {
            try {
               return Field.create(Type.STRING, JsonBinary.parseAsString((byte[])value));
            } catch (IOException var2) {
               LOG.error(Errors.MYSQL_009.getMessage(), var2);
            }
         }

         return Field.create(Type.STRING, value.toString());
      }
   }

   public abstract Field toField(Object var1);

   private MysqlType(String name) {
      this.name = name;
   }

   public static MysqlType of(String name) {
      String typeName = name;
      int i = name.indexOf(40);
      if (i > -1) {
         typeName = name.substring(0, i);
      }

      i = typeName.indexOf(32);
      if (i > -1) {
         typeName = typeName.substring(0, i);
      }

      MysqlType[] var3 = values();
      int var4 = var3.length;

      for(int var5 = 0; var5 < var4; ++var5) {
         MysqlType t = var3[var5];
         if (t.name.toLowerCase().equals(typeName.toLowerCase())) {
            return t;
         }
      }

      LOG.warn("Encountered unsupported mysql type {}", name);
      return UNSUPPORTED;
   }

   // $FF: synthetic method
   private static MysqlType[] $values() {
      return new MysqlType[]{DECIMAL, TINY_INT, SMALL_INT, MEDIUM_INT, FLOAT, DOUBLE, TIMESTAMP, BIGINT, INT, DATE, TIME, DATETIME, YEAR, VARCHAR, ENUM, SET, TINY_BLOB, MEDIUM_BLOB, LONG_BLOB, BLOB, TEXT, TINY_TEXT, MEDIUM_TEXT, LONG_TEXT, JSON, UNSUPPORTED};
   }

   // $FF: synthetic method
   MysqlType(String x2, Object x3) {
      this(x2);
   }
}
