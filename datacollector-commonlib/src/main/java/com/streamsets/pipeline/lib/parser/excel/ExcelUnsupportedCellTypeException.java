package com.streamsets.pipeline.lib.parser.excel;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;

public class ExcelUnsupportedCellTypeException extends Exception {
   private CellType cellType;
   private Cell cell;

   public ExcelUnsupportedCellTypeException(Cell cell, CellType cellType) {
      super("Encountered unsupported cell type " + cellType.name());
      this.cell = cell;
      this.cellType = cellType;
   }

   public CellType getCellType() {
      return this.cellType;
   }

   public Cell getCell() {
      return this.cell;
   }
}
