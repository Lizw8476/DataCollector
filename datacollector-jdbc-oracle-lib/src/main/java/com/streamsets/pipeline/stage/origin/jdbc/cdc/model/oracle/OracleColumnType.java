package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.StageError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.DecoderBag;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.DecoderBagFactory;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableColumn;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.ColumnSupport;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.MeinongClass;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.sql.JDBCType;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.Date;
import java.util.Optional;
import oracle.sql.BINARY_DOUBLE;
import oracle.sql.BINARY_FLOAT;
import oracle.sql.DATE;
import oracle.sql.NUMBER;
import oracle.sql.TIMESTAMP;
import oracle.sql.TIMESTAMPTZ;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class OracleColumnType {
   public OracleDataType type;
   public JDBCType jdbc;
   public boolean binary = false;
   public boolean large = false;
   public int scale = 0;
   public boolean local = false;

   public OracleDataType getType() {
      return this.type;
   }

   public void setType(OracleDataType type) {
      this.type = type;
   }

   public JDBCType getJdbc() {
      return this.jdbc;
   }

   public void setJdbc(JDBCType jdbc) {
      this.jdbc = jdbc;
   }

   public boolean isBinary() {
      return this.binary;
   }

   public void setBinary(boolean binary) {
      this.binary = binary;
   }

   public boolean isLarge() {
      return this.large;
   }

   public void setLarge(boolean large) {
      this.large = large;
   }

   public int getScale() {
      return this.scale;
   }

   public void setScale(int scale) {
      this.scale = scale;
   }

   public boolean isLocal() {
      return this.local;
   }

   public void setLocal(boolean local) {
      this.local = local;
   }

   public static DecoderBag translate(TableColumn tableColumn, Optional stream, OracleCDCOriginRealm realm) {
      DecoderBag bag = unwrap(tableColumn, stream, realm);
      switch (tableColumn.getMode()) {
         case REAL:
            if (tableColumn.getVariety().jdbc != null) {
               bag.support = ColumnSupport.SUPPORTED;
               if (bag.error == null && bag.meinong == MeinongClass.PRESENT) {
                  tableColumn.getVariety().decode(bag, realm);
               }
            } else {
               bag.support = ColumnSupport.UNSUPPORTED;
            }
            break;
         case VIRTUAL:
            if (tableColumn.getVariety().jdbc != null) {
               bag.support = ColumnSupport.SUPPORTED;
               if (bag.meinong == MeinongClass.PRESENT) {
                  if (bag.error == null) {
                     tableColumn.getVariety().decode(bag, realm);
                  } else if (bag.error.getErrorCode() == OracleCDCOriginError.ORACLE_CDC_1077 || bag.error.getErrorCode() == OracleCDCOriginError.ORACLE_CDC_1078) {
                     bag.error = null;
                     bag.end = stream.get();
                  }
               }
            } else {
               bag.support = ColumnSupport.UNSUPPORTED;
            }
      }

      if (bag.error != null) {
         LogVault.error(LogVault.$rows, "Found error processing column < {} > with stream < {} > and bag < {} >", tableColumn, stream.isPresent() ? stream.get() : null, bag);
      }

      return bag;
   }

   public static DecoderBag unwrap(TableColumn tableColumn, Optional stream, OracleCDCOriginRealm realm) {
      DecoderBag bag = DecoderBagFactory.create(realm, tableColumn.getType());
      if (stream == null) {
         bag.meinong = MeinongClass.MISSING;
      } else if (!stream.isPresent()) {
         bag.meinong = MeinongClass.VOID;
      } else if (StringUtils.isEmpty((CharSequence)stream.get())) {
         bag.meinong = MeinongClass.EMPTY;
      } else {
         bag.meinong = MeinongClass.PRESENT;
         bag.extract((String)stream.get());
      }

      return bag;
   }

   public void decode(DecoderBag bag, OracleCDCOriginRealm realm) {
      switch (this.jdbc) {
         case CHAR:
         case VARCHAR:
            this.toString(bag, realm);
            break;
         case NCHAR:
         case NVARCHAR:
            this.toLocalString(bag, realm);
            break;
         case TINYINT:
            this.toByte(bag, realm);
            break;
         case SMALLINT:
            this.toShort(bag, realm);
            break;
         case INTEGER:
            this.toInteger(bag, realm);
            break;
         case BIGINT:
            if (this.large) {
               this.toBigInteger(bag, realm);
            } else {
               this.toLong(bag, realm);
            }
            break;
         case DECIMAL:
         case NUMERIC:
            this.toBigDecimal(bag, realm);
            break;
         case FLOAT:
            if (this.binary) {
               this.toBinaryFloat(bag, realm);
            } else {
               this.toFloat(bag, realm);
            }
            break;
         case DOUBLE:
            if (this.binary) {
               this.toBinaryDouble(bag, realm);
            } else {
               this.toDouble(bag, realm);
            }
            break;
         case DATE:
            this.toDate(bag, realm);
            break;
         case TIMESTAMP:
            this.toTimestamp(bag, realm);
            break;
         case TIMESTAMP_WITH_TIMEZONE:
            if (this.local) {
               this.toTimestampWithLocalTimeZone(bag, realm);
            } else {
               this.toTimestampWithTimeZone(bag, realm);
            }
            break;
         case BLOB:
            this.toBlob(bag, realm);
            break;
         case CLOB:
            this.toClob(bag, realm);
      }

   }

   private void toString(DecoderBag bag, OracleCDCOriginRealm realm) {
      try {
         bag.end = bag.bin != null && bag.bin.length != 0 ? new String(bag.bin, realm.getDataHandler().getDatabaseJavaCharacterSet()) : null;
      } catch (Exception var4) {
         bag.error = new StageError(OracleCDCOriginError.ORACLE_CDC_1139, new Object[]{bag.raw, var4});
      }

   }

   private void toLocalString(DecoderBag bag, OracleCDCOriginRealm realm) {
      try {
         bag.end = bag.bin != null && bag.bin.length != 0 ? new String(bag.bin, realm.getDataHandler().getDatabaseJavaNationalCharacterSet()) : null;
      } catch (Exception var4) {
         bag.error = new StageError(OracleCDCOriginError.ORACLE_CDC_1140, new Object[]{bag.raw, var4});
      }

   }

   private void toByte(DecoderBag bag, OracleCDCOriginRealm realm) {
      try {
         bag.end = bag.bin != null && bag.bin.length != 0 ? NUMBER.toByte(bag.bin) : null;
      } catch (Exception var4) {
         bag.error = new StageError(OracleCDCOriginError.ORACLE_CDC_1079, new Object[]{bag.raw, var4});
      }

   }

   private void toShort(DecoderBag bag, OracleCDCOriginRealm realm) {
      try {
         bag.end = bag.bin != null && bag.bin.length != 0 ? NUMBER.toShort(bag.bin) : null;
      } catch (Exception var4) {
         bag.error = new StageError(OracleCDCOriginError.ORACLE_CDC_1080, new Object[]{bag.raw, var4});
      }

   }

   private void toInteger(DecoderBag bag, OracleCDCOriginRealm realm) {
      try {
         bag.end = bag.bin != null && bag.bin.length != 0 ? NUMBER.toInt(bag.bin) : null;
      } catch (Exception var4) {
         bag.error = new StageError(OracleCDCOriginError.ORACLE_CDC_1081, new Object[]{bag.raw, var4});
      }

   }

   private void toBigInteger(DecoderBag bag, OracleCDCOriginRealm realm) {
      try {
         BigInteger value = bag.bin != null && bag.bin.length != 0 ? NUMBER.toBigInteger(bag.bin) : null;
         Long longValue = value == null ? null : value.longValue();
         bag.end = longValue;
      } catch (Exception var5) {
         bag.error = new StageError(OracleCDCOriginError.ORACLE_CDC_1082, new Object[]{bag.raw, var5});
      }

   }

   private void toLong(DecoderBag bag, OracleCDCOriginRealm realm) {
      try {
         bag.end = bag.bin != null && bag.bin.length != 0 ? NUMBER.toLong(bag.bin) : null;
      } catch (Exception var4) {
         bag.error = new StageError(OracleCDCOriginError.ORACLE_CDC_1083, new Object[]{bag.raw, var4});
      }

   }

   private void toBigDecimal(DecoderBag bag, OracleCDCOriginRealm realm) {
      try {
         BigDecimal value = bag.bin != null && bag.bin.length != 0 ? NUMBER.toBigDecimal(bag.bin) : null;
         if (value != null) {
            if (value.scale() != this.getScale()) {
               value = value.setScale(this.getScale(), RoundingMode.HALF_UP);
            } else {
               value = value.setScale(this.getScale());
            }
         }

         bag.end = value;
      } catch (Exception var4) {
         bag.error = new StageError(OracleCDCOriginError.ORACLE_CDC_1084, new Object[]{bag.raw, var4});
      }

   }

   private void toBinaryFloat(DecoderBag bag, OracleCDCOriginRealm realm) {
      try {
         BINARY_FLOAT value = bag.bin != null && bag.bin.length != 0 ? new BINARY_FLOAT(bag.bin) : null;
         Float floatValue = value == null ? null : value.floatValue();
         bag.end = floatValue;
      } catch (Exception var5) {
         bag.error = new StageError(OracleCDCOriginError.ORACLE_CDC_1088, new Object[]{bag.raw, var5});
      }

   }

   private void toFloat(DecoderBag bag, OracleCDCOriginRealm realm) {
      try {
         bag.end = bag.bin != null && bag.bin.length != 0 ? NUMBER.toFloat(bag.bin) : null;
      } catch (Exception var4) {
         bag.error = new StageError(OracleCDCOriginError.ORACLE_CDC_1141, new Object[]{bag.raw, var4});
      }

   }

   private void toBinaryDouble(DecoderBag bag, OracleCDCOriginRealm realm) {
      try {
         BINARY_DOUBLE value = bag.bin != null && bag.bin.length != 0 ? new BINARY_DOUBLE(bag.bin) : null;
         Double doubleValue = value == null ? null : value.doubleValue();
         bag.end = doubleValue;
      } catch (Exception var5) {
         bag.error = new StageError(OracleCDCOriginError.ORACLE_CDC_1089, new Object[]{bag.raw, var5});
      }

   }

   private void toDouble(DecoderBag bag, OracleCDCOriginRealm realm) {
      try {
         bag.end = bag.bin != null && bag.bin.length != 0 ? NUMBER.toDouble(bag.bin) : null;
      } catch (Exception var4) {
         bag.error = new StageError(OracleCDCOriginError.ORACLE_CDC_1142, new Object[]{bag.raw, var4});
      }

   }

   private void toDate(DecoderBag bag, OracleCDCOriginRealm realm) {
      try {
         DATE value = bag.bin != null && bag.bin.length != 0 ? new DATE(bag.bin) : null;
         Date dateValue = value == null ? null : value.dateValue();
         bag.end = dateValue;
      } catch (Exception var5) {
         bag.error = new StageError(OracleCDCOriginError.ORACLE_CDC_1143, new Object[]{bag.raw, var5});
      }

   }

   private void toTimestamp(DecoderBag bag, OracleCDCOriginRealm realm) {
      try {
         TIMESTAMP value = bag.bin != null && bag.bin.length != 0 ? new TIMESTAMP(bag.bin) : null;
         Timestamp timestampValue = value == null ? null : value.timestampValue();
         bag.end = timestampValue;
      } catch (Exception var5) {
         bag.error = new StageError(OracleCDCOriginError.ORACLE_CDC_1085, new Object[]{bag.raw, var5});
      }

   }

   private void toTimestampWithLocalTimeZone(DecoderBag bag, OracleCDCOriginRealm realm) {
      try {
         TIMESTAMPTZ value = bag.bin != null && bag.bin.length != 0 ? new TIMESTAMPTZ(bag.bin) : null;
         LocalDateTime localDateTimeValue = value == null ? null : value.localDateTimeValue();
         bag.end = localDateTimeValue;
      } catch (Exception var5) {
         bag.error = new StageError(OracleCDCOriginError.ORACLE_CDC_1086, new Object[]{bag.raw, var5});
      }

   }

   private void toTimestampWithTimeZone(DecoderBag bag, OracleCDCOriginRealm realm) {
      try {
         TIMESTAMPTZ value = bag.bin != null && bag.bin.length != 0 ? new TIMESTAMPTZ(bag.bin) : null;
         ZonedDateTime zonedDateTimeValue = value == null ? null : value.zonedDateTimeValue();
         bag.end = zonedDateTimeValue;
      } catch (Exception var5) {
         bag.error = new StageError(OracleCDCOriginError.ORACLE_CDC_1087, new Object[]{bag.raw, var5});
      }

   }

   private void toBlob(DecoderBag bag, OracleCDCOriginRealm realm) {
      try {
         bag.end = bag.bin;
      } catch (Exception var4) {
         bag.error = new StageError(OracleCDCOriginError.ORACLE_CDC_1195, new Object[]{bag.raw, var4});
      }

   }

   private void toClob(DecoderBag bag, OracleCDCOriginRealm realm) {
      try {
         bag.end = bag.bin != null && bag.bin.length != 0 ? new String(bag.bin, realm.getDataHandler().getDatabaseJavaNationalCharacterSet()) : null;
      } catch (Exception var4) {
         bag.error = new StageError(OracleCDCOriginError.ORACLE_CDC_1196, new Object[]{bag.raw, var4});
      }

   }

   public Field field(Object value) {
      Field field;
      switch (this.jdbc) {
         case CHAR:
         case VARCHAR:
         case NCHAR:
         case NVARCHAR:
         case CLOB:
            field = Field.create(Type.STRING, value);
            break;
         case TINYINT:
            field = Field.create(Type.BYTE, value);
            break;
         case SMALLINT:
            field = Field.create(Type.SHORT, value);
            break;
         case INTEGER:
            field = Field.create(Type.INTEGER, value);
            break;
         case BIGINT:
            field = Field.create(Type.LONG, value);
            break;
         case DECIMAL:
         case NUMERIC:
            field = Field.create(Type.DECIMAL, value);
            break;
         case FLOAT:
            field = Field.create(Type.FLOAT, value);
            break;
         case DOUBLE:
            field = Field.create(Type.DOUBLE, value);
            break;
         case DATE:
         case TIMESTAMP:
            field = Field.create(Type.DATETIME, value);
            break;
         case TIMESTAMP_WITH_TIMEZONE:
            field = Field.create(Type.ZONED_DATETIME, value);
            break;
         case BLOB:
            field = Field.create(Type.BYTE_ARRAY, value);
            break;
         default:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1090, new Object[]{this.jdbc.name(), value});
      }

      return field;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("type", this.type).append("jdbc", this.jdbc).append("binary", this.binary).append("large", this.large).append("scale", this.scale).append("local", this.local).toString();
   }
}
