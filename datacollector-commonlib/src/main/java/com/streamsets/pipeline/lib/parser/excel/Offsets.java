package com.streamsets.pipeline.lib.parser.excel;

import com.streamsets.pipeline.lib.parser.DataParserException;
import java.util.Optional;
import org.apache.poi.ss.usermodel.Row;

public class Offsets {
   public static String offsetOf(Row row) {
      String sheetName = row.getSheet().getSheetName();
      int rowNum = row.getRowNum();
      return String.format("%s::%d", sheetName, rowNum);
   }

   public static Optional<Offset> parse(String offset) throws DataParserException {
      if (offset.equals("0")) {
         return Optional.empty();
      } else {
         String[] parts = offset.split("::");
         if (parts.length != 2) {
            throw new DataParserException(Errors.EXCEL_PARSER_06, new Object[]{offset});
         } else {
            String sheetName = parts[0];
            int rowNum = Integer.parseInt(parts[1]);
            return Optional.of(new Offset(sheetName, rowNum));
         }
      }
   }

   public static class Offset {
      private final String sheetName;
      private final int rowNum;

      public Offset(String sheetName, int rowNum) {
         this.sheetName = sheetName;
         this.rowNum = rowNum;
      }

      public String getSheetName() {
         return this.sheetName;
      }

      public int getRowNum() {
         return this.rowNum;
      }
   }
}
