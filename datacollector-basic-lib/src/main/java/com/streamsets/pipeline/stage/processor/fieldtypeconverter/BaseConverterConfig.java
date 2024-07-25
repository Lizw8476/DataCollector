package com.streamsets.pipeline.stage.processor.fieldtypeconverter;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.ZonedDateTimeFormatChooserValues;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.CharsetChooserValues;
import com.streamsets.pipeline.config.DateFormat;
import com.streamsets.pipeline.config.DateFormatChooserValues;
import com.streamsets.pipeline.config.DecimalScaleRoundingStrategy;
import com.streamsets.pipeline.config.DecimalScaleRoundingStrategyChooserValues;
import com.streamsets.pipeline.config.LocaleChooserValues;
import com.streamsets.pipeline.config.PrimitiveFieldTypeChooserValues;
import com.streamsets.pipeline.config.TimeZoneChooserValues;
import com.streamsets.pipeline.config.ZonedDateTimeFormat;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class BaseConverterConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "INTEGER",
      label = "Convert to Type",
      description = "Select a compatible data type",
      displayMode = DisplayMode.BASIC,
      displayPosition = 20
   )
   @ValueChooserModel(PrimitiveFieldTypeChooserValues.class)
   public Field.Type targetType;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "ERROR",
      label = "Source Field is Empty",
      description = "Action to take when the source field is an empty string.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      dependsOn = "targetType",
      group = "TYPE_CONVERSION",
      triggeredByValue = {"BYTE", "CHAR", "DATE", "DATETIME", "TIME", "ZONED_DATETIME", "DECIMAL", "DOUBLE", "FLOAT", "INTEGER", "LONG", "SHORT"}
   )
   @ValueChooserModel(InputFieldEmptyChooserValues.class)
   public InputFieldEmpty inputFieldEmpty;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Treat Input Field as Date",
      description = "Select to convert input Long to DateTime before converting to a String",
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "targetType",
      group = "TYPE_CONVERSION",
      triggeredByValue = {"STRING"}
   )
   public boolean treatInputFieldAsDate;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "en,US",
      label = "Data Locale",
      description = "Affects the interpretation of locale sensitive data, such as using the comma as a decimal separator",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      dependsOn = "targetType",
      group = "TYPE_CONVERSION",
      triggeredByValue = {"BYTE", "INTEGER", "LONG", "DOUBLE", "DECIMAL", "FLOAT", "SHORT", "ZONED_DATETIME"}
   )
   @ValueChooserModel(LocaleChooserValues.class)
   public String dataLocale;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "-1",
      label = "Scale",
      description = "Decimal Value Scale",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      dependsOn = "targetType",
      group = "TYPE_CONVERSION",
      triggeredByValue = {"DECIMAL"}
   )
   public int scale;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "ROUND_UNNECESSARY",
      label = "Rounding Strategy",
      description = "Rounding strategy during scale conversion",
      displayPosition = 50,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "targetType",
      group = "TYPE_CONVERSION",
      triggeredByValue = {"DECIMAL"}
   )
   @ValueChooserModel(DecimalScaleRoundingStrategyChooserValues.class)
   public DecimalScaleRoundingStrategy decimalScaleRoundingStrategy;
   private Locale locale;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "YYYY_MM_DD",
      label = "Date Format",
      description = "Select or enter any valid date or datetime format",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      dependsOn = "targetType",
      group = "TYPE_CONVERSION",
      triggeredByValue = {"DATE", "DATETIME", "TIME", "STRING"}
   )
   @ValueChooserModel(DateFormatChooserValues.class)
   public DateFormat dateFormat;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Other Date Format",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      dependsOn = "dateFormat",
      group = "TYPE_CONVERSION",
      triggeredByValue = {"OTHER"}
   )
   public String otherDateFormat;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "ISO_ZONED_DATE_TIME",
      label = "Zoned DateTime Format",
      description = "Select or enter any valid date or datetime format",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      dependsOn = "targetType",
      group = "TYPE_CONVERSION",
      triggeredByValue = {"ZONED_DATETIME", "STRING"}
   )
   @ValueChooserModel(ZonedDateTimeFormatChooserValues.class)
   public ZonedDateTimeFormat zonedDateTimeFormat;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Target Time Zone",
      description = "Time Zone ",
      displayPosition = 180,
      displayMode = DisplayMode.BASIC,
      group = "TYPE_CONVERSION",
      dependsOn = "targetType",
      triggeredByValue = {"ZONED_DATETIME"}
   )
   @ValueChooserModel(TimeZoneChooserValues.class)
   public String zonedDateTimeTargetTimeZone;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Other Zoned DateTime Format",
      displayPosition = 70,
      displayMode = DisplayMode.BASIC,
      dependsOn = "zonedDateTimeFormat",
      group = "TYPE_CONVERSION",
      triggeredByValue = {"OTHER"}
   )
   public String otherZonedDateTimeFormat;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "UTF-8",
      label = "CharSet",
      displayPosition = 80,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "targetType",
      group = "TYPE_CONVERSION",
      triggeredByValue = {"STRING"}
   )
   @ValueChooserModel(CharsetChooserValues.class)
   public String encoding;
   private DateTimeFormatter dateTimeFormatter;

   public BaseConverterConfig() {
      this.inputFieldEmpty = InputFieldEmpty.ERROR;
      this.zonedDateTimeFormat = ZonedDateTimeFormat.ISO_ZONED_DATE_TIME;
      this.zonedDateTimeTargetTimeZone = ZoneId.systemDefault().getId();
      this.encoding = "UTF-8";
   }

   public Locale getLocale() {
      if (this.locale == null) {
         this.locale = LocaleChooserValues.getLocale(this.dataLocale);
      }

      return this.locale;
   }

   public String getDateMask() {
      return this.dateFormat != DateFormat.OTHER ? this.dateFormat.getFormat() : this.otherDateFormat;
   }

   public DateTimeFormatter getFormatter() {
      return !this.targetType.isOneOf(new Field.Type[]{com.streamsets.pipeline.api.Field.Type.STRING, com.streamsets.pipeline.api.Field.Type.ZONED_DATETIME}) ? null : (DateTimeFormatter)this.zonedDateTimeFormat.getFormatter().orElseGet(() -> {
         Preconditions.checkNotNull(this.otherZonedDateTimeFormat, "Zoned Datetime format cannot be null");
         if (this.dateTimeFormatter == null) {
            this.dateTimeFormatter = DateTimeFormatter.ofPattern(this.otherZonedDateTimeFormat, this.getLocale());
         }

         return this.dateTimeFormatter;
      });
   }
}
