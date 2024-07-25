package com.streamsets.stage.config.data.fileformat;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.stage.config.utils.QuotingModeChooserValues;

public class CsvFileFormatConfig implements FileFormatConfig {
   private static final String DEFAULT_COLUMN_SEPARATOR = ",";
   private static final String DEFAULT_ESCAPE_CHAR = "\\";
   private static final String DEFAULT_QUOTE_CHAR = "'";
   private static final String DEFAULT_QUOTING_MODE = "QUOTED";
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.CHARACTER,
      defaultValue = ",",
      label = "Column Separator",
      description = "Character used to split different columns or record fields",
      displayPosition = 50,
      group = "#0"
   )
   public Character columnSeparator = ",".charAt(0);
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      defaultValue = "QUOTED",
      type = Type.MODEL,
      label = "Quoting Mode",
      displayPosition = 60,
      group = "#0"
   )
   @ValueChooserModel(QuotingModeChooserValues.class)
   public QuotingMode quotingMode = QuotingMode.valueOf("QUOTED");
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.CHARACTER,
      defaultValue = "'",
      label = "Quote Character",
      description = "Character used to quote",
      displayPosition = 70,
      group = "#0",
      dependencies = {@Dependency(
   configName = "quotingMode",
   triggeredByValues = {"QUOTED"}
)}
   )
   public Character quoteChar = "'".charAt(0);
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.CHARACTER,
      defaultValue = "\\",
      label = "Escape Character",
      description = "Character used to escape characters",
      displayPosition = 80,
      group = "#0",
      dependencies = {@Dependency(
   configName = "quotingMode",
   triggeredByValues = {"ESCAPED"}
)}
   )
   public Character escapeChar = "\\".charAt(0);
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Trim Spaces",
      displayPosition = 90,
      group = "#0"
   )
   public boolean trimSpaces = false;

   public Character getColumnSeparator() {
      return this.columnSeparator;
   }

   public QuotingMode getQuotingMode() {
      return this.quotingMode;
   }

   public Character getQuoteChar() {
      return this.quoteChar;
   }

   public Character getEscapeChar() {
      return this.escapeChar;
   }

   public boolean isTrimSpaces() {
      return this.trimSpaces;
   }
}
