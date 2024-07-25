package com.streamsets.pipeline.stage.processor.fieldtypeconverter;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.DateFormat;
import com.streamsets.pipeline.config.DecimalScaleRoundingStrategy;
import com.streamsets.pipeline.lib.util.FieldPathExpressionUtil;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FieldTypeConverterProcessor extends SingleLaneRecordProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(FieldTypeConverterProcessor.class);
   private final ConvertBy convertBy;
   private final List<BaseConverterConfig> fieldTypeConverterConfigs;
   private final List<WholeTypeConverterConfig> wholeTypeConverterConfigs;
   private ELEval fieldPathEval;
   private ELVars fieldPathVars;

   public FieldTypeConverterProcessor(ConvertBy convertBy, List fieldTypeConverterConfigs, List wholeTypeConverterConfigs) {
      this.convertBy = convertBy;
      this.fieldTypeConverterConfigs = fieldTypeConverterConfigs;
      this.wholeTypeConverterConfigs = wholeTypeConverterConfigs;
   }

   public List init() {
      List issues = super.init();
      this.fieldTypeConverterConfigs.forEach((config) -> {
         Optional var10000 = this.validate(config);
         Objects.requireNonNull(issues);
         var10000.ifPresent(issues::add);
      });
      this.wholeTypeConverterConfigs.forEach((config) -> {
         Optional var10000 = this.validate(config);
         Objects.requireNonNull(issues);
         var10000.ifPresent(issues::add);
      });
      this.fieldPathEval = ((Processor.Context)this.getContext()).createELEval("fields");
      this.fieldPathVars = ((Processor.Context)this.getContext()).createELVars();
      return issues;
   }

   private Optional validate(BaseConverterConfig config) {
      if (config.targetType == Type.ZONED_DATETIME) {
         ZonedDateTime now = ZonedDateTime.now();

         try {
            ZonedDateTime.parse(now.format(config.getFormatter()), config.getFormatter());
         } catch (DateTimeParseException var4) {
            return Optional.of(((Processor.Context)this.getContext()).createConfigIssue("TYPE_CONVERSION", "fieldTypeConverterConfigs", Errors.CONVERTER_03, new Object[0]));
         }
      }

      return Optional.empty();
   }

   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      switch (this.convertBy) {
         case BY_TYPE:
            Field rootField = record.get();
            if (rootField != null) {
               record.set(this.processByType("", rootField));
            }

            if (rootField == null || record.get() != null) {
               batchMaker.addRecord(record);
            }
            break;
         case BY_FIELD:
            this.processByField(record, batchMaker);
            break;
         default:
            throw new IllegalArgumentException("Unknown convert by type: " + this.convertBy);
      }

   }

   private Field processByType(String matchingPath, Field rootField) throws StageException {
      switch (rootField.getType()) {
         case MAP:
         case LIST_MAP:
            if (rootField.getValue() == null) {
               return rootField;
            }

            Map fieldMap = rootField.getValueAsMap();
            List fieldsToRemove = new LinkedList();
            Iterator var10 = fieldMap.entrySet().iterator();

            while(var10.hasNext()) {
               Map.Entry entry = (Map.Entry)var10.next();
               Field convertedField = this.processByType(matchingPath + "/" + (String)entry.getKey(), (Field)entry.getValue());
               if (convertedField == null) {
                  fieldsToRemove.add((String)entry.getKey());
               } else {
                  entry.setValue(convertedField);
               }
            }

            var10 = fieldsToRemove.iterator();

            while(var10.hasNext()) {
               String key = (String)var10.next();
               fieldMap.remove(key);
            }

            return rootField;
         case LIST:
            if (rootField.getValue() == null) {
               return rootField;
            }

            List fields = rootField.getValueAsList();
            LinkedList indexToRemove = new LinkedList();

            for(int i = 0; i < fields.size(); ++i) {
               Field convertedField = this.processByType(matchingPath + "[" + i + "]", (Field)fields.get(i));
               if (convertedField == null) {
                  indexToRemove.add(i);
               } else {
                  fields.set(i, convertedField);
               }
            }

            Iterator itr = indexToRemove.descendingIterator();

            while(itr.hasNext()) {
               fields.remove((Integer)itr.next());
            }

            return rootField;
         default:
            Iterator var15 = this.wholeTypeConverterConfigs.iterator();

            while(var15.hasNext()) {
               WholeTypeConverterConfig converterConfig = (WholeTypeConverterConfig)var15.next();
               if (converterConfig.sourceType == rootField.getType()) {
                  rootField = this.convertField(matchingPath, rootField, converterConfig);
               }
            }

            return rootField;
      }
   }

   private void processByField(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      Set fieldPaths = record.getEscapedFieldPaths();
      Iterator var4 = this.fieldTypeConverterConfigs.iterator();

      while(var4.hasNext()) {
         FieldTypeConverterConfig fieldTypeConverterConfig = (FieldTypeConverterConfig)var4.next();
         Iterator var6 = fieldTypeConverterConfig.fields.iterator();

         while(var6.hasNext()) {
            String fieldToConvert = (String)var6.next();
            List matchingFieldPaths = new LinkedList(FieldPathExpressionUtil.evaluateMatchingFieldPaths(fieldToConvert, this.fieldPathEval, this.fieldPathVars, record, fieldPaths));
            if (matchingFieldPaths.isEmpty()) {
               matchingFieldPaths.add(fieldToConvert);
            }

            Iterator var9 = matchingFieldPaths.iterator();

            while(var9.hasNext()) {
               String matchingField = (String)var9.next();
               Field field = record.get(matchingField);
               if (field == null) {
                  LOG.trace("Record does not have field {}. Ignoring conversion.", matchingField);
               } else {
                  Field convertedField = this.convertField(matchingField, field, fieldTypeConverterConfig);
                  if (convertedField == null) {
                     record.delete(matchingField);
                  } else {
                     record.set(matchingField, convertedField);
                  }
               }
            }
         }
      }

      batchMaker.addRecord(record);
   }

   private Field convertField(String matchingField, Field field, BaseConverterConfig converterConfig) throws StageException {
      String dateMask;
      if (field.getType() == Type.STRING) {
         if (field.getValue() == null) {
            return Field.create(converterConfig.targetType, null);
         } else {
            try {
               dateMask = null;
               if (converterConfig.targetType.isOneOf(new Field.Type[]{Type.DATE, Type.DATETIME, Type.TIME})) {
                  if (converterConfig.dateFormat == DateFormat.UNIX_TIMESTAMP_IN_SECONDS || converterConfig.dateFormat == DateFormat.UNIX_TIMESTAMP_IN_MILLISECONDS) {
                     return this.convertUnixTimestampToDate(field, converterConfig.dateFormat, converterConfig.targetType);
                  }

                  dateMask = converterConfig.getDateMask();
               }

               return this.convertStringToTargetType(field, converterConfig.targetType, converterConfig.inputFieldEmpty, converterConfig.getLocale(), dateMask, converterConfig.scale, converterConfig.decimalScaleRoundingStrategy, converterConfig.getFormatter());
            } catch (Exception var9) {
               throw new OnRecordErrorException(Errors.CONVERTER_00, new Object[]{matchingField, field.getType(), field.getValueAsString(), converterConfig.targetType.name(), var9});
            }
         }
      } else {
         SimpleDateFormat dateFormat;
         if (converterConfig.targetType.isOneOf(new Field.Type[]{Type.STRING}) && converterConfig.treatInputFieldAsDate && field.getType() == Type.LONG) {
            if (field.getValue() == null) {
               return Field.create(converterConfig.targetType, null);
            } else {
               dateMask = converterConfig.getDateMask();
               dateFormat = new SimpleDateFormat(dateMask, Locale.ENGLISH);
               return Field.create(converterConfig.targetType, dateFormat.format(field.getValueAsDatetime()));
            }
         } else {
            if (field.getType().isOneOf(new Field.Type[]{Type.DATETIME, Type.DATE, Type.TIME}) && converterConfig.targetType.isOneOf(new Field.Type[]{Type.LONG, Type.STRING, Type.ZONED_DATETIME})) {
               if (field.getValue() == null) {
                  return Field.create(converterConfig.targetType, null);
               }

               if (converterConfig.targetType == Type.LONG) {
                  return Field.create(converterConfig.targetType, field.getValueAsDatetime().getTime());
               }

               if (converterConfig.targetType == Type.STRING) {
                  dateMask = converterConfig.getDateMask();
                  dateFormat = new SimpleDateFormat(dateMask, Locale.ENGLISH);
                  return Field.create(converterConfig.targetType, dateFormat.format(field.getValueAsDatetime()));
               }

               if (converterConfig.targetType == Type.ZONED_DATETIME) {
                  return Field.create(Type.ZONED_DATETIME, ZonedDateTime.ofInstant(field.getValueAsDatetime().toInstant(), ZoneId.of(converterConfig.zonedDateTimeTargetTimeZone)));
               }
            }

            if (field.getType() == Type.ZONED_DATETIME) {
               switch (converterConfig.targetType) {
                  case STRING:
                     if (field.getValue() == null) {
                        return Field.create(Type.STRING, null);
                     }

                     return Field.create(converterConfig.getFormatter().format(field.getValueAsZonedDateTime()));
                  case ZONED_DATETIME:
                     return field;
                  default:
                     throw new OnRecordErrorException(Errors.CONVERTER_04, new Object[]{converterConfig.targetType});
               }
            } else if (field.getType() == Type.BYTE_ARRAY && converterConfig.targetType == Type.STRING) {
               try {
                  return field.getValue() == null ? Field.create(converterConfig.targetType, null) : Field.create(converterConfig.targetType, new String(field.getValueAsByteArray(), converterConfig.encoding));
               } catch (Exception var6) {
                  throw new OnRecordErrorException(Errors.CONVERTER_00, new Object[]{matchingField, field.getType(), field.getValue(), converterConfig.targetType, var6});
               }
            } else {
               if (field.getType().isOneOf(new Field.Type[]{Type.BYTE, Type.SHORT, Type.INTEGER, Type.FLOAT, Type.LONG, Type.DOUBLE, Type.DECIMAL})) {
                  if (converterConfig.targetType == Type.DECIMAL) {
                     try {
                        if (field.getValue() == null) {
                           return Field.create(converterConfig.targetType, null);
                        }

                        BigDecimal newValue = this.adjustScaleIfNeededForDecimalConversion(Field.create(Type.DECIMAL, field.getValue()).getValueAsDecimal(), converterConfig.scale, converterConfig.decimalScaleRoundingStrategy);
                        Field finalValue = Field.create(Type.DECIMAL, newValue);
                        finalValue.setAttribute("precision", String.valueOf(newValue.precision()));
                        finalValue.setAttribute("scale", String.valueOf(newValue.scale()));
                        return finalValue;
                     } catch (Exception var7) {
                        throw new OnRecordErrorException(Errors.CONVERTER_00, new Object[]{matchingField, field.getType(), field.getValue(), converterConfig.targetType, var7});
                     }
                  }

                  if (converterConfig.targetType.isOneOf(new Field.Type[]{Type.DATETIME, Type.DATE, Type.TIME}) && (converterConfig.dateFormat == DateFormat.UNIX_TIMESTAMP_IN_SECONDS || converterConfig.dateFormat == DateFormat.UNIX_TIMESTAMP_IN_MILLISECONDS)) {
                     return this.convertUnixTimestampToDate(field, converterConfig.dateFormat, converterConfig.targetType);
                  }
               }

               if (field.getType().isOneOf(new Field.Type[]{Type.BOOLEAN}) && converterConfig.targetType.isOneOf(new Field.Type[]{Type.INTEGER, Type.SHORT, Type.LONG})) {
                  return field.getValue() == null ? Field.create(converterConfig.targetType, null) : Field.create(converterConfig.targetType, field.getValueAsBoolean() ? 1 : 0);
               } else {
                  try {
                     return Field.create(converterConfig.targetType, field.getValue());
                  } catch (IllegalArgumentException var8) {
                     throw new OnRecordErrorException(Errors.CONVERTER_00, new Object[]{matchingField, field.getType(), field.getValue(), converterConfig.targetType.name()});
                  }
               }
            }
         }
      }
   }

   private BigDecimal adjustScaleIfNeededForDecimalConversion(BigDecimal value, int scale, DecimalScaleRoundingStrategy roundingStrategy) {
      return scale != -1 ? value.setScale(scale, roundingStrategy.getRoundingStrategy()) : value;
   }

   private Field convertStringToTargetType(Field field, Field.Type targetType, InputFieldEmpty inputFieldEmpty, Locale dataLocale, String dateMask, int scale, DecimalScaleRoundingStrategy decimalScaleRoundingStrategy, DateTimeFormatter dateTimeFormatter) throws ParseException {
      String stringValue = field.getValueAsString();
      if (!inputFieldEmpty.equals(InputFieldEmpty.ERROR) && stringValue.isEmpty() && targetType.isOneOf(new Field.Type[]{Type.BYTE, Type.CHAR, Type.DATE, Type.DATETIME, Type.TIME, Type.ZONED_DATETIME, Type.DECIMAL, Type.DOUBLE, Type.FLOAT, Type.INTEGER, Type.LONG, Type.SHORT})) {
         switch (inputFieldEmpty) {
            case NULL:
               return Field.create(targetType, null);
            case DELETE:
               return null;
            case IGNORE:
               return field;
         }
      }

      switch (targetType) {
         case ZONED_DATETIME:
            return Field.createZonedDateTime(ZonedDateTime.parse(stringValue.trim(), dateTimeFormatter));
         case BOOLEAN:
            return Field.create(Type.BOOLEAN, Boolean.valueOf(stringValue.trim()));
         case BYTE:
            return Field.create(NumberFormat.getInstance(dataLocale).parse(stringValue).byteValue());
         case BYTE_ARRAY:
            return Field.create(stringValue.getBytes(StandardCharsets.UTF_8));
         case CHAR:
            return Field.create(stringValue.charAt(0));
         case DATE:
            java.text.DateFormat dateFormat = new SimpleDateFormat(dateMask, Locale.ENGLISH);
            return Field.createDate(dateFormat.parse(stringValue.trim()));
         case DATETIME:
            java.text.DateFormat dateTimeFormat = new SimpleDateFormat(dateMask, Locale.ENGLISH);
            return Field.createDatetime(dateTimeFormat.parse(stringValue.trim()));
         case TIME:
            java.text.DateFormat timeFormat = new SimpleDateFormat(dateMask, Locale.ENGLISH);
            return Field.createTime(timeFormat.parse(stringValue.trim()));
         case DECIMAL:
            NumberFormat decimalFormat = NumberFormat.getInstance(dataLocale);
            DecimalFormat df = (DecimalFormat)decimalFormat;
            df.setParseBigDecimal(true);
            Number decimal = df.parse(stringValue.trim());
            BigDecimal bigDecimal = this.adjustScaleIfNeededForDecimalConversion(new BigDecimal(decimal.toString()), scale, decimalScaleRoundingStrategy);
            Field decimalField = Field.create(Type.DECIMAL, bigDecimal);
            decimalField.setAttribute("precision", String.valueOf(bigDecimal.precision()));
            decimalField.setAttribute("scale", String.valueOf(bigDecimal.scale()));
            return decimalField;
         case DOUBLE:
            return Field.create(NumberFormat.getInstance(dataLocale).parse(stringValue.trim()).doubleValue());
         case FLOAT:
            return Field.create(NumberFormat.getInstance(dataLocale).parse(stringValue.trim()).floatValue());
         case INTEGER:
            return Field.create(NumberFormat.getInstance(dataLocale).parse(stringValue.trim()).intValue());
         case LONG:
            return Field.create(NumberFormat.getInstance(dataLocale).parse(stringValue.trim()).longValue());
         case SHORT:
            return Field.create(NumberFormat.getInstance(dataLocale).parse(stringValue.trim()).shortValue());
         case FILE_REF:
            throw new IllegalArgumentException(Utils.format("Cannot convert String value to type {}", new Object[]{targetType}));
         default:
            return field;
      }
   }

   private Field convertUnixTimestampToDate(Field field, DateFormat dateFormat, Field.Type targetType) {
      Long timestamp = null;
      if (field.getType() == Type.STRING) {
         try {
            timestamp = Long.parseLong(field.getValueAsString());
         } catch (Exception var6) {
            throw new IllegalArgumentException(Utils.format("Cannot interpret {} as a Unix Timestamp.", new Object[]{field.getValueAsString()}));
         }
      } else {
         timestamp = ((Number)field.getValue()).longValue();
      }

      if (dateFormat == DateFormat.UNIX_TIMESTAMP_IN_SECONDS) {
         timestamp = timestamp * 1000L;
      }

      return Field.create(targetType, timestamp);
   }
}
