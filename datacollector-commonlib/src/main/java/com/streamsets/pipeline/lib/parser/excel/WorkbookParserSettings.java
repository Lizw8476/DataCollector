package com.streamsets.pipeline.lib.parser.excel;

import com.streamsets.pipeline.config.ExcelHeader;
import java.util.Collections;
import java.util.List;

public class WorkbookParserSettings {
   private ExcelHeader header;
   private List sheets;
   private boolean skipCellsWithNoHeader;
   private boolean includeCellsWithEmptyValue;

   public ExcelHeader getHeader() {
      return this.header;
   }

   public void setHeader(ExcelHeader header) {
      this.header = header;
   }

   public List getSheets() {
      return this.sheets;
   }

   public boolean shouldSkipCellsWithNoHeader() {
      return this.skipCellsWithNoHeader;
   }

   public boolean shouldIncludeCellsWithEmptyValue() {
      return this.includeCellsWithEmptyValue;
   }

   public static Builder builder() {
      return new Builder();
   }

   public static final class Builder {
      private ExcelHeader header;
      private List sheets;
      private boolean skipCellsWithNoHeader;
      private boolean includeCellsWithEmptyValue;

      private Builder() {
         this.sheets = Collections.emptyList();
      }

      public Builder withHeader(ExcelHeader header) {
         this.header = header;
         return this;
      }

      public Builder withSheets(List sheets) {
         this.sheets = sheets;
         return this;
      }

      public Builder withSkipCellsWithNoHeader(boolean skipCellsWithNoHeader) {
         this.skipCellsWithNoHeader = skipCellsWithNoHeader;
         return this;
      }

      public Builder withIncludeCellsWithEmptyValue(boolean includeCellsWithEmptyValue) {
         this.includeCellsWithEmptyValue = includeCellsWithEmptyValue;
         return this;
      }

      public WorkbookParserSettings build() {
         WorkbookParserSettings workbookParserSettings = new WorkbookParserSettings();
         workbookParserSettings.header = this.header;
         workbookParserSettings.sheets = this.sheets;
         workbookParserSettings.skipCellsWithNoHeader = this.skipCellsWithNoHeader;
         workbookParserSettings.includeCellsWithEmptyValue = this.includeCellsWithEmptyValue;
         return workbookParserSettings;
      }

      // $FF: synthetic method
      Builder(Object x0) {
         this();
      }
   }
}
