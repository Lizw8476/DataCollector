package com.streamsets.pipeline.lib.parser.excel;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   EXCEL_PARSER_00("Workbooks are only supported as binary data"),
   EXCEL_PARSER_01("Error while reading workbook"),
   EXCEL_PARSER_02("Invalid document"),
   EXCEL_PARSER_03("Encrypted document"),
   EXCEL_PARSER_04("Empty workbook"),
   EXCEL_PARSER_05("Unsupported cell type {}"),
   EXCEL_PARSER_06("Error in offset format, expected SheetNumber::RowNumber, received {}"),
   EXCEL_PARSER_07("There are multiple columns named \"{}\". With the Excel Header Option property set to With Header Line, only one is kept. To avoid dropping any columns, change the header configuration."),
   EXCEL_PARSER_08("There are multiple columns named \"{}\". Please consider changing the header configuration or changing the names of the columns.");

   private final String message;

   private Errors(String message) {
      this.message = message;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.message;
   }

   // $FF: synthetic method
   private static Errors[] $values() {
      return new Errors[]{EXCEL_PARSER_00, EXCEL_PARSER_01, EXCEL_PARSER_02, EXCEL_PARSER_03, EXCEL_PARSER_04, EXCEL_PARSER_05, EXCEL_PARSER_06, EXCEL_PARSER_07, EXCEL_PARSER_08};
   }
}
