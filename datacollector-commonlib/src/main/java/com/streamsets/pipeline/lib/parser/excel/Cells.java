package com.streamsets.pipeline.lib.parser.excel;

import com.streamsets.pipeline.api.Field;
import java.math.BigDecimal;
import java.util.Date;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.FormulaEvaluator;

class Cells {
   static DataFormatter dataFormatter = new DataFormatter();

   static Field parseCell(Cell cell, FormulaEvaluator evaluator) throws ExcelUnsupportedCellTypeException {
      CellType cellType = cell.getCellType();
      boolean isFormula = cell.getCellType().equals(CellType.FORMULA);
      if (isFormula) {
         cellType = cell.getCachedFormulaResultType();
      }

      switch (cellType) {
         case STRING:
            return Field.create(cell.getStringCellValue());
         case NUMERIC:
            Double rawValue = cell.getNumericCellValue();
            String displayValue = isFormula ? evaluator.evaluate(cell).formatAsString() : dataFormatter.formatCellValue(cell);
            boolean numericallyEquivalent = false;

            try {
               numericallyEquivalent = Double.parseDouble(displayValue) == rawValue;
            } catch (NumberFormatException var8) {
            }

            if (DateUtil.isCellDateFormatted(cell)) {
               Date dt = cell.getDateCellValue();
               return rawValue < 1.0 ? Field.createTime(dt) : Field.createDate(dt);
            }

            return Field.create(numericallyEquivalent ? new BigDecimal(displayValue) : BigDecimal.valueOf(rawValue));
         case BOOLEAN:
            return Field.create(cell.getBooleanCellValue());
         case BLANK:
            return Field.create("");
         default:
            throw new ExcelUnsupportedCellTypeException(cell, cellType);
      }
   }

   static Field parseCellAsString(Cell cell) {
      return Field.create(dataFormatter.formatCellValue(cell));
   }
}
